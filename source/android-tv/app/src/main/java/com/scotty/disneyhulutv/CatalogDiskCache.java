package com.scotty.disneyhulutv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;
import android.os.SystemClock;
import android.security.keystore.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

/** Bounded, encrypted presentation records. No sessions, signed URLs, opaque state or media. */
final class CatalogDiskCache {
    record Saved(CatalogBrowser.Page page,long written){}
    private static final String ALIAS="disney_hulu_catalog_cache_v1";
    private static SecretKey secret;
    private final File directory;private final Diagnostics log;private final SharedPreferences prefs;
    private final ThreadPoolExecutor writer=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(16),r->{Thread t=new Thread(r,"CatalogDiskWriter");t.setPriority(Thread.MIN_PRIORITY);return t;});
    private final LinkedHashMap<File,Long> sizes=new LinkedHashMap<>();private boolean indexed;private long bytes,queued;
    private volatile String namespace;volatile long progressAt,watchlistAt;
    CatalogDiskCache(Context context,Diagnostics log){this.log=log;directory=new File(context.getNoBackupFilesDir(),"catalog-pages-v1");prefs=context.getSharedPreferences("catalog_cache_epoch",Context.MODE_PRIVATE);namespace=prefs.getString("namespace","v1");progressAt=prefs.getLong("progress_at",0);watchlistAt=prefs.getLong("watchlist_at",0);}
    private static synchronized SecretKey key()throws Exception{if(secret!=null)return secret;KeyStore keys=KeyStore.getInstance("AndroidKeyStore");keys.load(null);if(keys.containsAlias(ALIAS))secret=(SecretKey)keys.getKey(ALIAS,null);else{KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());secret=generator.generateKey();}return secret;}
    private String identity(String scope,String name){return PlaybackProgress.hash(namespace+"|"+scope+"|"+name);}
    private byte[] aad(String id){return (BuildConfig.APPLICATION_ID+"/catalog-v1/"+id).getBytes(StandardCharsets.UTF_8);}
    Saved read(String scope,String name,Diagnostics.Operation op){long began=SystemClock.elapsedRealtime();if(Looper.myLooper()==Looper.getMainLooper())throw new IllegalStateException("Catalog disk read on UI thread");String id=identity(scope,name);File file=new File(directory,id+".bin");if(!file.isFile())return null;
        try{if(file.length()>300000||file.length()<29)throw new IOException("Catalog disk record bound");byte[] data=Files.readAllBytes(file.toPath());Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Arrays.copyOf(data,12)));cipher.updateAAD(aad(id));byte[] decoded=cipher.doFinal(Arrays.copyOfRange(data,12,data.length));if(decoded.length>2&&(decoded[0]&255)==31&&(decoded[1]&255)==139){try(InputStream in=new java.util.zip.GZIPInputStream(new ByteArrayInputStream(decoded));ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>2*1024*1024)throw new IOException("Expanded catalog record bound");out.write(buffer,0,n);}decoded=out.toByteArray();}}JSONObject value=new JSONObject(new String(decoded,StandardCharsets.UTF_8));long written=value.getLong("written"),age=System.currentTimeMillis()-written;if(value.getInt("schema")!=1||age<0||age>=600000)return null;CatalogBrowser.Page page=MenuCache.page(value.getJSONObject("page"),0);log.event("catalog_disk_read","catalog_cache","success",op,Diagnostics.obj("hit",true,"age_ms",age,"bytes",data.length,"encrypted",true,"off_ui_thread",true,"authentication_granted",false,"elapsed_ms",SystemClock.elapsedRealtime()-began));return new Saved(page,written);
        }catch(Exception error){log.event("catalog_disk_read","catalog_cache","failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"elapsed_ms",SystemClock.elapsedRealtime()-began,"network_rebuild_available",true));return null;}}
    void write(String scope,String name,CatalogBrowser.Page page,long written,Diagnostics.Operation op){
        String attempt=UUID.randomUUID().toString();
        if(page.save()!=null||Set.of("movie","series","season").contains(page.info().kind())||page.rows().isEmpty())return;
        String epoch=namespace,id=identity(scope,name);long estimate=Math.max(4096L,1500L*(page.rows().size()+(page.sections()==null?0:page.sections().rows().size())));
        synchronized(this){if(queued+estimate>8*1024*1024){writeEvent("cancel",op,attempt,Diagnostics.obj("reason","bounded_pending_metadata"));return;}queued+=estimate;}
        try{writer.execute(()->{
            long began=SystemClock.elapsedRealtime();File temporary=new File(directory,id+"-"+UUID.randomUUID()+".tmp");
            try{
                if(!epoch.equals(namespace)){writeEvent("cancel",op,attempt,Diagnostics.obj("reason","scope_replaced"));return;}
                byte[] plain=Diagnostics.obj("schema",1,"written",written,"page",MenuCache.page(page,0)).toString().getBytes(StandardCharsets.UTF_8);
                String text=new String(plain,StandardCharsets.UTF_8);boolean signed=text.matches("(?is).*https?[^\\\" ]*(?:token=|signature=|policy=|key-pair-id=|expires=).*");
                if(plain.length>2*1024*1024||signed){writeEvent("cancel",op,attempt,Diagnostics.obj("reason",signed?"signed_artwork_not_persisted":"plain_record_bound","plain_bytes",plain.length));return;}
                ByteArrayOutputStream packed=new ByteArrayOutputStream();try(java.util.zip.GZIPOutputStream gzip=new java.util.zip.GZIPOutputStream(packed)){gzip.write(plain);}
                byte[] compressed=packed.toByteArray();if(compressed.length>256000){writeEvent("cancel",op,attempt,Diagnostics.obj("reason","compressed_record_bound","bytes",compressed.length));return;}
                initialize();Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());cipher.updateAAD(aad(id));byte[] encrypted=cipher.doFinal(compressed);
                try(OutputStream out=new FileOutputStream(temporary)){out.write(cipher.getIV());out.write(encrypted);}
                if(!epoch.equals(namespace)){writeEvent("cancel",op,attempt,Diagnostics.obj("reason","scope_replaced"));return;}
                File target=new File(directory,id+".bin");Files.move(temporary.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING);
                Long previous=sizes.remove(target);bytes-=previous==null?0:previous;long length=target.length();sizes.put(target,length);bytes+=length;trim();
                writeEvent("success",op,attempt,Diagnostics.obj("bytes",length,"plain_bytes",plain.length,"compression","gzip","encoding_and_write_off_ui",true,"off_ui_thread",true,"foreground_delivery_not_blocked",true,"elapsed_ms",SystemClock.elapsedRealtime()-began,"credentials_stored",false,"playback_urls_stored",false));
            }catch(Exception error){writeEvent("failure",op,attempt,Diagnostics.exception(error));}
            finally{if(temporary.exists()&&!temporary.delete())log.event("catalog_disk_temporary_cleanup","catalog_cache","failure",null,Diagnostics.obj("delete_failed",true));synchronized(this){queued-=estimate;}}
        });}catch(RejectedExecutionException error){synchronized(this){queued-=estimate;}writeEvent("cancel",op,attempt,Diagnostics.obj("reason","task_queue_full"));}
    }
    private void writeEvent(String outcome,Diagnostics.Operation op,String attempt,JSONObject details){try{details.put("attempt_id",attempt);}catch(JSONException error){log.event("catalog_diagnostic_failure","diagnostics","failure",op,Diagnostics.exception(error));}log.event("catalog_disk_write","catalog_cache",outcome,op,details);}
    private void initialize()throws IOException{if(indexed)return;if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Catalog cache directory unavailable");File[] files=directory.listFiles((d,n)->n.endsWith(".bin"));if(files==null)throw new IOException("Catalog cache index unavailable");Arrays.sort(files,Comparator.comparingLong(File::lastModified));for(File file:files){sizes.put(file,file.length());bytes+=file.length();}indexed=true;trim();}
    private void trim()throws IOException{if(bytes<=12*1024*1024&&sizes.size()<=96)return;Iterator<Map.Entry<File,Long>> it=sizes.entrySet().iterator();while(it.hasNext()&&(bytes>10*1024*1024||sizes.size()>80)){var entry=it.next();if(entry.getKey().exists()&&!entry.getKey().delete())throw new IOException("Catalog cache trim failed");bytes-=entry.getValue();it.remove();}log.event("catalog_disk_trim","catalog_cache","success",null,Diagnostics.obj("bytes",bytes,"files",sizes.size(),"off_ui_thread",true));}
    void clear(){namespace=UUID.randomUUID().toString();prefs.edit().putString("namespace",namespace).apply();log.event("catalog_disk_invalidated","catalog_cache","success",null,Diagnostics.obj("namespace_replaced",true,"old_records_inaccessible",true,"disk_preference_write","scheduled_by_android"));}
    void edited(String library){long now=System.currentTimeMillis();if(library.equals("continue")){progressAt=now;prefs.edit().putLong("progress_at",now).apply();}else{watchlistAt=now;prefs.edit().putLong("watchlist_at",now).apply();}log.event("catalog_library_invalidated","catalog_cache","success",null,Diagnostics.obj("library",library,"next_read_fresh",true,"disk_preference_write","scheduled_by_android"));}
}
