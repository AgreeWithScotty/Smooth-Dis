package com.scotty.disneyhulutv;

import android.content.Context;
import java.util.*;
import org.json.*;

/** Two-minute fresh / ten-minute retained cache; every access needs a verified scope lease. */
final class CatalogMemoryCache {
    private record Entry(CatalogBrowser.Page page,long written){}
    private static final class Lease {
        final String scope;final long epoch;final Diagnostics.Operation op;final long began=System.currentTimeMillis();long sourceWritten=Long.MAX_VALUE;String library="";
        Lease(String scope,long epoch,Diagnostics.Operation op){this.scope=scope;this.epoch=epoch;this.op=op;String kind=op.kind.toLowerCase(Locale.ROOT);if(kind.contains("watchlist"))library="watchlist";else if(kind.contains("continue"))library="continue";}
    }
    private final LinkedHashMap<String,Entry> pages=new LinkedHashMap<>(16,.75f,true);
    private final ThreadLocal<Lease> leases=new ThreadLocal<>();private final ThreadLocal<Boolean> refreshing=ThreadLocal.withInitial(()->false);
    private final CatalogDiskCache disk;private String scope="";private int rows;private long epoch;
    CatalogMemoryCache(Context context,Diagnostics log){disk=new CatalogDiskCache(context,log);}
    synchronized void scope(String value,Diagnostics log,Diagnostics.Operation op){
        if(!scope.equals(value)){if(!scope.isEmpty())disk.clear();pages.clear();rows=0;epoch++;scope=value;log.event("catalog_cache_scope","catalog_cache","success",op,Diagnostics.obj("scope_changed",true,"private_scope_omitted",true));}lease(value,op);
    }
    synchronized void lease(String value,Diagnostics.Operation op){if(!scope.equals(value))throw new IllegalStateException("Replaced verified cache scope");Lease current=leases.get();if(current==null||current.op!=op||current.epoch!=epoch)leases.set(new Lease(value,epoch,op));}
    private boolean valid(Lease lease){return lease!=null&&lease.epoch==epoch&&lease.scope.equals(scope)&&!lease.op.cancelled&&!lease.op.navigationAbandoned;}
    synchronized void clear(){pages.clear();rows=0;scope="";epoch++;disk.clear();}
    void revalidating(boolean value){refreshing.set(value);}
    synchronized void library(String name){Lease lease=leases.get();if(valid(lease))lease.library=name;}
    synchronized void edited(String name){disk.edited(name);if(name.equals("watchlist")){Iterator<Entry> values=pages.values().iterator();while(values.hasNext()){Entry entry=values.next();if(entry.page().save()!=null){rows-=entry.page().rows().size();values.remove();}}}}
    synchronized CatalogBrowser.Page get(String key,Diagnostics log,Diagnostics.Operation op){
        Lease lease=leases.get();if(!valid(lease))return null;Entry entry=pages.get(key);String layer="memory";
        if(entry==null){CatalogDiskCache.Saved saved=disk.read(scope,key,op);if(saved!=null){entry=new Entry(saved.page(),saved.written());remember(key,entry);layer="disk";}}
        if(!valid(lease))return null;long age=entry==null?Long.MAX_VALUE:System.currentTimeMillis()-entry.written();long invalidated=lease.library.equals("continue")?disk.progressAt:lease.library.equals("watchlist")?disk.watchlistAt:0;
        long hard=entry!=null&&(entry.page().save()!=null||entry.page().rows().isEmpty()||Set.of("movie","series","season").contains(entry.page().info().kind()))?120000:600000;
        boolean stale=age>=120000,hit=entry!=null&&age>=0&&age<hard&&entry.written()>invalidated&&(!refreshing.get()||!stale||key.startsWith("navigation:"));
        log.event("catalog_cache_read","catalog_cache","success",op,Diagnostics.obj("hit",hit,"layer",layer,"stale",hit&&stale,"age_ms",entry==null?-1:age,"fresh_ms",120000,"ttl_ms",600000,"revalidating",refreshing.get(),"library_invalidated",entry!=null&&entry.written()<=invalidated,"authentication_granted",false));
        if(!hit)return null;if(!key.startsWith("navigation:"))lease.sourceWritten=Math.min(lease.sourceWritten,entry.written());return marked(entry.page(),stale,age);
    }
    private CatalogBrowser.Page marked(CatalogBrowser.Page p,boolean stale,long age){
        JSONObject facts=new JSONObject();try{for(Iterator<String> it=p.structure().keys();it.hasNext();){String name=it.next();facts.put(name,p.structure().get(name));}facts.put("catalog_cache_stale",stale).put("catalog_cache_age_ms",age);}catch(JSONException error){throw new IllegalStateException(error);}
        return new CatalogBrowser.Page(p.title(),p.description(),p.rows(),p.next(),p.pagination(),facts,p.play(),p.genres(),p.info(),p.trailer(),p.save(),p.sections(),p.selection());
    }
    synchronized CatalogBrowser.Page put(String key,CatalogBrowser.Page page){Lease lease=leases.get();if(!valid(lease)||lease.library.equals("watchlist")&&lease.began<disk.watchlistAt||lease.library.equals("continue")&&lease.began<disk.progressAt)return page;long written=Math.min(System.currentTimeMillis(),lease.sourceWritten);CatalogBrowser.Page value=marked(page,System.currentTimeMillis()-written>=120000,System.currentTimeMillis()-written);remember(key,new Entry(value,written));disk.write(scope,key,value,written,lease.op);return value;}
    private void remember(String key,Entry entry){Entry old=pages.put(key,entry);if(old!=null)rows-=old.page().rows().size();rows+=entry.page().rows().size();Iterator<Entry> values=pages.values().iterator();while((pages.size()>64||rows>5000)&&values.hasNext()){rows-=values.next().page().rows().size();values.remove();}}
}
