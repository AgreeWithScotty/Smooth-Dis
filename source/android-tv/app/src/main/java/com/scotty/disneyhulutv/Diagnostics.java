package com.scotty.disneyhulutv;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Structural facts only. Never pass arbitrary request/response bodies or exception messages. */
final class Diagnostics {
    private final File current,previous;
    private final long createdAt=SystemClock.elapsedRealtime();
    private final JSONObject environment;
    private final String run=UUID.randomUUID().toString();
    private boolean failed;
    private final List<String> pending=new ArrayList<>();
    Diagnostics(Context context){
        current=new File(context.getFilesDir(),"diagnostics.jsonl");previous=new File(context.getFilesDir(),"diagnostics-previous.jsonl");
        environment=obj("release",BuildConfig.VERSION_NAME,"version_code",BuildConfig.VERSION_CODE,
            "android_api",Build.VERSION.SDK_INT,"android_release",Build.VERSION.RELEASE,"manufacturer",Build.MANUFACTURER,
            "model",Build.MODEL,"abis",new JSONArray(Arrays.asList(Build.SUPPORTED_ABIS)),"logging_failure",failed);
        event("environment","startup","success",null,environment);
        Thread.UncaughtExceptionHandler old=Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{event("uncaught_exception","runtime","failure",null,exception(error));if(old!=null)old.uncaughtException(thread,error);});
    }
    static JSONObject obj(Object... pairs){JSONObject result=new JSONObject();for(int i=0;i+1<pairs.length;i+=2)try{result.put(String.valueOf(pairs[i]),pairs[i+1]==null?JSONObject.NULL:pairs[i+1]);}catch(JSONException e){Log.e("DisneyHulu","json_logging_failure");}return result;}
    static JSONObject exception(Throwable error){
        JSONArray chain=new JSONArray();
        for(int depth=0;error!=null&&depth<5;depth++,error=error.getCause()){
            JSONArray locations=new JSONArray();for(StackTraceElement at:error.getStackTrace())if(at.getClassName().startsWith("com.scotty.disneyhulutv")){
                locations.put(obj("class",at.getClassName(),"method",at.getMethodName(),"line",at.getLineNumber()));if(locations.length()==8)break;}
            chain.put(obj("type",error.getClass().getName(),"locations",locations));
        }return obj("chain",chain);
    }
    static JSONObject route(String address){
        try{URI u=new URI(address);String h=u.getHost();String path=u.getPath();
            boolean known=Set.of("client-sdk-configs.bamgrid.com","disney.api.edge.bamgrid.com","disney.connections.edge.bamgrid.com","disney.playback.edge.bamgrid.com").contains(h==null?"":h);
            boolean fixed=Set.of("/graph/v1/device/graphql","/v1/public/graphql","/token","/envelope","/telemetry","/explore/v1.10/userState","/explore/v1.10/globalNav","/avatar/v1.9/batch").contains(path==null?"":path);
            if(path!=null&&path.matches("/explore/v1\\.10/(?:deeplink|search|(?:page|set|season|searchSet)/[A-Za-z0-9_-]{1,200})")){path=path.endsWith("/deeplink")?"/explore/v1.10/deeplink":path.endsWith("/search")?"/explore/v1.10/search":path.substring(0,path.lastIndexOf('/'))+"/[id]";fixed=true;}
            if(path!=null&&(path.matches("/v7/playback/ctr-(?:regular|high)")||path.matches("/widevine/v1/(?:channel/)?obtain-license")))fixed=true;
            if(path!=null&&path.matches("/[a-f0-9]{6}/(?:connection-pairing|paired-connection)")){path="/[region]/"+path.substring(path.lastIndexOf('/')+1);fixed=true;}
            return obj("scheme",u.getScheme(),"host",known?h:"[redacted]","path",fixed?path:"[redacted]","query_present",u.getRawQuery()!=null,"fragment_present",u.getRawFragment()!=null);
        }catch(Exception e){return obj("invalid_route",true);}
    }
    synchronized void event(String name,String stage,String outcome,Operation op,JSONObject details){
        String line=obj("time_utc",java.time.Instant.now().toString(),"since_start_ms",SystemClock.elapsedRealtime()-createdAt,"run_id",run,"release",BuildConfig.VERSION_NAME,"event",name,
            "stage",stage,"outcome",outcome,"operation_id",op==null?null:op.id,"operation",op==null?null:op.kind,
            "elapsed_ms",op==null?0:SystemClock.elapsedRealtime()-op.started,"logging_failure",failed,"details",details).toString();
        try{
            if(current.length()>8*1024*1024){if(previous.exists()&&!previous.delete())throw new IOException("History rotation failed");if(!current.renameTo(previous))throw new IOException("History rotation failed");}
            try(FileOutputStream output=new FileOutputStream(current,true)){output.write((line+"\n").getBytes(StandardCharsets.UTF_8));}
        }catch(IOException error){failed=true;pending.add(line);if(pending.size()>1000)pending.remove(0);Log.e("DisneyHulu","diagnostic_write_failure:"+error.getClass().getSimpleName());}
    }
    synchronized String report(){
        StringBuilder report=new StringBuilder(obj("event","report_status","release",BuildConfig.VERSION_NAME,"run_id",run,
            "logging_failure",failed,"private_values_included",false,"environment",environment).toString()).append('\n');
        for(File f:new File[]{previous,current})if(f.isFile())try{report.append(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}
            catch(IOException error){failed=true;report.append(obj("event","report_read_failure","logging_failure",true,"exception",exception(error))).append('\n');}
        for(String line:pending)report.append(line).append('\n');return report.toString();
    }
    static final class Operation {
        final String id=UUID.randomUUID().toString(),kind;
        final long started=SystemClock.elapsedRealtime();
        private final AtomicBoolean done=new AtomicBoolean();
        private final Set<HttpURLConnection> connections=Collections.synchronizedSet(new HashSet<>());
        private final Set<Runnable> cancellationHooks=new HashSet<>();
        private final Set<Runnable> navigationHooks=new HashSet<>();
        volatile boolean cancelled,navigationAbandoned;
        Operation(String kind){this.kind=kind;}
        void check()throws InterruptedIOException{if(cancelled||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");}
        // Finish any in-flight token rotation; stop before another catalog step.
        synchronized void abandonNavigation(){navigationAbandoned=true;for(Runnable hook:navigationHooks)hook.run();navigationHooks.clear();}
        synchronized void onNavigationCancel(Runnable hook){if(navigationAbandoned)hook.run();else navigationHooks.add(hook);}
        synchronized void removeNavigationCancel(Runnable hook){navigationHooks.remove(hook);}
        void checkNavigation()throws InterruptedIOException{check();if(navigationAbandoned)throw new InterruptedIOException("Navigation abandoned");}
        void add(HttpURLConnection c)throws InterruptedIOException{connections.add(c);check();}
        void remove(HttpURLConnection c){connections.remove(c);}
        synchronized void onCancel(Runnable hook){if(cancelled)hook.run();else cancellationHooks.add(hook);}
        synchronized void removeCancel(Runnable hook){cancellationHooks.remove(hook);}
        void cancel(){
            cancelled=true;synchronized(connections){for(HttpURLConnection c:connections)c.disconnect();}
            synchronized(this){for(Runnable hook:cancellationHooks)hook.run();cancellationHooks.clear();}
        }
        void finish(Diagnostics log,String outcome,JSONObject details){if(done.compareAndSet(false,true))log.event("operation_finished",kind,outcome,this,details);}
    }
}
