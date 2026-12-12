package com.scotty.disneyhulutv;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.JSONObject;

/** Per-profile positions only: no names, URLs, credentials or provider telemetry IDs. */
final class PlaybackProgress {
    record State(long position,long duration,long updated,boolean completed){}
    private final SharedPreferences prefs;
    private final Diagnostics log;
    PlaybackProgress(Context context,Diagnostics log){prefs=context.getSharedPreferences("playback_positions",Context.MODE_PRIVATE);this.log=log;}
    static String hash(String value){try{byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));StringBuilder out=new StringBuilder();for(byte b:bytes)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
    private java.util.List<String> keys(String profile,CatalogBrowser.PlayRef action){java.util.List<String> keys=new java.util.ArrayList<>();String prefix=hash(profile)+"_";if(action.resourceId()!=null&&!action.resourceId().isEmpty())keys.add(prefix+hash("resource:"+action.resourceId()));if(action.deeplinkId()!=null&&!action.deeplinkId().isEmpty())keys.add(prefix+hash("deeplink:"+action.deeplinkId().replaceFirst("^entity-","")));return keys;}
    synchronized State read(String profile,CatalogBrowser.PlayRef action){if(profile==null||action==null||action.linear())return null;return readKeys(keys(profile,action));}
    synchronized State readForTitle(String profile,CatalogBrowser.Row row){
        State value=read(profile,row.play());if(value!=null||profile==null||row.target()==null||!java.util.Set.of("page","deeplink").contains(row.target().kind())||!CatalogBrowser.titleRow(row))return value;
        String own=row.target().id().replaceFirst("^entity-","");
        value=readKeys(java.util.List.of(hash(profile)+"_"+hash("deeplink:"+own)));
        if(value!=null)log.event("local_progress_title_binding","playback_progress","success",null,Diagnostics.obj("source","returned_entity_alias","position_ms",value.position(),"duration_ms",value.duration(),"profile_and_title_values_omitted",true));
        return value;
    }
    private State readKeys(java.util.List<String> keys){try{String raw=null;for(String key:keys)if((raw=prefs.getString(key,null))!=null)break;if(raw==null)return null;JSONObject value=new JSONObject(raw);long position=value.getLong("position"),duration=value.getLong("duration");if(position<0||duration<=0||position>duration||duration>604800000)return null;return new State(position,duration,value.getLong("updated"),value.getBoolean("completed"));}catch(Exception e){log.event("local_progress_read","playback_progress","failure",null,Diagnostics.exception(e));return null;}}
    synchronized void write(String profile,CatalogBrowser.PlayRef action,long position,long duration,boolean ended){
        if(profile==null||action==null||action.linear()||position<0||duration<=0)return;
        try{boolean completed=ended||position>=duration-Math.min(15000,duration/100);JSONObject value=Diagnostics.obj("position",Math.min(position,duration),"duration",duration,"updated",System.currentTimeMillis(),"completed",completed);SharedPreferences.Editor edit=prefs.edit();for(String key:keys(profile,action))edit.putString(key,value.toString());if(!edit.commit())throw new java.io.IOException("Position storage failed");log.event("local_progress_saved","playback_progress","success",null,Diagnostics.obj("position_ms",position,"duration_ms",duration,"completed",completed,"profile_and_action_values_omitted",true));}catch(Exception e){log.event("local_progress_save","playback_progress","failure",null,Diagnostics.exception(e));}
    }
    synchronized void clear(String profile)throws Exception{String prefix=hash(profile)+"_";SharedPreferences.Editor edit=prefs.edit();int count=0;for(String name:prefs.getAll().keySet())if(name.startsWith(prefix)){edit.remove(name);count++;}if(!edit.commit())throw new java.io.IOException("Position removal failed");log.event("local_progress_cleared","playback_progress","success",null,Diagnostics.obj("removed_count",count,"profile_values_omitted",true));}
}
