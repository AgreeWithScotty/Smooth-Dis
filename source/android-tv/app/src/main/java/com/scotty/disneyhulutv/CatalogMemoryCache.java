package com.scotty.disneyhulutv;

import android.os.SystemClock;
import java.util.*;

/** Short-lived, bounded presentation/action cache. Scope is freshly verified, never logged. */
final class CatalogMemoryCache {
    private record Entry(CatalogBrowser.Page page,long expires){}
    private final LinkedHashMap<String,Entry> pages=new LinkedHashMap<>(16,.75f,true);
    private String scope="";private int rows;
    synchronized void scope(String value,Diagnostics log,Diagnostics.Operation op){if(!scope.equals(value)){clear();scope=value;log.event("catalog_cache_scope","catalog_cache","success",op,Diagnostics.obj("scope_changed",true,"prior_entries_removed",true,"private_scope_omitted",true));}}
    synchronized void clear(){pages.clear();rows=0;scope="";}
    synchronized CatalogBrowser.Page get(String key,Diagnostics log,Diagnostics.Operation op){
        Entry entry=pages.get(key);boolean hit=entry!=null&&entry.expires()>SystemClock.elapsedRealtime();
        if(entry!=null&&!hit){pages.remove(key);rows-=entry.page().rows().size();}
        log.event("catalog_cache_read","catalog_cache","success",op,Diagnostics.obj("hit",hit,"entries",pages.size(),"ttl_ms",120000,"authentication_granted",false));return hit?entry.page():null;
    }
    synchronized CatalogBrowser.Page put(String key,CatalogBrowser.Page page){
        Entry old=pages.put(key,new Entry(page,SystemClock.elapsedRealtime()+120000));if(old!=null)rows-=old.page().rows().size();rows+=page.rows().size();
        Iterator<Entry> values=pages.values().iterator();while((pages.size()>64||rows>5000)&&values.hasNext()){rows-=values.next().page().rows().size();values.remove();}return page;
    }
}
