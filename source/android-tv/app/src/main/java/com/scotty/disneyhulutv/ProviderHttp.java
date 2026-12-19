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
    static final Dns IPV4_FIRST=host->{List<InetAddress> found=Dns.SYSTEM.lookup(host);List<InetAddress> v4=new ArrayList<>(),v6=new ArrayList<>();for(InetAddress a:found){if(a instanceof Inet4Address)v4.add(a);else if(a instanceof Inet6Address)v6.add(a);}return List.copyOf(v4.isEmpty()?v6:v4);};
    static final OkHttpClient API=new OkHttpClient.Builder().dns(IPV4_FIRST).connectTimeout(7,TimeUnit.SECONDS).readTimeout(8,TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .addInterceptor(chain->{Trace trace=chain.request().tag(Trace.class);try{return chain.proceed(chain.request());}catch(IOException error){
            boolean timeout=false;for(Throwable cause=error;cause!=null;cause=cause.getCause())if(cause instanceof SocketTimeoutException){timeout=true;break;}
            if(trace==null||!timeout||!trace.tlsPending||trace.requestStarted||chain.call().isCanceled()||trace.op.cancelled||trace.op.navigationAbandoned)throw error;
            trace.retries++;trace.log.event("provider_presend_tls_retry",trace.stage,"progress",trace.op,Diagnostics.obj("attempt_id",trace.attempt,"retry_attempt_id",UUID.randomUUID().toString(),"retry_index",1,"max_retries",1,"route",Diagnostics.route(trace.address),"request_headers_started",false,"http_status",0,"exception",Diagnostics.exception(error)));
            trace.tlsPending=false;return chain.proceed(chain.request());}})
        .eventListenerFactory(call->{Trace trace=call.request().tag(Trace.class);return trace==null?EventListener.NONE:trace;}).build();
    static final OkHttpClient ART=API.newBuilder().build();
    private static final Map<Connection,String> CONNECTIONS=Collections.synchronizedMap(new WeakHashMap<>());
    static Request traced(Request request,Diagnostics log,Diagnostics.Operation op,String stage,String attempt){return request.newBuilder().tag(Trace.class,new Trace(log,op,stage,attempt,request.url().toString())).build();}
    private static final class Trace extends EventListener {
        final Diagnostics log;final Diagnostics.Operation op;final String stage,attempt,address;final long start=SystemClock.elapsedRealtime();
        long dnsAt,connectAt,tlsAt,dnsMs,connectMs,tlsMs,wireBytes;int tlsHandshakes,status,retries,v4,v6;boolean acquired,reused,tlsPending,requestStarted;String connectionId="",protocol="",encoding="identity",family="";
        Trace(Diagnostics log,Diagnostics.Operation op,String stage,String attempt,String address){this.log=log;this.op=op;this.stage=stage;this.attempt=attempt;this.address=address;}
        @Override public void dnsStart(Call call,String domain){dnsAt=SystemClock.elapsedRealtime();}
        @Override public void dnsEnd(Call call,String domain,List<InetAddress> addresses){dnsMs+=SystemClock.elapsedRealtime()-dnsAt;for(InetAddress a:addresses)if(a instanceof Inet4Address)v4++;else if(a instanceof Inet6Address)v6++;}
        @Override public void connectStart(Call call,InetSocketAddress address,Proxy proxy){connectAt=SystemClock.elapsedRealtime();}
        @Override public void secureConnectStart(Call call){tlsAt=SystemClock.elapsedRealtime();tlsHandshakes++;tlsPending=true;}
        @Override public void secureConnectEnd(Call call,Handshake handshake){tlsMs+=SystemClock.elapsedRealtime()-tlsAt;tlsPending=false;}
        @Override public void connectFailed(Call call,InetSocketAddress address,Proxy proxy,Protocol value,IOException error){connectMs+=SystemClock.elapsedRealtime()-connectAt;if(tlsPending)tlsMs+=SystemClock.elapsedRealtime()-tlsAt;}
        @Override public void requestHeadersStart(Call call){requestStarted=true;}
        @Override public void connectEnd(Call call,InetSocketAddress address,Proxy proxy,Protocol value){connectMs+=SystemClock.elapsedRealtime()-connectAt;}
        @Override public void connectionAcquired(Call call,Connection connection){
            acquired=true;family=connection.route().socketAddress().getAddress() instanceof Inet4Address?"IPv4":"IPv6";protocol=connection.protocol().toString();synchronized(CONNECTIONS){reused=CONNECTIONS.containsKey(connection);connectionId=CONNECTIONS.computeIfAbsent(connection,k->UUID.randomUUID().toString());}
        }
        @Override public void responseHeadersEnd(Call call,Response response){status=response.code();encoding=response.header("Content-Encoding","identity");if(!Set.of("gzip","identity","br").contains(encoding))encoding="other";}
        @Override public void responseBodyEnd(Call call,long bytes){wireBytes+=bytes;}
        @Override public void callEnd(Call call){finish(status>=200&&status<300?"success":status>=300&&status<400?"progress":"failure",null);}
        @Override public void callFailed(Call call,IOException error){finish(op.cancelled||op.navigationAbandoned?"cancel":"failure",error);}
        private void finish(String outcome,IOException error){log.event("provider_transport",stage,outcome,op,Diagnostics.obj("attempt_id",attempt,"route",Diagnostics.route(address),"http_status",status,"elapsed_ms",SystemClock.elapsedRealtime()-start,"dns_ms",dnsMs,"connect_ms",connectMs,"tls_ms",tlsMs,"tls_handshakes",tlsHandshakes,"connect_timeout_ms",7000,"read_and_tls_timeout_ms",8000,"presend_tls_retries",retries,"request_headers_started",requestStarted,"dns_policy","IPv4_if_A_else_IPv6","dns_v4_answers",v4,"dns_v6_answers",v6,"connection_family",family,"connection_acquired",acquired,"connection_reused",reused,"connection_id",connectionId,"protocol",protocol,"content_encoding",encoding,"wire_body_bytes",wireBytes,"shared_pool",true,"automatic_gzip",true,"redirects_automatic",false,"exception",error==null?null:Diagnostics.exception(error)));}
    }
}
