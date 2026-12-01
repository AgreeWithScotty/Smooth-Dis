package com.scotty.disneyhulutv;

import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** Bounded, credential-free public artwork loader. URLs and image payloads are never logged. */
final class ArtworkLoader {
    private final Diagnostics log;
    private final ExecutorService pool=Executors.newFixedThreadPool(3);
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Set<Diagnostics.Operation> operations=ConcurrentHashMap.newKeySet();
    private final LruCache<String,Bitmap> cache=new LruCache<>(32*1024*1024){@Override protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}};
    private volatile boolean closed;
    ArtworkLoader(Diagnostics log){this.log=log;}
    void show(ImageView view,String address){
        view.setTag(address);view.setImageDrawable(new ColorDrawable(0xff181a18));if(address==null||address.isEmpty())return;
        Bitmap cached=cache.get(address);if(cached!=null){view.setImageBitmap(cached);return;}
        pool.execute(()->{
            Diagnostics.Operation op=new Diagnostics.Operation("artwork");operations.add(op);long started=SystemClock.elapsedRealtime();
            try{
                String url=address;byte[] bytes=null;
                for(int hop=0;hop<4;hop++){
                    if(!PlaybackPlan.https(url))throw new IOException("Unsupported artwork destination");op.check();HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
                    try{
                        op.add(c);c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setRequestProperty("User-Agent",DisneyAuth.userAgent());
                        int status=c.getResponseCode();log.event("artwork_http","artwork",status>=200&&status<300?"success":status>=300&&status<400?"progress":"failure",op,Diagnostics.obj("attempt_id",UUID.randomUUID().toString(),"http_status",status,"route",Diagnostics.route(url),"redirect_hop",hop,"elapsed_ms",SystemClock.elapsedRealtime()-started));
                        if(status>=300&&status<400){url=new URI(url).resolve(c.getHeaderField("Location")).toString();continue;}
                        if(status!=200)throw new IOException("Artwork HTTP failure");ByteArrayOutputStream output=new ByteArrayOutputStream();
                        try(InputStream input=c.getInputStream()){byte[] buffer=new byte[8192];int count;while((count=input.read(buffer))!=-1){op.check();if(output.size()+count>6*1024*1024)throw new IOException("Artwork too large");output.write(buffer,0,count);}}
                        bytes=output.toByteArray();break;
                    }finally{op.remove(c);c.disconnect();}
                }
                if(bytes==null)throw new IOException("Artwork redirect limit");BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);options.inSampleSize=1;
                while(options.outWidth/options.inSampleSize>1400||options.outHeight/options.inSampleSize>1400)options.inSampleSize*=2;
                options.inJustDecodeBounds=false;Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);if(bitmap==null)throw new IOException("Artwork decode failed");
                op.check();if(closed)throw new InterruptedIOException("Artwork loader closed");cache.put(address,bitmap);main.post(()->{if(!closed&&address.equals(view.getTag()))view.setImageBitmap(bitmap);});
                op.finish(log,"success",Diagnostics.obj("bytes",bytes.length,"width",bitmap.getWidth(),"height",bitmap.getHeight(),"credential_headers_sent",false));
            }catch(Exception error){op.finish(log,op.cancelled?"cancel":"failure",Diagnostics.exception(error));}finally{operations.remove(op);}
        });
    }
    void close(){closed=true;for(Diagnostics.Operation op:operations)op.cancel();pool.shutdownNow();cache.evictAll();}
}
