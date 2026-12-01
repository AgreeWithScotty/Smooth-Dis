package com.scotty.disneyhulutv;

import android.os.SystemClock;
import android.util.Base64;
import org.json.JSONObject;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import okhttp3.*;
import okio.ByteString;

/** Disney's encrypted off-device sign-in channel. Keys and payloads never enter diagnostics. */
final class PairingSocket implements AutoCloseable {
    private static final String AUTHENTICATED="urn:dss:transport:edge:event:authenticated";
    private final Diagnostics log;
    private final Diagnostics.Operation operation;
    private final String attempt=UUID.randomUUID().toString();
    private final long started=SystemClock.elapsedRealtime();
    private final BlockingQueue<Object> received=new ArrayBlockingQueue<>(16);
    private final OkHttpClient client;
    private final byte[] aes,hmac;
    private final String address;
    private final Runnable cancelHook=this::abort;
    private WebSocket socket;
    private long sentSequence,receivedSequence=Long.MIN_VALUE;
    private volatile boolean closed;
    private volatile Throwable transportFailure;
    PairingSocket(String address,JSONObject pairing,Diagnostics log,Diagnostics.Operation operation)throws Exception{
        this.address=address;this.log=log;this.operation=operation;
        byte[] material=Base64.decode(pairing.getString("algorithmParameter"),Base64.DEFAULT);
        if(material.length<48)throw new DisneyAuth.Failure("pairing_setup","invalid_algorithm_parameter",0);
        aes=Arrays.copyOfRange(material,0,16);hmac=Arrays.copyOfRange(material,16,48);Arrays.fill(material,(byte)0);
        client=new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            // Match the maintained pairing client: wait for provider frames;
            // OkHttp still responds to server pings without scheduling its own.
            .connectTimeout(15,TimeUnit.SECONDS).readTimeout(0,TimeUnit.MILLISECONDS).build();
        operation.onCancel(cancelHook);
    }
    void connect(JSONObject pairing,String sessionId)throws Exception{
        operation.check();
        String id=pairing.getJSONObject("pairing").getString("id");
        HttpUrl url=HttpUrl.get(address.replaceFirst("^wss:","https:")).newBuilder().addQueryParameter("id",id).build();
        Request request=new Request.Builder().url(url)
            .header("Sec-WebSocket-Protocol","vnd.dss.edge.paired.enc+json+binary")
            .header("User-Agent",DisneyAuth.userAgent()).header("X-BAMSDK-Platform-Id","android-tv")
            .header("X-BAMSDK-Client-Id","disney-svod-3d9324fc").header("X-BAMSDK-Platform","android/google/tv").header("X-BAMSDK-Version","19.0.0").build();
        socket=client.newWebSocket(request,new WebSocketListener(){
            @Override public void onOpen(WebSocket ws,Response response){
                log.event("pairing_socket_open","pairing_socket","success",operation,Diagnostics.obj("attempt_id",attempt,"http_status",response.code(),"route",Diagnostics.route(address),"elapsed_ms",SystemClock.elapsedRealtime()-started));
                if(!"vnd.dss.edge.paired.enc+json+binary".equals(response.header("Sec-WebSocket-Protocol")))fail(new DisneyAuth.Failure("pairing_socket","unexpected_subprotocol",response.code()));
            }
            @Override public void onMessage(WebSocket ws,ByteString bytes){
                if(bytes.size()>1024*1024||!received.offer(bytes.toByteArray()))fail(new DisneyAuth.Failure("pairing_socket","frame_or_queue_limit",0));
            }
            @Override public void onMessage(WebSocket ws,String text){fail(new DisneyAuth.Failure("pairing_socket","unexpected_text_frame",0));}
            @Override public void onFailure(WebSocket ws,Throwable error,Response response){
                if(closed)return;
                log.event("pairing_transport_failure","pairing_socket",operation.cancelled?"cancel":"failure",operation,
                    Diagnostics.obj("attempt_id",attempt,"http_status",response==null?0:response.code(),"route",Diagnostics.route(address),"elapsed_ms",SystemClock.elapsedRealtime()-started,"transport_category",transportCategory(error),"client_ping_interval_seconds",0,"exception",Diagnostics.exception(error)));
                fail(error);
            }
            @Override public void onClosing(WebSocket ws,int code,String reason){
                log.event("pairing_socket_closing","pairing_socket",operation.cancelled?"cancel":"observed",operation,Diagnostics.obj("attempt_id",attempt,"close_code",code,"reason_omitted",true));
                ws.close(code,null);fail(new EOFException("Pairing connection closed"));
            }
        });
        if(closed||operation.cancelled)socket.cancel();
        JSONObject challenge=read(15000);
        JSONObject challengeData=challenge.getJSONObject("data");
        String expected=pairing.getJSONObject("pairing").getString("verification");
        if(!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),challengeData.getString("verification").getBytes(StandardCharsets.UTF_8)))throw new DisneyAuth.Failure("pairing_handshake","verification_mismatch",0);
        JSONObject answer=Diagnostics.obj("data",Diagnostics.obj("challengeCode",challengeData.getString("challengeCode")),"id",UUID.randomUUID().toString(),
            "type","urn:dss:event:edge:sdk:pairingClientChallenge",
            "schemaurl","https://github.bamtech.co/schema-registry/schema-registry/blob/master/dss/event/edge/1.0.0/sdk/pairing-client-challenge.oas2.yaml",
            "source","urn:dss:source:sdk:android:google:tv","time",java.time.Instant.now().toString(),
            "datacontenttype","application/json; charset=utf-8","subject","sessionId="+sessionId);
        if(!socket.send(ByteString.of(encrypt(answer))))throw new DisneyAuth.Failure("pairing_handshake","challenge_send_rejected",0);
        JSONObject acknowledgement=read(15000);
        if(!AUTHENTICATED.equals(acknowledgement.optString("type")))throw new DisneyAuth.Failure("pairing_handshake","unexpected_acknowledgement",0);
        log.event("pairing_handshake_verified","pairing_handshake","success",operation,Diagnostics.obj("attempt_id",attempt,"hmac_verified",true,"challenge_verified",true,"socket_authenticated",true,"account_verified",false,"elapsed_ms",SystemClock.elapsedRealtime()-started));
    }
    JSONObject awaitAccount(long deadline)throws Exception{
        while(SystemClock.elapsedRealtime()<deadline){
            JSONObject event;
            try{event=read(Math.max(1,deadline-SystemClock.elapsedRealtime()));}
            catch(DisneyAuth.Failure error){if(error.reason.equals("pairing_response_timeout"))throw new DisneyAuth.Failure("pairing_wait","activation_code_expired",0);throw error;}
            String type=event.optString("type");
            boolean account=type.equalsIgnoreCase("urn:dss:event:offDeviceLogin:refresh");
            log.event("pairing_event","pairing_wait","observed",operation,Diagnostics.obj("attempt_id",attempt,"event_class",account?"off_device_login_refresh":"other","hmac_verified",true,"account_verified",false));
            if(account)return event.getJSONObject("data");
        }
        throw new DisneyAuth.Failure("pairing_wait","activation_code_expired",0);
    }
    private void fail(Throwable error){transportFailure=error;received.offer(error);}
    private static String transportCategory(Throwable error){String message=error.getMessage();if(message==null)return "unspecified";String value=message.toLowerCase(Locale.ROOT);if(value.contains("connection reset"))return "connection_reset";if(value.contains("socket closed"))return "socket_closed";if(value.contains("broken pipe"))return "broken_pipe";if(value.contains("timed out")||value.contains("timeout"))return "timeout";if(value.contains("abort"))return "connection_aborted";return "other_message_omitted";}
    private JSONObject read(long timeout)throws Exception{
        long deadline=SystemClock.elapsedRealtime()+timeout;
        while(SystemClock.elapsedRealtime()<deadline){
            operation.check();
            Object next=received.poll(Math.min(250,Math.max(1,deadline-SystemClock.elapsedRealtime())),TimeUnit.MILLISECONDS);
            if(next instanceof Throwable error)throw new IOException("Pairing transport failed",error);
            if(next instanceof byte[] bytes)return decrypt(bytes);
            if(transportFailure!=null)throw new IOException("Pairing transport failed",transportFailure);
        }
        throw new DisneyAuth.Failure("pairing_wait","pairing_response_timeout",0);
    }
    private JSONObject decrypt(byte[] frame)throws Exception{
        if(frame.length<57)throw new DisneyAuth.Failure("pairing_frame","short_binary_frame",0);
        Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(hmac,"HmacSHA256"));mac.update(frame,32,frame.length-32);
        if(!MessageDigest.isEqual(mac.doFinal(),Arrays.copyOfRange(frame,0,32)))throw new DisneyAuth.Failure("pairing_frame","hmac_mismatch",0);
        long seq=ByteBuffer.wrap(frame,32,8).getLong();
        if(seq<=receivedSequence)throw new DisneyAuth.Failure("pairing_frame","replayed_or_out_of_order_frame",0);receivedSequence=seq;
        Cipher cipher=Cipher.getInstance("AES/CFB/NoPadding");cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(aes,"AES"),new IvParameterSpec(frame,40,16));
        byte[] plain=cipher.doFinal(frame,56,frame.length-56);
        try{
            JSONObject data=new JSONObject(new String(plain,StandardCharsets.UTF_8));
            log.event("pairing_frame_verified","pairing_frame","success",operation,Diagnostics.obj("attempt_id",attempt,"frame_bytes",frame.length,"sequence_increasing",true,"hmac_verified",true,"json_object",true,"payload_omitted",true));return data;
        }finally{Arrays.fill(plain,(byte)0);Arrays.fill(frame,(byte)0);}
    }
    private byte[] encrypt(JSONObject data)throws Exception{
        byte[] iv=new byte[16];new SecureRandom().nextBytes(iv);
        Cipher cipher=Cipher.getInstance("AES/CFB/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(aes,"AES"),new IvParameterSpec(iv));
        byte[] ciphertext=cipher.doFinal(data.toString().getBytes(StandardCharsets.UTF_8));
        byte[] content=ByteBuffer.allocate(24+ciphertext.length).putLong(++sentSequence).put(iv).put(ciphertext).array();
        Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(hmac,"HmacSHA256"));
        return ByteBuffer.allocate(32+content.length).put(mac.doFinal(content)).put(content).array();
    }
    private void abort(){closed=true;if(socket!=null)socket.cancel();}
    @Override public void close(){
        operation.removeCancel(cancelHook);closed=true;if(socket!=null)socket.cancel();
        client.dispatcher().executorService().shutdown();client.connectionPool().evictAll();
        Arrays.fill(aes,(byte)0);Arrays.fill(hmac,(byte)0);received.clear();
        log.event("pairing_socket_released","pairing_cleanup",operation.cancelled?"cancel":"success",operation,Diagnostics.obj("attempt_id",attempt,"private_material_cleared",true));
    }
}
