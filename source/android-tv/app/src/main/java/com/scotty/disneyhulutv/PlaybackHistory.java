package com.scotty.disneyhulutv;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

/** Public catalog metadata/actions for this TV's history, keyed by a hashed profile. */
final class PlaybackHistory {
    private final SharedPreferences prefs;
    private final PlaybackProgress progress;
    private final Diagnostics log;
    PlaybackHistory(Context context,PlaybackProgress progress,Diagnostics log){prefs=context.getSharedPreferences("playback_history",Context.MODE_PRIVATE);this.progress=progress;this.log=log;}
    private static String identity(CatalogBrowser.Row row){if(row.target()!=null)return row.target().id().replaceFirst("^entity-","");CatalogBrowser.PlayRef play=row.play();return play==null?"":!play.deeplinkId().isEmpty()?play.deeplinkId().replaceFirst("^entity-",""):play.resourceId();}
    synchronized String seasonFor(String profile,CatalogBrowser.PlayRef selected){
        try{
            JSONArray entries=new JSONArray(prefs.getString(PlaybackProgress.hash(profile),"[]"));
            for(int i=0;i<entries.length();i++){
                JSONObject entry=entries.optJSONObject(i);
                if(entry!=null && entry.has("season") && selected.equals(decode(entry).play()))
                    return new CatalogBrowser.Ref("season",entry.getString("season"),0).id();
            }
        }catch(Exception error){log.event("history_season_read","playback_history","failure",null,Diagnostics.exception(error));}
        return null;
    }
    synchronized void remember(String profile,CatalogBrowser.Row row,String season){
        if(row==null||row.play()==null||row.play().linear()||identity(row).isEmpty())return;
        try{String key=PlaybackProgress.hash(profile);JSONArray old=new JSONArray(prefs.getString(key,"[]")),next=new JSONArray();next.put(encode(row).put("season",season));for(int i=0;i<old.length()&&next.length()<40;i++){JSONObject entry=old.optJSONObject(i);if(entry!=null&&!identity(decode(entry)).equals(identity(row)))next.put(entry);}if(!prefs.edit().putString(key,next.toString()).commit())throw new java.io.IOException("History storage failed");log.event("local_history_saved","playback_history","success",null,Diagnostics.obj("entry_count",next.length(),"returned_catalog_actions_only",true,"profile_and_title_values_omitted",true));}
        catch(Exception error){log.event("local_history_save","playback_history","failure",null,Diagnostics.exception(error));}
    }
    synchronized CatalogBrowser.Page merge(String profile,CatalogBrowser.Page remote){
        List<CatalogBrowser.Row> rows=new ArrayList<>();Set<String> seen=new HashSet<>();int localCount=0;
        try{JSONArray recent=new JSONArray(prefs.getString(PlaybackProgress.hash(profile),"[]"));for(int i=0;i<recent.length();i++){CatalogBrowser.Row row=decode(recent.getJSONObject(i));PlaybackProgress.State state=progress.read(profile,row.play());if(state==null)continue;seen.add(identity(row));if(!state.completed()&&state.position()>0){rows.add(new CatalogBrowser.Row(row.label(),row.description(),row.target(),row.play(),row.info().withPlayback(state)));localCount++;}}}
        catch(Exception error){log.event("local_history_read","playback_history","failure",null,Diagnostics.exception(error));}
        for(CatalogBrowser.Row row:remote.rows())if(seen.add(identity(row)))rows.add(row);
        log.event("continue_watching_merged","playback_history","success",null,Diagnostics.obj("local_entries",localCount,"provider_rows",remote.rows().size(),"visible_rows",rows.size(),"profile_scoped",true,"private_values_omitted",true));
        return new CatalogBrowser.Page("Continue watching",remote.description(),List.copyOf(rows),remote.next(),remote.pagination(),remote.structure(),remote.play(),remote.genres(),remote.info().withKind("continue_watching"),null,null,remote.sections());
    }
    synchronized void clear(String profile)throws Exception{if(!prefs.edit().remove(PlaybackProgress.hash(profile)).commit())throw new java.io.IOException("History removal failed");log.event("local_history_cleared","playback_history","success",null,Diagnostics.obj("profile_values_omitted",true));}
    private static JSONObject encode(CatalogBrowser.Row row)throws JSONException{
        UiData.Info i=row.info();UiData.Art a=i.art();CatalogBrowser.PlayRef p=row.play();CatalogBrowser.Ref t=row.target();
        return Diagnostics.obj("label",row.label(),"description",row.description(),"target",t==null?JSONObject.NULL:Diagnostics.obj("kind",t.kind(),"id",t.id()),"play",Diagnostics.obj("resource",p.resourceId(),"deeplink",p.deeplinkId()),"art",new JSONArray(List.of(a.hero(),a.poster(),a.thumb(),a.logo())),"summary",i.summary(),"metadata",i.metadata(),"genres",new JSONArray(i.genres()),"badge",i.badge(),"service",i.service(),"credits",i.credits(),"episode",i.episode(),"duration",i.duration(),"kind",i.kind());
    }
    private static CatalogBrowser.Row decode(JSONObject value)throws JSONException{
        JSONObject target=value.optJSONObject("target"),play=value.getJSONObject("play");JSONArray art=value.getJSONArray("art"),g=value.getJSONArray("genres");List<String> genres=new ArrayList<>();for(int n=0;n<g.length();n++)genres.add(g.getString(n));
        CatalogBrowser.Ref ref=target==null?null:new CatalogBrowser.Ref(target.getString("kind"),target.getString("id"),0);CatalogBrowser.PlayRef action=new CatalogBrowser.PlayRef(play.getString("resource"),play.getString("deeplink"),false);
        UiData.Info info=new UiData.Info(new UiData.Art(art.getString(0),art.getString(1),art.getString(2),art.getString(3)),value.getString("summary"),value.getString("metadata"),List.copyOf(genres),value.getString("badge"),value.getString("service"),value.getString("credits"),value.getInt("episode"),value.getLong("duration"),-1,-1,value.getString("kind"));
        return new CatalogBrowser.Row(value.getString("label"),value.getString("description"),ref,action,info);
    }
}
