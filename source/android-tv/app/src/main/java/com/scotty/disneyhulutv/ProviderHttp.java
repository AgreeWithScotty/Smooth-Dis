package com.scotty.disneyhulutv;

import android.os.SystemClock;
import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import okhttp3.EventListener;

/** Process-wide provider/artwork pool. No cookies, disk HTTP cache or credential logging. */
final class ProviderHttp {
    static final OkHttpClient API=new OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .eventListenerFactory(call->{Trace trace=call.request().tag(Trace.class);return trace==null?EventListener.NONE:trace;}).build();
    static final OkHttpClient ART=API.newBuilder().connectTimeout(12,TimeUnit.SECONDS).readTimeout(15,TimeUnit.SECONDS).build();
    private static final Map<Connection,String> CONNECTIONS=Collections.synchronizedMap(new WeakHashMap<>());
    static Request traced(Request request,Diagnostics log,Diagnostics.Operation op,String stage,String attempt){return request.newBuilder().tag(Trace.class,new Trace(log,op,stage,attempt,request.url().toString())).build();}
    private static final class Trace extends EventListener {
        final Diagnostics log;final Diagnostics.Operation op;final String stage,attempt,address;final long start=SystemClock.elapsedRealtime();
        long dnsAt,connectAt,tlsAt,dnsMs,connectMs,tlsMs,wireBytes;int tlsHandshakes,status;boolean acquired,reused;String connectionId="",protocol="",encoding="identity";
        Trace(Diagnostics log,Diagnostics.Operation op,String stage,String attempt,String address){this.log=log;this.op=op;this.stage=stage;this.attempt=attempt;this.address=address;}
        @Override public void dnsStart(Call call,String domain){dnsAt=SystemClock.elapsedRealtime();}
        @Override public void dnsEnd(Call call,String domain,List<InetAddress> addresses){dnsMs+=SystemClock.elapsedRealtime()-dnsAt;}
        @Override public void connectStart(Call call,InetSocketAddress address,Proxy proxy){connectAt=SystemClock.elapsedRealtime();}
        @Override public void secureConnectStart(Call call){tlsAt=SystemClock.elapsedRealtime();tlsHandshakes++;}
        @Override public void secureConnectEnd(Call call,Handshake handshake){tlsMs+=SystemClock.elapsedRealtime()-tlsAt;}
        @Override public void connectEnd(Call call,InetSocketAddress address,Proxy proxy,Protocol value){connectMs+=SystemClock.elapsedRealtime()-connectAt;}
        @Override public void connectionAcquired(Call call,Connection connection){
            acquired=true;protocol=connection.protocol().toString();synchronized(CONNECTIONS){reused=CONNECTIONS.containsKey(connection);connectionId=CONNECTIONS.computeIfAbsent(connection,k->UUID.randomUUID().toString());}
        }
        @Override public void responseHeadersEnd(Call call,Response response){status=response.code();encoding=response.header("Content-Encoding","identity");if(!Set.of("gzip","identity","br").contains(encoding))encoding="other";}
        @Override public void responseBodyEnd(Call call,long bytes){wireBytes+=bytes;}
        @Override public void callEnd(Call call){finish(status>=200&&status<300?"success":status>=300&&status<400?"progress":"failure",null);}
        @Override public void callFailed(Call call,IOException error){finish(op.cancelled||op.navigationAbandoned?"cancel":"failure",error);}
        private void finish(String outcome,IOException error){log.event("provider_transport",stage,outcome,op,Diagnostics.obj("attempt_id",attempt,"route",Diagnostics.route(address),"http_status",status,"elapsed_ms",SystemClock.elapsedRealtime()-start,"dns_ms",dnsMs,"connect_ms",connectMs,"tls_ms",tlsMs,"tls_handshakes",tlsHandshakes,"connection_acquired",acquired,"connection_reused",reused,"connection_id",connectionId,"protocol",protocol,"content_encoding",encoding,"wire_body_bytes",wireBytes,"shared_pool",true,"automatic_gzip",true,"redirects_automatic",false,"exception",error==null?null:Diagnostics.exception(error)));}
    }
}
