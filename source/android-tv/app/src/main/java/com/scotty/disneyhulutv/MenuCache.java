package com.scotty.disneyhulutv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

/** Encrypted presentation cache, scoped to the freshly verified active profile.
 * Never grants authentication and never contains tokens, passwords or playback URLs. */
final class MenuCache {
    private static final String ALIAS="disney_hulu_menu_cache_v1";
    private static final long TTL_MS=15*60*1000;
    private final SharedPreferences prefs;
    private final Diagnostics log;
    record Snapshot(DisneyAuth.Menus menus,String avatar){}
    MenuCache(Context context,Diagnostics log){prefs=context.getSharedPreferences("encrypted_menu_cache",Context.MODE_PRIVATE);this.log=log;}
    private String scope(DisneyAuth.Profile profile,String context){return profile.id()+"|"+profile.avatarId()+"|"+profile.pinProtected()+"|"+profile.kidsMode()+"|"+profile.exitProtected()+"|"+context;}
    private SecretKey key()throws Exception{
        KeyStore keys=KeyStore.getInstance("AndroidKeyStore");keys.load(null);
        if(keys.containsAlias(ALIAS))return (SecretKey)keys.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    Snapshot read(DisneyAuth.Profile profile,String context,Diagnostics.Operation op){
        long began=SystemClock.elapsedRealtime();
        if(profile==null||!prefs.contains("data")){log.event("menu_cache_read","startup_cache","success",op,Diagnostics.obj("menus_hit",false,"avatar_hit",false,"reason","no_snapshot","elapsed_ms",SystemClock.elapsedRealtime()-began));return new Snapshot(null,"");}
        try{
            String encoded=prefs.getString("data","");if(encoded.length()>1024*1024)throw new IllegalStateException("Menu cache size bound");
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)));cipher.updateAAD((BuildConfig.APPLICATION_ID+"/menu-v1").getBytes(StandardCharsets.UTF_8));
            JSONObject saved=new JSONObject(new String(cipher.doFinal(Base64.decode(encoded,Base64.NO_WRAP)),StandardCharsets.UTF_8));
            if(saved.getInt("schema")!=4||!scope(profile,context).equals(saved.getString("scope"))){log.event("menu_cache_read","startup_cache","cancel",op,Diagnostics.obj("scope_match",false,"private_values_omitted",true,"elapsed_ms",SystemClock.elapsedRealtime()-began));return new Snapshot(null,"");}
            String avatar=saved.optString("avatar","");if(!avatar.isEmpty()&&!PlaybackPlan.https(avatar))throw new IllegalStateException("Invalid cached artwork route");
            long age=System.currentTimeMillis()-saved.optLong("menus_at",0);DisneyAuth.Menus menus=null;
            if(age>=0&&age<TTL_MS&&saved.optJSONObject("menus")!=null){JSONObject value=saved.getJSONObject("menus");Map<String,CatalogBrowser.Row> destinations=new LinkedHashMap<>();JSONObject navigation=value.getJSONObject("destinations");for(Iterator<String> it=navigation.keys();it.hasNext();){String name=it.next();destinations.put(name,row(navigation.getJSONObject(name),0));}menus=new DisneyAuth.Menus(page(value.getJSONObject("brands"),0),page(value.getJSONObject("categories"),0),Map.copyOf(destinations),avatar);}
            log.event("menu_cache_read","startup_cache","success",op,Diagnostics.obj("encrypted",true,"scope_match",true,"menus_hit",menus!=null,"avatar_hit",!avatar.isEmpty(),"menu_age_ms",age,"ttl_ms",TTL_MS,"authentication_granted",false,"brand_count",menus==null?0:menus.brands().rows().size(),"category_count",menus==null?0:menus.categories().rows().size(),"featured_art_present",menus!=null&&menus.categories().rows().stream().anyMatch(row->row.label().equals("Featured")&&!row.info().art().hero().isEmpty()),"elapsed_ms",SystemClock.elapsedRealtime()-began));return new Snapshot(menus,avatar);
        }catch(Exception error){log.event("menu_cache_read","startup_cache","failure",op,Diagnostics.obj("elapsed_ms",SystemClock.elapsedRealtime()-began,"exception",Diagnostics.exception(error),"network_rebuild_available",true));return new Snapshot(null,"");}
    }
    void write(DisneyAuth.Profile profile,String context,DisneyAuth.Menus menus,String avatar,Diagnostics.Operation op){
        if(profile==null)return;long began=SystemClock.elapsedRealtime();
        try{
            JSONObject saved=Diagnostics.obj("schema",4,"scope",scope(profile,context),"avatar",avatar,"menus_at",menus==null?0:System.currentTimeMillis());
            if(menus!=null){JSONObject destinations=new JSONObject();for(var entry:menus.destinations().entrySet())destinations.put(entry.getKey(),row(entry.getValue(),0));saved.put("menus",Diagnostics.obj("brands",page(menus.brands(),0),"categories",page(menus.categories(),0),"destinations",destinations));}
            byte[] plain=saved.toString().getBytes(StandardCharsets.UTF_8);if(plain.length>512*1024)throw new IllegalStateException("Menu cache size bound");
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());cipher.updateAAD((BuildConfig.APPLICATION_ID+"/menu-v1").getBytes(StandardCharsets.UTF_8));byte[] encrypted=cipher.doFinal(plain);
            if(!prefs.edit().putString("data",Base64.encodeToString(encrypted,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).commit())throw new IllegalStateException("Menu cache write failed");
            log.event("menu_cache_write","startup_cache","success",op,Diagnostics.obj("encrypted",true,"menu_present",menus!=null,"avatar_present",!avatar.isEmpty(),"bytes",encrypted.length,"credentials_stored",false,"elapsed_ms",SystemClock.elapsedRealtime()-began));
        }catch(Exception error){log.event("menu_cache_write","startup_cache","failure",op,Diagnostics.obj("elapsed_ms",SystemClock.elapsedRealtime()-began,"exception",Diagnostics.exception(error),"browsing_retained",true));}
    }
    void clear(Diagnostics.Operation op)throws Exception{if(!prefs.edit().clear().commit())throw new IllegalStateException("Menu cache removal failed");log.event("menu_cache_cleared","startup_cache","success",op,Diagnostics.obj("private_presentation_removed",true));}
    private static void bounded(int depth){if(depth>8)throw new IllegalArgumentException("Menu cache nesting bound");}
    private static JSONObject info(UiData.Info i){return Diagnostics.obj("art",Diagnostics.obj("hero",i.art().hero(),"poster",i.art().poster(),"thumb",i.art().thumb(),"logo",i.art().logo()),"summary",i.summary(),"metadata",i.metadata(),"genres",new JSONArray(i.genres()),"badge",i.badge(),"service",i.service(),"credits",i.credits(),"episode",i.episode(),"duration",i.duration(),"progress",i.progress(),"remaining",i.remaining(),"kind",i.kind());}
    private static UiData.Info info(JSONObject i)throws Exception{JSONObject a=i.getJSONObject("art");List<String> genres=new ArrayList<>();JSONArray g=i.getJSONArray("genres");for(int n=0;n<g.length();n++)genres.add(g.getString(n));return new UiData.Info(new UiData.Art(a.getString("hero"),a.getString("poster"),a.getString("thumb"),a.getString("logo")),i.getString("summary"),i.getString("metadata"),List.copyOf(genres),i.getString("badge"),i.getString("service"),i.getString("credits"),i.getInt("episode"),i.getLong("duration"),i.getDouble("progress"),i.getLong("remaining"),i.getString("kind"));}
    private static JSONObject ref(CatalogBrowser.Ref r,int depth)throws Exception{
        if(r==null)return null;bounded(depth);JSONObject result=Diagnostics.obj("kind",r.kind(),"id",r.id(),"offset",r.offset(),"params",new JSONObject(r.params()));
        if(r.feed()!=null){JSONArray pending=new JSONArray();for(var child:r.feed().remaining())pending.put(ref(child,depth+1));result.put("feed",Diagnostics.obj("title",r.feed().title(),"info",info(r.feed().info()),"remaining",pending,"visited",new JSONArray(r.feed().visited()),"sections",r.feed().sections()==null?null:page(r.feed().sections(),depth+1),"format",r.feed().format().name(),"observed",new JSONArray(r.feed().observed().stream().map(Enum::name).collect(java.util.stream.Collectors.toList()))));}return result;
    }
    private static CatalogBrowser.Ref ref(JSONObject r,int depth)throws Exception{
        if(r==null)return null;bounded(depth);Map<String,String> params=new LinkedHashMap<>();JSONObject p=r.getJSONObject("params");for(Iterator<String> it=p.keys();it.hasNext();){String name=it.next();params.put(name,p.getString(name));}
        CatalogBrowser.FeedCursor feed=null;JSONObject f=r.optJSONObject("feed");if(f!=null){List<CatalogBrowser.Ref> pending=new ArrayList<>();JSONArray a=f.getJSONArray("remaining");if(a.length()>256)throw new IllegalArgumentException("Menu source count bound");for(int n=0;n<a.length();n++)pending.add(ref(a.getJSONObject(n),depth+1));Set<String> visited=new HashSet<>();a=f.getJSONArray("visited");for(int n=0;n<a.length();n++)visited.add(a.getString(n));feed=new CatalogBrowser.FeedCursor(f.getString("title"),info(f.getJSONObject("info")),pending,visited,f.optJSONObject("sections")==null?null:page(f.getJSONObject("sections"),depth+1));}
        if(feed!=null){JSONObject stored=r.getJSONObject("feed");Set<CatalogBrowser.Format> observed=new HashSet<>();JSONArray values=stored.optJSONArray("observed");if(values!=null)for(int n=0;n<values.length();n++)observed.add(CatalogBrowser.Format.valueOf(values.getString(n)));feed=new CatalogBrowser.FeedCursor(feed.title(),feed.info(),feed.remaining(),feed.visited(),feed.sections(),CatalogBrowser.Format.valueOf(stored.optString("format","ALL")),observed);}
        return new CatalogBrowser.Ref(r.getString("kind"),r.getString("id"),r.getInt("offset"),feed,params);
    }
    private static JSONObject row(CatalogBrowser.Row r,int depth)throws Exception{return Diagnostics.obj("label",r.label(),"description",r.description(),"target",ref(r.target(),depth+1),"play",play(r.play()),"info",info(r.info()));}
    private static CatalogBrowser.Row row(JSONObject r,int depth)throws Exception{bounded(depth);JSONObject play=r.optJSONObject("play");return new CatalogBrowser.Row(r.getString("label"),r.getString("description"),ref(r.optJSONObject("target"),depth+1),play==null?null:new CatalogBrowser.PlayRef(play.isNull("resource")?null:play.getString("resource"),play.isNull("deeplink")?null:play.getString("deeplink"),play.getBoolean("linear")),info(r.getJSONObject("info")));}
    private static JSONObject play(CatalogBrowser.PlayRef p){return p==null?null:Diagnostics.obj("resource",p.resourceId(),"deeplink",p.deeplinkId(),"linear",p.linear());}
    private static CatalogBrowser.PlayRef play(JSONObject p)throws Exception{return p==null?null:new CatalogBrowser.PlayRef(p.isNull("resource")?null:p.getString("resource"),p.isNull("deeplink")?null:p.getString("deeplink"),p.getBoolean("linear"));}
    static JSONObject page(CatalogBrowser.Page p,int depth)throws Exception{
        bounded(depth);/* Opaque Watchlist context is deliberately absent from this schema. */JSONArray rows=new JSONArray();for(var r:p.rows())rows.put(row(r,depth+1));JSONObject genres=new JSONObject();for(var e:p.genres().entrySet()){JSONArray list=new JSONArray();for(var r:e.getValue())list.put(row(r,depth+1));genres.put(e.getKey(),list);}
        var s=p.selection();return Diagnostics.obj("title",p.title(),"description",p.description(),"rows",rows,"info",info(p.info()),"next",ref(p.next(),depth+1),"pagination",p.pagination(),"play",play(p.play()),"trailer",play(p.trailer()),"genres",genres,"sections",p.sections()==null?null:page(p.sections(),depth+1),"selection",s==null?null:Diagnostics.obj("origin",ref(s.origin(),depth+1),"format",s.format().name(),"observed",new JSONArray(s.observed().stream().map(Enum::name).collect(java.util.stream.Collectors.toList())),"complete",s.complete()));
    }
    static CatalogBrowser.Page page(JSONObject p,int depth)throws Exception{
        bounded(depth);List<CatalogBrowser.Row> rows=new ArrayList<>();JSONArray a=p.getJSONArray("rows");if(a.length()>600)throw new IllegalArgumentException("Catalog row count bound");for(int n=0;n<a.length();n++)rows.add(row(a.getJSONObject(n),depth+1));Map<String,List<CatalogBrowser.Row>> genres=new LinkedHashMap<>();JSONObject g=p.optJSONObject("genres");if(g!=null)for(Iterator<String> it=g.keys();it.hasNext();){String name=it.next();List<CatalogBrowser.Row> list=new ArrayList<>();JSONArray values=g.getJSONArray(name);if(values.length()>600)throw new IllegalArgumentException("Genre row count bound");for(int n=0;n<values.length();n++)list.add(row(values.getJSONObject(n),depth+1));genres.put(name,List.copyOf(list));}
        JSONObject s=p.optJSONObject("selection");CatalogBrowser.BrowseSelection selection=null;if(s!=null){Set<CatalogBrowser.Format> observed=new HashSet<>();a=s.getJSONArray("observed");for(int n=0;n<a.length();n++)observed.add(CatalogBrowser.Format.valueOf(a.getString(n)));selection=new CatalogBrowser.BrowseSelection(ref(s.optJSONObject("origin"),depth+1),CatalogBrowser.Format.valueOf(s.getString("format")),observed,s.getBoolean("complete"));}
        return new CatalogBrowser.Page(p.getString("title"),p.getString("description"),List.copyOf(rows),ref(p.optJSONObject("next"),depth+1),p.optString("pagination",""),Diagnostics.obj("encrypted_presentation_cache",true),play(p.optJSONObject("play")),Map.copyOf(genres),info(p.getJSONObject("info")),play(p.optJSONObject("trailer")),null,p.optJSONObject("sections")==null?null:page(p.getJSONObject("sections"),depth+1),selection);
    }
}
