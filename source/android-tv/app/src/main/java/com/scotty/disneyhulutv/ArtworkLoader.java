package com.scotty.disneyhulutv;

import android.content.Context;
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
    private final ThreadPoolExecutor pool=priorityPool(2),secondary=priorityPool(2),ahead=priorityPool(4);
    private final ThreadPoolExecutor diskWriter=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(16),r->{Thread t=new Thread(r,"DisneyArtworkDisk");t.setPriority(Thread.MIN_PRIORITY);return t;});
    private final java.util.concurrent.atomic.AtomicLong pendingDiskBytes=new java.util.concurrent.atomic.AtomicLong();
    private long diskBytes=-1,nextTrimAt;
    private static final java.util.concurrent.atomic.AtomicLong SEQUENCE=new java.util.concurrent.atomic.AtomicLong();
    private final ConcurrentHashMap<String,Work> queued=new ConcurrentHashMap<>();
    private static ThreadPoolExecutor priorityPool(int count){return new ThreadPoolExecutor(count,count,0,TimeUnit.MILLISECONDS,new PriorityBlockingQueue<>());}
    private final class Work implements Runnable,Comparable<Work>{
        final long order=SEQUENCE.incrementAndGet();final Runnable action;final String address;volatile int priority;volatile ThreadPoolExecutor scheduler;
        Work(String address,int priority,ThreadPoolExecutor scheduler,Runnable action){this.address=address;this.priority=priority;this.scheduler=scheduler;this.action=action;}
        @Override public int compareTo(Work other){int value=Integer.compare(priority,other.priority);return value!=0?value:Long.compare(order,other.order);}
        @Override public void run(){queued.remove(address,this);action.run();}
        synchronized void promote(ThreadPoolExecutor target,int value){if(value>=priority||!scheduler.remove(this))return;priority=value;scheduler=target;target.execute(this);}
    }
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Set<Diagnostics.Operation> operations=ConcurrentHashMap.newKeySet();
    private final LruCache<String,Bitmap> cache=new LruCache<>(64*1024*1024){@Override protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}};
    private final ConcurrentHashMap<String,CompletableFuture<Bitmap>> flights=new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String,Long> failures=new ConcurrentHashMap<>();
    private final Set<ImageView> wholeCircleArt=Collections.newSetFromMap(new WeakHashMap<>());
    private final File disk;
    private volatile boolean closed;
    ArtworkLoader(Context context,Diagnostics log){this.log=log;disk=new File(context.getCacheDir(),"catalog-art");if(!disk.exists()&&!disk.mkdirs())log.event("artwork_disk_cache","artwork_cache","failure",null,Diagnostics.obj("directory_unavailable",true));diskWriter.execute(()->{try{initializeDisk();}catch(Exception error){log.event("artwork_disk_index","artwork_cache","failure",null,Diagnostics.exception(error));}});}
    private File file(String address){try{byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(address.getBytes(java.nio.charset.StandardCharsets.UTF_8));char[] hex="0123456789abcdef".toCharArray();StringBuilder key=new StringBuilder(64);for(byte b:digest)key.append(hex[(b&255)>>>4]).append(hex[b&15]);return new File(disk,key+".img");}catch(Exception error){throw new IllegalStateException(error);}}
    Bitmap cached(String address){return address==null||address.isEmpty()?null:cache.get(address);}
    boolean ready(String address){return address==null||address.isEmpty()||cache.get(address)!=null||file(address).isFile()||SystemClock.elapsedRealtime()-failures.getOrDefault(address,Long.MIN_VALUE/2)<30000;}
    void show(ImageView view,String address){show(view,address,false);}
    void show(ImageView view,String address,boolean preserve){
        view.setTag(address);Bitmap bitmap=cached(address);if(bitmap!=null){present(view,bitmap);return;}
        if(!preserve)view.setImageDrawable(new ColorDrawable(0xff181a18));if(address==null||address.isEmpty())return;
        preload(address,pool,0).thenAccept(loaded->main.post(()->{if(!closed&&address.equals(view.getTag())&&loaded!=null)present(view,loaded);}));
    }
    void containCircleArt(ImageView view){
        wholeCircleArt.add(view);if(view.getDrawable() instanceof BitmapDrawable current)present(view,current.getBitmap());
    }
    private void present(ImageView view,Bitmap bitmap){
        if(wholeCircleArt.contains(view)){view.setImageDrawable(new ContainedCircleArt(bitmap));return;}
        view.setImageBitmap(bitmap);
        if(view.getScaleType()==ImageView.ScaleType.FIT_CENTER)view.post(()->{
            if(!view.isAttachedToWindow()||!(view.getDrawable() instanceof BitmapDrawable current)||current.getBitmap()!=bitmap){log.event("contained_card_art_presented","card_art","cancel",null,Diagnostics.obj("binding_changed_or_detached",true));return;}
            RectF target=new RectF(current.getBounds());view.getImageMatrix().mapRect(target);
            log.event("contained_card_art_presented","card_art","success",null,Diagnostics.obj("bitmap_width",bitmap.getWidth(),"bitmap_height",bitmap.getHeight(),"drawable_width",current.getBounds().width(),"drawable_height",current.getBounds().height(),"view_width",view.getWidth(),"view_height",view.getHeight(),"display_left",target.left,"display_top",target.top,"display_right",target.right,"display_bottom",target.bottom,"fit_mode","fit_center","cropped",false));
        });
    }
    private final class ContainedCircleArt extends Drawable {
        final Bitmap bitmap,soft;final Paint paint=new Paint(3),mask=new Paint(3);final String attempt=UUID.randomUUID().toString();int lastWidth,lastHeight;
        final BitmapShader fill;final ColorMatrixColorFilter fillTone;final long started=SystemClock.elapsedRealtime();
        ContainedCircleArt(Bitmap bitmap){
            this.bitmap=bitmap;Bitmap background=bitmap;
            try{background=softEdges(bitmap);}catch(RuntimeException error){log.event("genre_background_blend","genre_art","failure",null,Diagnostics.obj("attempt_id",attempt,"exception",Diagnostics.exception(error),"edge_extension_fallback",true));}
            soft=background;fill=new BitmapShader(soft,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            ColorMatrix tone=new ColorMatrix();tone.setSaturation(.7f);ColorMatrix dim=new ColorMatrix(new float[]{.7f,0,0,0,0,0,.7f,0,0,0,0,0,.7f,0,0,0,0,0,1,0});tone.postConcat(dim);fillTone=new ColorMatrixColorFilter(tone);
            mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        }
        private Bitmap softEdges(Bitmap source){
            float reduction=32f/Math.max(source.getWidth(),source.getHeight());int w=Math.max(1,Math.round(source.getWidth()*reduction)),h=Math.max(1,Math.round(source.getHeight()*reduction));
            Bitmap small=Bitmap.createScaledBitmap(source,w,h,true);int[] pixels=new int[w*h],temp=new int[w*h];small.getPixels(pixels,0,w,0,0,w,h);
            for(int pass=0;pass<2;pass++)for(int axis=0;axis<2;axis++){
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){int a=0,r=0,g=0,b=0;for(int d=-2;d<=2;d++){int xx=axis==0?Math.max(0,Math.min(w-1,x+d)):x,yy=axis==1?Math.max(0,Math.min(h-1,y+d)):y;int c=pixels[yy*w+xx];a+=Color.alpha(c);r+=Color.red(c);g+=Color.green(c);b+=Color.blue(c);}temp[y*w+x]=Color.argb(a/5,r/5,g/5,b/5);}
                int[] swap=pixels;pixels=temp;temp=swap;
            }
            return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
        }
        @Override public void draw(Canvas canvas){
            Rect bounds=getBounds();if(bounds.isEmpty())return;float diameter=Math.min(bounds.width(),bounds.height()),scale=diameter/bitmap.getWidth();
            float width=bitmap.getWidth()*scale,height=bitmap.getHeight()*scale;RectF target=new RectF(bounds.exactCenterX()-width/2,bounds.exactCenterY()-height/2,bounds.exactCenterX()+width/2,bounds.exactCenterY()+height/2);
            paint.setShader(null);paint.setColorFilter(null);paint.setColor(0xff0d100d);canvas.drawOval(new RectF(bounds),paint);
            float backgroundScale=Math.max(bounds.width()/(float)soft.getWidth(),bounds.height()/(float)soft.getHeight());Matrix mapping=new Matrix();mapping.setScale(backgroundScale,backgroundScale);mapping.postTranslate(bounds.exactCenterX()-soft.getWidth()*backgroundScale/2,bounds.exactCenterY()-soft.getHeight()*backgroundScale/2);fill.setLocalMatrix(mapping);
            paint.setShader(fill);paint.setColorFilter(fillTone);canvas.drawOval(new RectF(bounds),paint);paint.setShader(null);paint.setColorFilter(null);
            int layer=canvas.saveLayer(new RectF(bounds),null);canvas.drawBitmap(bitmap,null,target,paint);
            int[] alpha={Color.TRANSPARENT,Color.WHITE,Color.WHITE,Color.TRANSPARENT};
            Shader vertical=new LinearGradient(0,target.top,0,target.bottom,alpha,new float[]{0,.10f,.92f,1},Shader.TileMode.CLAMP);
            mask.setShader(vertical);canvas.drawRect(new RectF(bounds),mask);canvas.restoreToCount(layer);
            if(lastWidth!=bounds.width()||lastHeight!=bounds.height()){
                lastWidth=bounds.width();lastHeight=bounds.height();log.event("genre_circle_art_presented","genre_art","success",null,Diagnostics.obj("attempt_id",attempt,"elapsed_ms",SystemClock.elapsedRealtime()-started,"bitmap_width",bitmap.getWidth(),"bitmap_height",bitmap.getHeight(),"circle_diameter",diameter,"display_left",target.left,"display_top",target.top,"display_right",target.right,"display_bottom",target.bottom,"fit_mode","full_width_art_with_vertical_blend","background_mode","blurred_cover","background_width",soft.getWidth(),"background_height",soft.getHeight(),"horizontal_feather",0,"vertical_feather",height*.10f,"bottom_feather",height*.08f,"rectangle_border_drawn",false,"outer_clip","existing_circle"));
            }
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}@Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    void showStudioArt(ImageView view,UiData.Art art,int index){
        List<String> candidates=new ArrayList<>();for(String address:List.of(art.logo(),art.thumb(),art.poster()))if(!address.isEmpty()&&!candidates.contains(address))candidates.add(address);
        Object binding=new Object();view.setTag(binding);studioCircle(view,binding,candidates,0,art.hero(),index);
    }
    private void studioCircle(ImageView view,Object binding,List<String> candidates,int candidate,String fallback,int index){
        if(closed||view.getTag()!=binding)return;
        if(candidate<candidates.size()){
            preload(candidates.get(candidate),secondary).thenAccept(bitmap->onMain(()->{if(closed||view.getTag()!=binding)return;if(transparent(bitmap))view.setImageDrawable(new CircleArt(bitmap,index,true));else studioCircle(view,binding,candidates,candidate+1,fallback,index);}));return;
        }
        if(fallback.isEmpty()){view.setImageDrawable(new ColorDrawable(0xff11130f));log.event("studio_circle_art_presented","studio_art","progress",null,Diagnostics.obj("index",index,"artwork_supplied",false));return;}
        preload(fallback,secondary).thenAccept(bitmap->onMain(()->{if(closed||view.getTag()!=binding)return;if(bitmap!=null)view.setImageDrawable(new CircleArt(bitmap,index,false));else log.event("studio_circle_art_presented","studio_art","failure",null,Diagnostics.obj("index",index,"artwork_supplied",true,"decode_available",false));}));
    }
    private final class CircleArt extends Drawable {
        private static final Map<Bitmap,Rect> LOGO_BOUNDS=new WeakHashMap<>();
        final Bitmap bitmap;final int index;final boolean logo;final Rect visible;final Paint paint=new Paint(3);int lastWidth,lastHeight;
        CircleArt(Bitmap bitmap,int index,boolean logo){
            this.bitmap=bitmap;this.index=index;this.logo=logo;Rect content=new Rect(0,0,bitmap.getWidth(),bitmap.getHeight());
            if(logo)try{content=visibleLogoBounds(bitmap);}catch(RuntimeException error){log.event("studio_circle_content_bounds","studio_art","failure",null,Diagnostics.obj("index",index,"exception",Diagnostics.exception(error),"full_bitmap_fallback",true));}
            visible=content;
        }
        private static Rect visibleLogoBounds(Bitmap bitmap){
            Rect cached=LOGO_BOUNDS.get(bitmap);if(cached!=null)return cached;
            int width=bitmap.getWidth(),height=bitmap.getHeight(),left=width,top=height,right=0,bottom=0;int[] row=new int[width];
            for(int y=0;y<height;y++){bitmap.getPixels(row,0,width,0,y,width,1);for(int x=0;x<width;x++)if(Color.alpha(row[x])!=0){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=y+1;}}
            Rect content=right>left&&bottom>top?new Rect(left,top,right,bottom):new Rect(0,0,width,height);LOGO_BOUNDS.put(bitmap,content);return content;
        }
        @Override public void draw(Canvas canvas){
            Rect bounds=getBounds();float diameter=Math.min(bounds.width(),bounds.height()),scale=diameter*.94f/(float)Math.hypot(bitmap.getWidth(),bitmap.getHeight());
            // Center the visible mark, retaining its existing size and every source pixel.
            // Provider logos can contain asymmetric transparent padding (for example ABC).
            float left=bounds.exactCenterX()-visible.exactCenterX()*scale,top=bounds.exactCenterY()-visible.exactCenterY()*scale;
            RectF target=new RectF(left,top,left+bitmap.getWidth()*scale,top+bitmap.getHeight()*scale);
            paint.setColor(0xff0d100d);canvas.drawOval(new RectF(bounds),paint);canvas.drawBitmap(bitmap,null,target,paint);
            if(lastWidth!=bounds.width()||lastHeight!=bounds.height()){lastWidth=bounds.width();lastHeight=bounds.height();log.event("studio_circle_art_presented","studio_art","success",null,Diagnostics.obj("index",index,"artwork_supplied",true,"whole_bitmap",true,"bitmap_width",bitmap.getWidth(),"bitmap_height",bitmap.getHeight(),"circle_diameter",diameter,"display_left",target.left,"display_top",target.top,"display_right",target.right,"display_bottom",target.bottom,"visible_source_left",visible.left,"visible_source_top",visible.top,"visible_source_right",visible.right,"visible_source_bottom",visible.bottom,"visible_display_left",left+visible.left*scale,"visible_display_top",top+visible.top*scale,"visible_display_right",left+visible.right*scale,"visible_display_bottom",top+visible.bottom*scale,"fit_mode","visible_content_centered_inside_circle","pixel_scale_unchanged",true,"transparent_studio_logo",logo,"cropped",false));}
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}@Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    void showLogo(ImageView view,android.widget.TextView fallback,String address){
        view.setTag(address);view.setVisibility(android.view.View.GONE);fallback.setVisibility(android.view.View.VISIBLE);
        if(address==null||address.isEmpty())return;Bitmap cached=cached(address);if(cached!=null){presentLogo(view,fallback,address,cached);return;}
        preload(address).thenAccept(bitmap->main.post(()->{if(!closed&&address.equals(view.getTag()))presentLogo(view,fallback,address,bitmap);}));
    }
    private void presentLogo(ImageView view,android.widget.TextView fallback,String address,Bitmap bitmap){
        if(!address.equals(view.getTag()))return;boolean transparent=transparent(bitmap);
        if(transparent){view.setImageBitmap(bitmap);view.setVisibility(android.view.View.VISIBLE);fallback.setVisibility(android.view.View.GONE);}
        log.event("title_logo_presented","artwork_logo",transparent?"success":"progress",null,Diagnostics.obj("provider_logo_supplied",true,"transparent_bitmap",transparent,"logo_displayed",transparent,"text_fallback",!transparent));
    }
    private static boolean transparent(Bitmap bitmap){
        if(bitmap!=null&&bitmap.hasAlpha())for(int y=0;y<bitmap.getHeight();y+=Math.max(1,bitmap.getHeight()/32))for(int x=0;x<bitmap.getWidth();x+=Math.max(1,bitmap.getWidth()/32))if(Color.alpha(bitmap.getPixel(x,y))<32)return true;
        return false;
    }
    private void onMain(Runnable action){if(Looper.myLooper()==Looper.getMainLooper())action.run();else main.post(action);}
    void warmStudioMarks(List<CatalogBrowser.Row> rows){
        Diagnostics.Operation op=new Diagnostics.Operation("studio_mark_prefetch");List<CompletableFuture<Bitmap>> tasks=new ArrayList<>();
        for(CatalogBrowser.Row row:rows){UiData.Art art=row.info().art();String address=!art.logo().isEmpty()?art.logo():!art.thumb().isEmpty()?art.thumb():art.poster();if(!address.isEmpty())tasks.add(preload(address,secondary));}
        log.event("studio_mark_prefetch","artwork_logo","started",op,Diagnostics.obj("studio_count",rows.size(),"artwork_count",tasks.size(),"credential_headers_sent",false));
        CompletableFuture.allOf(tasks.toArray(new CompletableFuture<?>[0])).whenComplete((ignored,error)->{int ready=0;for(CompletableFuture<Bitmap> task:tasks)if(!task.isCompletedExceptionally()&&task.getNow(null)!=null)ready++;op.finish(log,closed?"cancel":error!=null||ready<tasks.size()?"failure":"success",Diagnostics.obj("artwork_count",tasks.size(),"ready_count",ready,"credential_headers_sent",false,"exception",error==null?null:Diagnostics.exception(error)));});
    }
    void showStudioLogo(android.widget.TextView view,UiData.Art art){showStudioLogo(view,art,false);}
    void showStudioLogo(android.widget.TextView view,UiData.Art art,boolean accentSelected){
        List<String> candidates=new ArrayList<>();for(String address:List.of(art.logo(),art.thumb(),art.poster()))if(!address.isEmpty()&&!candidates.contains(address))candidates.add(address);
        Object binding=new Object();view.setTag(binding);view.setForeground(null);studioLogo(view,binding,candidates,0,accentSelected);
    }
    private void studioLogo(android.widget.TextView view,Object binding,List<String> candidates,int index,boolean accentSelected){
        if(closed||view.getTag()!=binding)return;
        if(index>=candidates.size()){view.post(()->{if(view.isAttachedToWindow()&&view.getTag()==binding)log.event("studio_logo_presented","artwork_logo","success",null,Diagnostics.obj("candidate_count",candidates.size(),"transparent_bitmap",false,"logo_displayed",false,"text_fallback",true,"click_target_preserved",true));});return;}
        preload(candidates.get(index),secondary).thenAccept(bitmap->onMain(()->{
            if(closed||view.getTag()!=binding)return;
            if(!transparent(bitmap)){studioLogo(view,binding,candidates,index+1,accentSelected);return;}
            view.setText("");view.setBackground(new NormalSelectionLogo(new StudioLogo(bitmap,false,log),accentSelected));
            view.post(()->{if(view.isAttachedToWindow()&&view.getTag()==binding)log.event("studio_logo_presented","artwork_logo","success",null,Diagnostics.obj("candidate_count",candidates.size(),"candidate_index",index,"transparent_bitmap",true,"logo_displayed",true,"text_fallback",false,"click_target_preserved",true,"selected_logo_tint",false,"existing_underline_retained",accentSelected));});
        }));
    }
    /** Keep original logo pixels; retain the existing underline at its exact bounds. */
    private static final class NormalSelectionLogo extends Drawable {
        private final Drawable original;private final boolean underline;private final Paint paint=new Paint(3);
        NormalSelectionLogo(Drawable original,boolean underline){this.original=original;this.underline=underline;}
        @Override protected void onBoundsChange(Rect bounds){original.setBounds(bounds);}
        @Override public boolean isStateful(){return underline;}
        @Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
        @Override public void draw(Canvas canvas){
            original.draw(canvas);if(!underline)return;
            boolean focused=false;for(int state:getState())if(state==android.R.attr.state_selected||state==android.R.attr.state_focused)focused=true;
            if(focused){Rect bounds=getBounds();paint.setColor(TvUi.CORAL);paint.setStrokeWidth(2);canvas.drawLine(bounds.exactCenterX()-18,bounds.bottom-1,bounds.exactCenterX()+18,bounds.bottom-1,paint);}
        }
        @Override public void setAlpha(int alpha){original.setAlpha(alpha);}
        @Override public void setColorFilter(ColorFilter filter){original.setColorFilter(filter);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    private static final class StudioLogo extends Drawable {
        final Bitmap bitmap;final boolean accentSelected;final Diagnostics log;final Rect visible;final Paint paint=new Paint(3);
        final String attempt=UUID.randomUUID().toString();final long started=SystemClock.elapsedRealtime();int lastWidth,lastHeight;
        StudioLogo(Bitmap bitmap,boolean accentSelected,Diagnostics log){
            this.bitmap=bitmap;this.accentSelected=accentSelected;this.log=log;Rect content=new Rect(0,0,bitmap.getWidth(),bitmap.getHeight());
            try{content=CircleArt.visibleLogoBounds(bitmap);}catch(RuntimeException error){log.event("studio_arc_content_bounds","studio_arc_art","failure",null,Diagnostics.obj("attempt_id",attempt,"elapsed_ms",SystemClock.elapsedRealtime()-started,"exception",Diagnostics.exception(error),"full_bitmap_fallback",true));}
            visible=content;
        }
        @Override public boolean isStateful(){return accentSelected;}@Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
        @Override public void draw(Canvas canvas){
            boolean selected=false;for(int state:getState())if(state==android.R.attr.state_selected||state==android.R.attr.state_focused)selected=true;
            paint.setColorFilter(accentSelected&&selected?new PorterDuffColorFilter(TvUi.CORAL,PorterDuff.Mode.SRC_IN):null);
            Rect bounds=getBounds();float scale=Math.min(Math.min(70f,bounds.width()-6f)/bitmap.getWidth(),Math.min(34f,bounds.height()-8f)/bitmap.getHeight());
            // Correct transparent padding inside the fixed arc slot, never the slot or underline.
            float left=bounds.exactCenterX()-visible.exactCenterX()*scale,top=bounds.exactCenterY()-visible.exactCenterY()*scale;
            canvas.drawBitmap(bitmap,null,new RectF(left,top,left+bitmap.getWidth()*scale,top+bitmap.getHeight()*scale),paint);
            if(lastWidth!=bounds.width()||lastHeight!=bounds.height()){
                lastWidth=bounds.width();lastHeight=bounds.height();log.event("studio_arc_art_presented","studio_arc_art","success",null,Diagnostics.obj("attempt_id",attempt,"elapsed_ms",SystemClock.elapsedRealtime()-started,"bitmap_width",bitmap.getWidth(),"bitmap_height",bitmap.getHeight(),"visible_source_left",visible.left,"visible_source_top",visible.top,"visible_source_right",visible.right,"visible_source_bottom",visible.bottom,"slot_width",bounds.width(),"slot_height",bounds.height(),"visible_display_left",left+visible.left*scale,"visible_display_top",top+visible.top*scale,"visible_display_right",left+visible.right*scale,"visible_display_bottom",top+visible.bottom*scale,"pixel_scale",scale,"pixel_scale_unchanged",true,"arc_slot_and_highlight_unchanged",true,"cropped",false));
            }
            if(accentSelected&&selected){paint.setColorFilter(null);paint.setColor(TvUi.CORAL);paint.setStrokeWidth(2);canvas.drawLine(bounds.exactCenterX()-18,bounds.bottom-1,bounds.exactCenterX()+18,bounds.bottom-1,paint);}
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}@Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    CompletableFuture<Void> prepare(List<CatalogBrowser.Row> rows,int start,int end,boolean heroes){List<CompletableFuture<Bitmap>> work=new ArrayList<>();for(int i=Math.max(0,start);i<Math.min(rows.size(),end);i++){UiData.Art art=rows.get(i).info().art();work.add(preload(art.poster(),pool,0));if(heroes){work.add(preload(art.hero(),secondary,0));work.add(preload(art.logo(),secondary,0));}}return CompletableFuture.allOf(work.toArray(new CompletableFuture<?>[0]));}
    CompletableFuture<Bitmap> preload(String address){return preload(address,pool,0);}
    CompletableFuture<Bitmap> preloadAhead(String address){return preload(address,ahead,2);}
    private CompletableFuture<Bitmap> preload(String address,ThreadPoolExecutor scheduler){return preload(address,scheduler,0);}
    private CompletableFuture<Bitmap> preload(String address,ThreadPoolExecutor scheduler,int priority){
        if(closed||address==null||address.isEmpty())return CompletableFuture.completedFuture(null);Bitmap bitmap=cache.get(address);if(bitmap!=null)return CompletableFuture.completedFuture(bitmap);
        CompletableFuture<Bitmap> existing=flights.get(address);if(existing!=null){Work work=queued.get(address);if(work!=null)work.promote(scheduler,priority);return existing;}
        CompletableFuture<Bitmap> result=new CompletableFuture<>();existing=flights.putIfAbsent(address,result);if(existing!=null)return existing;
        if(SystemClock.elapsedRealtime()-failures.getOrDefault(address,Long.MIN_VALUE/2)<30000){flights.remove(address,result);result.complete(null);return result;}
        try{Work task=new Work(address,priority,scheduler,()->{
            Diagnostics.Operation op=new Diagnostics.Operation("artwork");operations.add(op);long started=SystemClock.elapsedRealtime();
            try{
                File saved=file(address);if(saved.isFile())try{Bitmap loaded=read(saved);cache.put(address,loaded);saved.setLastModified(System.currentTimeMillis());result.complete(loaded);op.finish(log,"success",Diagnostics.obj("cache","disk","credential_headers_sent",false,"disk_decode_off_ui_thread",true));return;}catch(IOException error){boolean removed=saved.delete();log.event("artwork_disk_read","artwork_cache","failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"invalid_cache_removed",removed,"network_retry",true));}
                String url=address;byte[] bytes=null;
                for(int hop=0;hop<4;hop++){
                    if(!PlaybackPlan.https(url))throw new IOException("Unsupported artwork destination");op.check();String attempt=UUID.randomUUID().toString();okhttp3.Request request=new okhttp3.Request.Builder().url(url).header("User-Agent",DisneyAuth.userAgent()).build();
                    okhttp3.Call call=ProviderHttp.ART.newCall(ProviderHttp.traced(request,log,op,"artwork",attempt));Runnable cancellation=call::cancel;op.onCancel(cancellation);
                    try{
                        try(okhttp3.Response response=call.execute()){
                        int status=response.code();log.event("artwork_http","artwork",status>=200&&status<300?"success":status>=300&&status<400?"progress":"failure",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"route",Diagnostics.route(url),"redirect_hop",hop,"elapsed_ms",SystemClock.elapsedRealtime()-started));
                        if(status>=300&&status<400){url=new URI(url).resolve(response.header("Location")).toString();continue;}
                        if(status!=200)throw new IOException("Artwork HTTP failure");ByteArrayOutputStream output=new ByteArrayOutputStream();
                        if(response.body()==null)throw new IOException("Artwork body missing");try(InputStream input=response.body().byteStream()){byte[] buffer=new byte[8192];int count;while((count=input.read(buffer))!=-1){op.check();if(output.size()+count>6*1024*1024)throw new IOException("Artwork too large");output.write(buffer,0,count);}}
                        bytes=output.toByteArray();break;
                        }
                    }finally{op.removeCancel(cancellation);}
                }
                if(bytes==null)throw new IOException("Artwork redirect limit");Bitmap loaded=decode(bytes);
                op.check();if(closed)throw new InterruptedIOException("Artwork loader closed");cache.put(address,loaded);failures.remove(address);result.complete(loaded);
                boolean queued=queueDiskWrite(file(address),bytes,op);
                op.finish(log,"success",Diagnostics.obj("bytes",bytes.length,"width",loaded.getWidth(),"height",loaded.getHeight(),"credential_headers_sent",false,"disk_write_async",queued,"disk_persistence_required_for_display",false));
            }catch(Exception error){failures.put(address,SystemClock.elapsedRealtime());op.finish(log,op.cancelled?"cancel":"failure",Diagnostics.exception(error));result.complete(null);}finally{operations.remove(op);flights.remove(address,result);}
        });queued.put(address,task);scheduler.execute(task);}catch(RejectedExecutionException error){queued.remove(address);flights.remove(address,result);result.complete(null);log.event("artwork_queue","artwork_cache","cancel",null,Diagnostics.obj("loader_closed",closed,"exception",Diagnostics.exception(error)));}return result;
    }
    private Bitmap read(File saved)throws IOException{if(saved.length()>6*1024*1024)throw new IOException("Artwork cache exceeds size limit");return decode(java.nio.file.Files.readAllBytes(saved.toPath()));}
    private Bitmap decode(byte[] bytes)throws IOException{BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);options.inSampleSize=1;while(options.outWidth/options.inSampleSize>1400||options.outHeight/options.inSampleSize>1400)options.inSampleSize*=2;options.inJustDecodeBounds=false;Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);if(b==null)throw new IOException("Artwork decode failed");return b;}
    private void initializeDisk()throws IOException{long start=SystemClock.elapsedRealtime();File[] files=disk.listFiles((d,name)->name.endsWith(".img"));if(files==null)throw new IOException("Artwork cache listing unavailable");diskBytes=0;for(File f:files)diskBytes+=f.length();if(!closed&&diskBytes>128L*1024*1024)trimDisk();log.event("artwork_disk_index","artwork_cache",closed?"cancel":"success",null,Diagnostics.obj("elapsed_ms",SystemClock.elapsedRealtime()-start,"files_scanned",files.length,"disk_bytes",diskBytes,"off_ui_thread",true,"delivery_not_blocked",true));}
    private boolean queueDiskWrite(File saved,byte[] bytes,Diagnostics.Operation source){
        long queued=pendingDiskBytes.addAndGet(bytes.length);
        if(closed||queued>8L*1024*1024){pendingDiskBytes.addAndGet(-bytes.length);log.event("artwork_disk_queue","artwork_cache","cancel",source,Diagnostics.obj("reason",closed?"loader_closed":"bounded_queue","bitmap_delivered",true,"queued_bytes",queued,"budget_bytes",8L*1024*1024));return false;}
        try{diskWriter.execute(()->persistArt(saved,bytes,source));return true;}
        catch(RejectedExecutionException error){pendingDiskBytes.addAndGet(-bytes.length);log.event("artwork_disk_queue","artwork_cache","cancel",source,Diagnostics.obj("bitmap_delivered",true,"exception",Diagnostics.exception(error)));return false;}
    }
    private void persistArt(File saved,byte[] bytes,Diagnostics.Operation source){
        long start=SystemClock.elapsedRealtime();File temporary=new File(disk,saved.getName()+"."+UUID.randomUUID()+".part");
        try{
            if(closed){log.event("artwork_disk_write","artwork_cache","cancel",source,Diagnostics.obj("reason","loader_closed","bitmap_delivered",true));return;}
            if(diskBytes<0)initializeDisk();long previous=saved.isFile()?saved.length():0;
            if(diskBytes+bytes.length-previous>128L*1024*1024){if(SystemClock.elapsedRealtime()>=nextTrimAt)trimDisk();if(diskBytes+bytes.length-previous>128L*1024*1024){log.event("artwork_disk_write","artwork_cache","cancel",source,Diagnostics.obj("reason","cache_capacity","bitmap_delivered",true,"disk_bytes",diskBytes));return;}}
            java.nio.file.Files.write(temporary.toPath(),bytes);java.nio.file.Files.move(temporary.toPath(),saved.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);diskBytes+=bytes.length-previous;
            log.event("artwork_disk_write","artwork_cache","success",source,Diagnostics.obj("bytes",bytes.length,"elapsed_ms",SystemClock.elapsedRealtime()-start,"disk_bytes",diskBytes,"delivery_not_blocked",true,"off_ui_thread",true));
        }catch(Exception error){log.event("artwork_disk_write","artwork_cache",closed||Thread.currentThread().isInterrupted()?"cancel":"failure",source,Diagnostics.obj("elapsed_ms",SystemClock.elapsedRealtime()-start,"bitmap_delivered",true,"exception",Diagnostics.exception(error)));}
        finally{if(temporary.exists()&&!temporary.delete())log.event("artwork_disk_temporary_cleanup","artwork_cache","failure",source,Diagnostics.obj("temporary_cleanup_failed",true));pendingDiskBytes.addAndGet(-bytes.length);}
    }
    private void trimDisk()throws IOException{
        long start=SystemClock.elapsedRealtime();nextTrimAt=start+30000;File[] files=disk.listFiles((d,name)->name.endsWith(".img"));if(files==null)throw new IOException("Artwork cache listing unavailable");long size=0;int removed=0;for(File f:files)size+=f.length();
        Arrays.sort(files,Comparator.comparingLong(File::lastModified));for(File f:files){if(size<=112L*1024*1024)break;long count=f.length();if(f.delete()){size-=count;removed++;}}diskBytes=size;
        log.event("artwork_disk_trim","artwork_cache",size<=128L*1024*1024?"success":"failure",null,Diagnostics.obj("elapsed_ms",SystemClock.elapsedRealtime()-start,"files_scanned",files.length,"files_removed",removed,"disk_bytes",size,"delivery_not_blocked",true,"off_ui_thread",true));
    }
    void close(){closed=true;for(CompletableFuture<Bitmap> pending:flights.values())pending.complete(null);Thread cleanup=new Thread(()->{for(Diagnostics.Operation op:operations)op.cancel();pool.shutdownNow();secondary.shutdownNow();ahead.shutdownNow();int pending=diskWriter.shutdownNow().size();log.event("artwork_disk_queue","artwork_cache","cancel",null,Diagnostics.obj("reason","loader_closed","queued_tasks_cancelled",pending,"delivery_not_blocked",true));cache.evictAll();},"ArtworkCleanup");cleanup.start();}
}
