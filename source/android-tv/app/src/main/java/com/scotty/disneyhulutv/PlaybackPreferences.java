package com.scotty.disneyhulutv;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.media3.common.C;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.common.Tracks;

/** Portable profile preferences, never ephemeral Media3 track/group identifiers. */
@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
final class PlaybackPreferences {
    private final SharedPreferences prefs;private final String prefix;private final Diagnostics log;
    PlaybackPreferences(Context context,String profile,Diagnostics log){prefs=context.getSharedPreferences("playback_preferences",Context.MODE_PRIVATE);prefix=PlaybackProgress.hash(profile==null?"signed_out":profile)+"_";this.log=log;}
    boolean previews(){return prefs.getBoolean(prefix+"previews",true);}boolean remember(){return prefs.getBoolean(prefix+"remember",true);}
    int height(){return prefs.getInt(prefix+"height",0);}
    void set(String name,boolean value)throws Exception{if(!prefs.edit().putBoolean(prefix+name,value).commit())throw new java.io.IOException("Preference storage failed");log.event("playback_preference_saved","settings","success",null,Diagnostics.obj("preference",name,"enabled",value,"profile_values_omitted",true));}
    void height(int value)throws Exception{if(value!=0&&value!=720&&value!=480)throw new IllegalArgumentException("Unsupported quality preference");if(!prefs.edit().putInt(prefix+"height",value).commit())throw new java.io.IOException("Preference storage failed");log.event("playback_preference_saved","settings","success",null,Diagnostics.obj("preference","maximum_height","value",value));}
    TrackSelectionParameters apply(TrackSelectionParameters current){
        TrackSelectionParameters.Builder b=current.buildUpon();int max=height();if(max>0)b.setMaxVideoSize(Integer.MAX_VALUE,max);
        if(remember()){
            String audio=prefs.getString(prefix+"audio","");String text=prefs.getString(prefix+"text","");if(!audio.isEmpty())b.setPreferredAudioLanguage(audio);
            if(prefs.getBoolean(prefix+"text_off",false))b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).setIgnoredTextSelectionFlags(~C.SELECTION_FLAG_FORCED).setPreferredTextLanguage(null).setPreferredTextRoleFlags(0);
            else if(!text.isEmpty())b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).setIgnoredTextSelectionFlags(0).setPreferredTextLanguage(text);
        }
        return b.build();
    }
    private static boolean regularTextOff(TrackSelectionParameters parameters){
        boolean override=false;for(var selection:parameters.overrides.values())if(selection.getType()==C.TRACK_TYPE_TEXT){override=true;break;}
        return parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)||!override&&parameters.preferredTextLanguages.isEmpty()&&parameters.ignoredTextSelectionFlags==~C.SELECTION_FLAG_FORCED;
    }
    void remember(Tracks tracks,TrackSelectionParameters parameters){
        if(!remember())return;
        try{
            String audio="",text="";for(Tracks.Group group:tracks.getGroups())for(int index=0;index<group.length;index++)if(group.isTrackSelected(index)){String language=group.getTrackFormat(index).language;if(language==null||!language.matches("[A-Za-z0-9-]{1,35}"))continue;if(group.getType()==C.TRACK_TYPE_AUDIO)audio=language;if(group.getType()==C.TRACK_TYPE_TEXT)text=language;}
            // Media3 1.11.1's native None option preserves forced translations, clears
            // preferred text language and ignores other selection flags. It does not
            // disable the entire text renderer. Retain that exact portable behavior.
            boolean off=regularTextOff(parameters);SharedPreferences.Editor edit=prefs.edit().putBoolean(prefix+"text_off",off);if(!audio.isEmpty())edit.putString(prefix+"audio",audio);if(off)edit.remove(prefix+"text");else if(!text.isEmpty())edit.putString(prefix+"text",text);
            if(!edit.commit())throw new java.io.IOException("Track preference storage failed");
            log.event("track_preferences_saved","player_tracks","success",null,Diagnostics.obj("audio_language",audio,"text_language",off?"":text,"text_disabled",off,"regular_text_off",off,"forced_translations_preserved",!parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT),"ephemeral_track_ids_persisted",false));
        }catch(Exception e){log.event("track_preferences_save","player_tracks","failure",null,Diagnostics.exception(e));}
    }
}
