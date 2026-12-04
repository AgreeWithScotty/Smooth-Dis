package com.scotty.disneyhulutv;

import android.content.Context;
import android.graphics.Color;
import android.media.MediaDrm;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import androidx.media3.ui.DefaultTimeBar;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.*;
import org.json.*;

/** Native streaming/DRM. Account headers are confined to Disney's fixed license route. */
@androidx.annotation.OptIn(markerClass=UnstableApi.class)
final class PlaybackController {
    private final Diagnostics log;
    private final Diagnostics.Operation op;
    private static final int CONTROLS_TIMEOUT_MS=5000;
    private final Runnable ended;
    interface ProgressListener {void sample(long position,long duration,boolean completed,String reason);}
    private final ProgressListener progress;
    private final PlaybackPreferences preferences;
    private final java.util.function.Consumer<Boolean> awake;
    interface BackgroundListener {void playing(Diagnostics.Operation operation);void finished(String reason);}
    private final BackgroundListener background;
    private final ExoPlayer player;
    private final PlayerView video;
    private final LinearLayout banner;
    private final TextView status;
    private final Button retry;
    private final OkHttpClient streams,licenses;
    final FrameLayout view;
    private boolean rendered,released,backgroundStarted,backgroundFinished,endReturnQueued,initialPositionChecked,hostSuspended;
    private final long initialPosition;
    private int trackChangeGeneration;
    private long lastInputAt=SystemClock.elapsedRealtime();
    private String controlsReason="initial";
    private boolean navigatingControls;
    private MediaSession systemSession;
    private String systemTitle="Smooth Disney+";
    private long systemDuration=-1;
    private final android.os.Handler proofTimer=new android.os.Handler(android.os.Looper.getMainLooper());
    private long priorPosition;
    private static final class RequestTrace {final String id=UUID.randomUUID().toString();final AtomicInteger hop=new AtomicInteger();}

    static void recordEnvironment(Diagnostics log){
        Diagnostics.Operation operation=new Diagnostics.Operation("drm_environment");
        try{boolean secure=secureDevice(log,operation);operation.finish(log,"success",Diagnostics.obj("widevine_supported",true,"secure_capability",secure));}
        catch(Exception error){log.event("widevine_environment","playback_drm","failure",operation,Diagnostics.obj("exception",Diagnostics.exception(error)));operation.finish(log,"failure",Diagnostics.obj("widevine_supported",false));}
    }

    static boolean secureDevice(Diagnostics log,Diagnostics.Operation op)throws Exception{
        if(!MediaDrm.isCryptoSchemeSupported(C.WIDEVINE_UUID))throw new DisneyAuth.Failure("playback_drm","widevine_not_supported",0);
        MediaDrm drm=new MediaDrm(C.WIDEVINE_UUID);try{
            String level=drm.getPropertyString("securityLevel");boolean secure="L1".equals(level);
            log.event("widevine_environment","playback_drm","success",op,Diagnostics.obj("security_level",Set.of("L1","L2","L3").contains(level)?level:"other","secure_playback_capability",secure,"media3_release","1.11.1"));
            return secure;
        }finally{drm.release();}
    }
    PlaybackController(Context context,PlaybackPlan plan,Diagnostics log,Runnable ended,Runnable report,Runnable retryAction){
        this(context,plan,log,ended,report,retryAction,null,null,null,null,null);
    }
    PlaybackController(Context context,PlaybackPlan plan,Diagnostics log,Runnable ended,Runnable report,Runnable retryAction,PlaybackPreferences preferences,ProgressListener progress,Runnable next,java.util.function.Consumer<Boolean> awake){
        this(context,plan,log,ended,report,retryAction,null,preferences,progress,next,awake);
    }
    PlaybackController(Context context,PlaybackPlan plan,Diagnostics log,BackgroundListener background){
        this(context,plan,log,null,null,null,background,null,null,null,null);
    }
    private PlaybackController(Context context,PlaybackPlan plan,Diagnostics log,Runnable ended,Runnable report,Runnable retryAction,BackgroundListener background,PlaybackPreferences preferences,ProgressListener progress,Runnable next,java.util.function.Consumer<Boolean> awake){
        this.log=log;this.background=background;this.ended=ended;this.progress=progress;this.preferences=preferences;this.awake=awake;this.initialPosition=plan.position;op=new Diagnostics.Operation(background==null?"player":"background_trailer_player");
        // Media3's default logger may print signed URLs in exception messages.
        // All operational failures are captured below as redacted structured events.
        androidx.media3.common.util.Log.setLogLevel(androidx.media3.common.util.Log.LOG_LEVEL_OFF);
        log.event("operation_started","player","started",op,Diagnostics.obj("parent_operation_id",plan.parentOperation,"media3_release","1.11.1","background_trailer",background!=null));
        streams=client("stream",null,true);licenses=client("drm",plan.license,false);
        OkHttpDataSource.Factory streamFactory=new OkHttpDataSource.Factory(streams).setUserAgent(DisneyAuth.userAgent());
        OkHttpDataSource.Factory licenseFactory=new OkHttpDataSource.Factory(licenses).setUserAgent(DisneyAuth.userAgent());
        DefaultDrmSessionManagerProvider drm=new DefaultDrmSessionManagerProvider();drm.setDrmHttpDataSourceFactory(licenseFactory);
        DefaultMediaSourceFactory sources=new DefaultMediaSourceFactory(context).setDataSourceFactory(streamFactory).setDrmSessionManagerProvider(drm);
        player=new ExoPlayer.Builder(context).setMediaSourceFactory(sources).setSeekBackIncrementMs(10000).setSeekForwardIncrementMs(10000).build();
        if(preferences!=null)player.setTrackSelectionParameters(preferences.apply(player.getTrackSelectionParameters()));
        player.setAudioAttributes(AudioAttributes.DEFAULT,true);player.setHandleAudioBecomingNoisy(true);
        if(background!=null)player.setVolume(0);
        view=new FrameLayout(context){@Override public boolean dispatchKeyEvent(KeyEvent event){boolean before=controlsVisible();boolean handled=transportInput(event)||super.dispatchKeyEvent(event);remoteInput(event,before,handled);return handled;}};view.setBackgroundColor(Color.BLACK);
        video=new PlayerView(context);TvUi.borderless(video);video.setPlayer(player);video.setShowSubtitleButton(true);video.setShowNextButton(false);video.setShowPreviousButton(background==null&&!plan.resolved.linear());
        if(background==null&&!plan.resolved.linear()){View restart=video.findViewById(androidx.media3.ui.R.id.exo_prev);if(restart!=null){restart.setContentDescription("Restart");restart.setOnClickListener(v->{player.seekTo(0);player.play();controlsTimeout("restart");sampleProgress("restart",false);log.event("player_restarted","player_controls","success",op,Diagnostics.obj("position_ms",player.getCurrentPosition(),"same_media",true));});}}
        if(next!=null&&background==null&&video.findViewById(androidx.media3.ui.R.id.exo_basic_controls) instanceof ViewGroup actions){Button button=button(context,"Next episode",()->{sampleProgress("next_episode",false);next.run();});button.setContentDescription("Next episode");button.setTag("system_next_episode");actions.addView(button);}
        if(background==null){
            video.setControllerAutoShow(false);video.setControllerAnimationEnabled(false);video.setControllerShowTimeoutMs(CONTROLS_TIMEOUT_MS);
            video.setControllerVisibilityListener((PlayerView.ControllerVisibilityListener)visibility->{if(!released)log.event("player_controls_visibility","player_controls","success",op,Diagnostics.obj("visible",visibility==View.VISIBLE,"fully_visible",video.isControllerFullyVisible(),"visibility",visibility,"timeout_ms",video.getControllerShowTimeoutMs(),"reason",controlsReason,"since_input_ms",SystemClock.elapsedRealtime()-lastInputAt,"is_playing",player.isPlaying(),"play_when_ready",player.getPlayWhenReady(),"state",player.getPlaybackState()));});
        }
        if(video.findViewById(androidx.media3.ui.R.id.exo_progress) instanceof DefaultTimeBar bar){bar.setPlayedColor(TvUi.CORAL);bar.setScrubberColor(TvUi.CORAL);bar.setBufferedColor(TvUi.GRAY);}
        view.addView(video,new FrameLayout.LayoutParams(-1,-1));
        if(background!=null){video.setUseController(false);video.setControllerAutoShow(false);video.setFocusable(false);video.setClickable(false);view.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);view.setFocusable(false);view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);}
        banner=new LinearLayout(context);banner.setOrientation(LinearLayout.VERTICAL);banner.setPadding(16,12,16,12);banner.setBackgroundColor(0xDD080908);
        status=new TextView(context);status.setTextColor(Color.WHITE);status.setTextSize(17);banner.addView(status);banner.setVisibility(View.GONE);
        LinearLayout actions=new LinearLayout(context);
        actions.addView(button(context,"Diagnostic report",report));
        retry=button(context,"Retry this title",retryAction);retry.setVisibility(View.GONE);actions.addView(retry);banner.addView(actions);
        view.addView(banner,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        player.addListener(new Player.Listener(){
            @Override public void onEvents(Player ignored,Player.Events events){updateSystemState();}
            @Override public void onPlaybackStateChanged(int state){
                if(released)return;
                if(state==Player.STATE_BUFFERING||state==Player.STATE_READY){status.setText("");banner.setVisibility(View.GONE);if(state==Player.STATE_READY)checkInitialPosition();}
                else if(state==Player.STATE_ENDED){
                    sampleProgress("ended",true);op.finish(log,"success",Diagnostics.obj("ended",true,"video_frame_rendered",rendered));
                    if(background!=null)finishBackground("ended");else if(!endReturnQueued){endReturnQueued=true;log.event("playback_end_reached","player_completion","success",op,Diagnostics.obj("state",state,"position_ms",player.getCurrentPosition(),"duration_ms",player.getDuration(),"video_frame_rendered",rendered,"return_queued",true));view.post(()->{if(!released&&ended!=null){log.event("playback_end_return_requested","player_completion","success",op,Diagnostics.obj("callback_once",true));ended.run();}});}
                }
                log.event("player_state","player","progress",op,Diagnostics.obj("state",state,"loading_text_visible",status.length()>0,"status_banner_visible",banner.getVisibility()==View.VISIBLE));
            }
            @Override public void onRenderedFirstFrame(){
                if(released)return;rendered=true;banner.setVisibility(View.GONE);if(background==null&&!video.hasFocus())focusControls();
                Format format=player.getVideoFormat();
                log.event("video_first_frame","player","success",op,Diagnostics.obj("width",format==null?0:format.width,"height",format==null?0:format.height,"mime_type",format==null?null:format.sampleMimeType));
                revealBackground();
            }
            @Override public void onIsPlayingChanged(boolean playing){if(!released){log.event("player_playing","player",playing?"success":"progress",op,Diagnostics.obj("is_playing",playing,"suppression_reason",player.getPlaybackSuppressionReason()));if(awake!=null)awake.accept(playing&&!hostSuspended);if(playing&&background==null)controlsTimeout("playing");revealBackground();}}
            @Override public void onPlayWhenReadyChanged(boolean ready,int reason){if(!released&&background==null&&!endReturnQueued){controlsTimeout(ready?"resume":"pause");if(!ready){sampleProgress("pause",false);if(player.getPlayerError()==null){controlsReason="pause";video.showController();}}}}
            @Override public void onTimelineChanged(Timeline timeline,int reason){if(!released)checkInitialPosition();}
            @Override public void onPositionDiscontinuity(Player.PositionInfo old,Player.PositionInfo current,int reason){if(!released&&reason==Player.DISCONTINUITY_REASON_SEEK)sampleProgress("seek",false);}
            @Override public void onTrackSelectionParametersChanged(TrackSelectionParameters parameters){if(!released&&rendered&&preferences!=null)rememberTracks();}
            @Override public void onTracksChanged(Tracks tracks){if(released)return;java.util.Set<String> audio=new java.util.TreeSet<>(),text=new java.util.TreeSet<>();String selectedAudio="",selectedText="";for(Tracks.Group group:tracks.getGroups())for(int i=0;i<group.length;i++){Format f=group.getTrackFormat(i);String language=f.language==null?"und":f.language;if(group.getType()==C.TRACK_TYPE_AUDIO){audio.add(language);if(group.isTrackSelected(i))selectedAudio=language;}if(group.getType()==C.TRACK_TYPE_TEXT){text.add(language);if(group.isTrackSelected(i))selectedText=language;}}log.event("player_tracks","player_tracks","success",op,Diagnostics.obj("audio_languages",new JSONArray(audio),"text_languages",new JSONArray(text),"selected_audio",selectedAudio,"selected_text",selectedText,"text_disabled",player.getTrackSelectionParameters().disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)));if(trackChangeGeneration>0)rememberTracks();}
            @Override public void onPlayerError(PlaybackException error){
                if(released)return;
                if(awake!=null)awake.accept(false);sampleProgress("error",false);
                if(background==null){banner.setVisibility(View.VISIBLE);status.setText(error.errorCode==PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED||error.errorCode==PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT?"Connection lost. Check your connection, then retry this title.":"This title could not keep playing. Retry or open Diagnostic report.");retry.setVisibility(View.VISIBLE);retry.requestFocus();}
                log.event("player_error","player","failure",op,Diagnostics.obj("error_code",error.errorCode,"error_name",error.getErrorCodeName(),"exception",Diagnostics.exception(error)));
                op.finish(log,"failure",Diagnostics.obj("error_code",error.errorCode,"video_frame_rendered",rendered));
                finishBackground("player_failure");
            }
        });
        player.addAnalyticsListener(new AnalyticsListener(){
            @Override public void onDrmKeysLoaded(EventTime time){log.event("drm_keys_loaded","player_drm","success",op,Diagnostics.obj("android_cdm_accepted_license",true));}
        });
        String path=android.net.Uri.parse(plan.manifest).getPath();
        String mime=path!=null&&path.endsWith(".mpd")?MimeTypes.APPLICATION_MPD:MimeTypes.APPLICATION_M3U8;
        MediaItem.DrmConfiguration protection=new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID).setLicenseUri(plan.license).setForceDefaultLicenseUri(true).setLicenseRequestHeaders(Map.of("Authorization","Bearer "+plan.access,"X-DSS-Edge-Accept","vnd.dss.edge+json; version=2","X-Application-Version",BuildConfig.VERSION_NAME)).setMultiSession(true).build();
        player.setMediaItem(new MediaItem.Builder().setUri(plan.manifest).setMimeType(mime).setDrmConfiguration(protection).build());
        if(background==null&&plan.position>0)player.seekTo(plan.position);
        player.prepare();player.play();if(background==null)video.requestFocus();
        proofTimer.postDelayed(new Runnable(){@Override public void run(){if(released)return;long position=player.getCurrentPosition();androidx.media3.exoplayer.DecoderCounters counters=player.getVideoDecoderCounters();if(counters!=null)counters.ensureUpdated();log.event("playback_heartbeat","player",player.isPlaying()&&rendered&&position>priorPosition?"success":"progress",op,Diagnostics.obj("is_playing",player.isPlaying(),"position_advanced",position>priorPosition,"video_frame_rendered",rendered,"rendered_output_buffers",counters==null?0:counters.renderedOutputBufferCount,"controller_visible",controlsVisible(),"controls_timeout_ms",video.getControllerShowTimeoutMs(),"position_ms",position,"duration_ms",player.getDuration(),"play_when_ready",player.getPlayWhenReady(),"host_suspended",hostSuspended));sampleProgress("interval",false);priorPosition=position;proofTimer.postDelayed(this,10000);}},10000);
    }
    /** Foreground only: let Android route dedicated transport keys to this player. */
    void configureSystemSession(Context context,String title,Runnable stop,Runnable next){
        if(released||background!=null||systemSession!=null)return;
        systemTitle=title==null||title.isBlank()?"Smooth Disney+":title;
        systemSession=new MediaSession(context,"SmoothDisneyForeground");
        systemSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        systemSession.setCallback(new MediaSession.Callback(){
            @Override public void onPlay(){systemCommand("play",()->player.play());}
            @Override public void onPause(){systemCommand("pause",()->player.pause());}
            @Override public void onSeekTo(long position){systemCommand("seek",()->{if(player.isCurrentMediaItemSeekable())player.seekTo(Math.max(0,player.getDuration()>0?Math.min(position,player.getDuration()):position));});}
            @Override public void onFastForward(){systemCommand("forward",()->{if(player.isCurrentMediaItemSeekable())player.seekForward();});}
            @Override public void onRewind(){systemCommand("rewind",()->{if(player.isCurrentMediaItemSeekable())player.seekBack();});}
            @Override public void onSkipToPrevious(){systemCommand("restart",()->{if(player.isCurrentMediaItemSeekable()){player.seekTo(0);player.play();}});}
            @Override public void onSkipToNext(){if(next!=null)systemCommand("next_episode",next);}
            @Override public void onStop(){systemCommand("stop",stop);}
        },proofTimer);
        systemSession.setActive(!hostSuspended);updateSystemState();
        log.event("player_media_session","player_controls","success",op,Diagnostics.obj("active",systemSession.isActive(),"foreground_only",true,"next_available",next!=null,"stop_returns_to_menu",true,"private_metadata_included",false));
    }
    private void systemCommand(String action,Runnable command){
        String attempt=UUID.randomUUID().toString();long began=SystemClock.elapsedRealtime();
        if(released||background!=null||hostSuspended||command==null){log.event("player_media_session_action","player_controls","cancel",op,Diagnostics.obj("attempt_id",attempt,"action",action,"released",released,"host_suspended",hostSuspended));return;}
        long position=player.getCurrentPosition();boolean ready=player.getPlayWhenReady();
        try{command.run();if(!released){controlsTimeout("system_"+action);sampleProgress("system_"+action,false);updateSystemState();}
            log.event("player_media_session_action","player_controls","success",op,Diagnostics.obj("attempt_id",attempt,"action",action,"elapsed_ms",SystemClock.elapsedRealtime()-began,"position_before_ms",position,"position_after_ms",released?null:player.getCurrentPosition(),"play_when_ready_before",ready,"play_when_ready_after",released?null:player.getPlayWhenReady(),"player_released",released));
        }catch(RuntimeException error){log.event("player_media_session_action","player_controls","failure",op,Diagnostics.obj("attempt_id",attempt,"action",action,"elapsed_ms",SystemClock.elapsedRealtime()-began,"exception",Diagnostics.exception(error)));}
    }
    private void updateSystemState(){
        if(released||systemSession==null)return;
        int state=player.getPlayerError()!=null?PlaybackState.STATE_ERROR:player.getPlaybackState()==Player.STATE_ENDED?PlaybackState.STATE_STOPPED:player.getPlaybackState()==Player.STATE_BUFFERING?PlaybackState.STATE_BUFFERING:player.isPlaying()?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED;
        long actions=PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_STOP;
        if(player.isCurrentMediaItemSeekable())actions|=PlaybackState.ACTION_SEEK_TO|PlaybackState.ACTION_FAST_FORWARD|PlaybackState.ACTION_REWIND|PlaybackState.ACTION_SKIP_TO_PREVIOUS;
        if(video.findViewWithTag("system_next_episode")!=null)actions|=PlaybackState.ACTION_SKIP_TO_NEXT;
        systemSession.setPlaybackState(new PlaybackState.Builder().setActions(actions).setBufferedPosition(player.getBufferedPosition()).setState(state,Math.max(0,player.getCurrentPosition()),player.isPlaying()?player.getPlaybackParameters().speed:0,SystemClock.elapsedRealtime()).build());
        long duration=player.getDuration();if(duration!=systemDuration){systemDuration=duration;MediaMetadata.Builder meta=new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,systemTitle).putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE,systemTitle);if(duration>0)meta.putLong(MediaMetadata.METADATA_KEY_DURATION,duration);systemSession.setMetadata(meta.build());}
    }
    private void checkInitialPosition(){if(initialPositionChecked||background!=null)return;long duration=player.getDuration();if(duration<=0)return;initialPositionChecked=true;if(initialPosition>0&&initialPosition>=duration-Math.min(15000,duration/100)){player.seekTo(0);log.event("completed_resume_restarted","player_controls","success",op,Diagnostics.obj("saved_position_ms",initialPosition,"duration_ms",duration));}}
    private void sampleProgress(String reason,boolean completed){if(progress!=null&&rendered&&!released&&player.getDuration()>0)progress.sample(Math.max(0,player.getCurrentPosition()),player.getDuration(),completed,reason);}
    private void rememberTracks(){int generation=++trackChangeGeneration;view.postDelayed(()->{if(!released&&generation==trackChangeGeneration&&preferences!=null)preferences.remember(player.getCurrentTracks(),player.getTrackSelectionParameters());},300);}
    void hostStopped(){if(released||background!=null)return;hostSuspended=true;sampleProgress("background",false);player.pause();if(systemSession!=null)systemSession.setActive(false);video.onPause();if(awake!=null)awake.accept(false);log.event("player_host_stopped","player_lifecycle","success",op,Diagnostics.obj("paused",!player.getPlayWhenReady(),"position_ms",player.getCurrentPosition(),"player_retained",true));}
    void hostStarted(){if(released||background!=null||!hostSuspended)return;hostSuspended=false;if(systemSession!=null)systemSession.setActive(true);video.onResume();controlsTimeout("foreground_paused");video.showController();log.event("player_host_started","player_lifecycle","success",op,Diagnostics.obj("paused",!player.getPlayWhenReady(),"position_ms",player.getCurrentPosition(),"user_resume_required",true));}
    private void revealBackground(){
        if(background==null||released||backgroundStarted||backgroundFinished||!rendered||!player.isPlaying())return;
        backgroundStarted=true;player.setVolume(1);
        log.event("background_trailer_started","player","success",op,Diagnostics.obj("video_frame_rendered",rendered,"is_playing",player.isPlaying(),"volume",player.getVolume(),"controller_enabled",video.getUseController(),"player_view_has_focus",view.hasFocus(),"surface_view",video.getVideoSurfaceView() instanceof SurfaceView));
        background.playing(op);
    }
    private void finishBackground(String reason){
        if(background==null||released||backgroundFinished)return;backgroundFinished=true;player.setVolume(0);
        view.post(()->{if(!released)background.finished(reason);});
    }
    private Button button(Context context,String label,Runnable action){Button b=new Button(context);b.setText(label);TvUi.style(b);b.setSaveEnabled(false);b.setOnClickListener(v->action.run());return b;}
    void focusControls(){if(!released&&background==null){lastInputAt=SystemClock.elapsedRealtime();controlsTimeout("initial_focus");video.showController();View play=video.findViewById(androidx.media3.ui.R.id.exo_play_pause);if(play!=null)play.requestFocus();else video.requestFocus();}}
    private boolean controlsVisible(){return background==null&&video!=null&&video.isControllerFullyVisible();}
    private void controlsTimeout(String reason){if(released||background!=null)return;controlsReason=reason;video.setControllerShowTimeoutMs(player.getPlayWhenReady()?CONTROLS_TIMEOUT_MS:0);}
    private boolean transportInput(KeyEvent event){
        if(released||background!=null||banner.getVisibility()==View.VISIBLE)return false;
        int key=event.getKeyCode();boolean select=key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER;
        boolean seek=key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT;
        boolean peek=key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN;
        if(!select&&!seek&&!peek)return false;
        if(!controlsVisible())navigatingControls=false;
        if(navigatingControls)return false;
        if(event.getAction()!=KeyEvent.ACTION_DOWN)return true;
        long before=player.getCurrentPosition();boolean playing=player.getPlayWhenReady();String action;
        if(select){if(event.getRepeatCount()>0)return true;if(playing)player.pause();else player.play();action=playing?"pause":"play";}
        else if(seek){if(key==KeyEvent.KEYCODE_DPAD_LEFT)player.seekBack();else player.seekForward();action=event.getRepeatCount()>0?"scrub":"seek";}
        else{navigatingControls=true;action="peek_controls";}
        controlsTimeout(action);video.showController();View play=video.findViewById(androidx.media3.ui.R.id.exo_play_pause);if(play!=null)play.requestFocus();
        log.event("player_dpad_action","player_controls","success",op,Diagnostics.obj("attempt_id",UUID.randomUUID().toString(),"key_code",key,"repeat_count",event.getRepeatCount(),"action",action,"position_before_ms",before,"position_after_ms",player.getCurrentPosition(),"play_when_ready_before",playing,"play_when_ready_after",player.getPlayWhenReady(),"controls_navigation",navigatingControls,"seek_forward_increment_ms",player.getSeekForwardIncrement()));return true;
    }
    private void remoteInput(KeyEvent event,boolean before,boolean handled){
        int key=event.getKeyCode();if(released||background!=null||key==KeyEvent.KEYCODE_BACK||key==KeyEvent.KEYCODE_VOLUME_UP||key==KeyEvent.KEYCODE_VOLUME_DOWN||key==KeyEvent.KEYCODE_VOLUME_MUTE)return;
        if(event.getAction()==KeyEvent.ACTION_DOWN){lastInputAt=SystemClock.elapsedRealtime();controlsTimeout("remote_input");log.event("player_remote_input","player_controls","success",op,Diagnostics.obj("attempt_id",UUID.randomUUID().toString(),"key_code",key,"repeat_count",event.getRepeatCount(),"input_handled",handled,"controls_before",before,"controls_after",controlsVisible(),"state",player.getPlaybackState(),"play_when_ready",player.getPlayWhenReady(),"position_ms",player.getCurrentPosition(),"duration_ms",player.getDuration(),"seek_forward_increment_ms",player.getSeekForwardIncrement()));}
    }
    boolean dismissControls(){
        if(released||background!=null||!controlsVisible())return false;
        controlsReason="remote_back";navigatingControls=false;video.hideController();video.requestFocus();
        log.event("player_back_dismissed_controls","player_controls","success",op,Diagnostics.obj("controls_visible_after",controlsVisible(),"playback_retained",true,"is_playing",player.isPlaying(),"play_when_ready",player.getPlayWhenReady(),"state",player.getPlaybackState(),"position_ms",player.getCurrentPosition()));return true;
    }
    private OkHttpClient client(String stage,String license,boolean redirects){
        return new OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(25,TimeUnit.SECONDS).followRedirects(redirects).followSslRedirects(false)
            .addInterceptor(chain->chain.proceed(chain.request().newBuilder().tag(RequestTrace.class,new RequestTrace()).build()))
            .addNetworkInterceptor(chain->{
                Request request=chain.request();String address=request.url().toString();String attempt=UUID.randomUUID().toString();long began=SystemClock.elapsedRealtime();
                try{
                    op.check();
                    if(!PlaybackPlan.https(address)||(request.header("Authorization")!=null&&(license==null||!license.equals(address))))throw new IOException("Rejected media destination");
                    Response response=chain.proceed(request);
                    RequestTrace trace=request.tag(RequestTrace.class);
                    JSONObject structure=Diagnostics.obj("attempt_id",attempt,"route",Diagnostics.route(address),"http_status",response.code(),"elapsed_ms",SystemClock.elapsedRealtime()-began,
                        "request_id",trace==null?null:trace.id,"redirect_hop",trace==null?0:trace.hop.getAndIncrement(),"content_length",response.body()==null?0:response.body().contentLength(),
                        "content_type",response.header("Content-Type","").split(";",2)[0],"request_role",request.header("Authorization")!=null?"license":stage.equals("drm")?"provision":"stream","redirect",response.isRedirect(),"location",response.isRedirect()?Diagnostics.route(response.header("Location")):null);
                    if(!response.isSuccessful()&&response.header("Content-Type","").contains("json")){
                        try{JSONObject body=new JSONObject(response.peekBody(8192).string());JSONArray errors=body.optJSONArray("errors");structure.put("server_errors_array",errors!=null);structure.put("server_error_count",errors==null?0:errors.length());structure.put("server_error_field",body.has("error"));JSONArray codes=new JSONArray();if(errors!=null)for(int i=0;i<Math.min(8,errors.length());i++){JSONObject error=errors.optJSONObject(i);if(error!=null){JSONObject extension=error.optJSONObject("extensions");codes.put(DisneyAuth.safeCode(extension==null?error.optString("code"):extension.optString("code")));}}structure.put("server_error_codes",codes);}catch(Exception ignored){structure=Diagnostics.obj("http",structure,"server_error_json_parseable",false);}
                    }
                    log.event("media_http",stage,response.isSuccessful()?"success":response.isRedirect()?"progress":"failure",op,structure);return response;
                }catch(IOException error){log.event("media_http_exception",stage,op.cancelled?"cancel":"failure",op,Diagnostics.obj("attempt_id",attempt,"route",Diagnostics.route(address),"elapsed_ms",SystemClock.elapsedRealtime()-began,"exception",Diagnostics.exception(error)));throw error;}
            }).build();
    }
    void release(String reason){
        if(released)return;sampleProgress(reason,reason.equals("ended"));released=true;if(awake!=null)awake.accept(false);
        if(systemSession!=null){systemSession.setActive(false);systemSession.release();systemSession=null;log.event("player_media_session_released","player_cleanup","success",op,Diagnostics.obj("reason",reason,"active",false));}
        proofTimer.removeCallbacksAndMessages(null);
        op.cancelled=true;video.setPlayer(null);player.release();
        // TLS socket closure may write a close-notify frame. Keep it off Android's UI thread.
        Thread cleanup=new Thread(()->{long began=SystemClock.elapsedRealtime();try{op.cancel();streams.dispatcher().cancelAll();licenses.dispatcher().cancelAll();streams.connectionPool().evictAll();licenses.connectionPool().evictAll();streams.dispatcher().executorService().shutdown();licenses.dispatcher().executorService().shutdown();log.event("player_transport_cleanup","player_cleanup","success",op,Diagnostics.obj("background_thread",true,"elapsed_ms",SystemClock.elapsedRealtime()-began));}catch(Exception error){log.event("player_transport_cleanup","player_cleanup","failure",op,Diagnostics.obj("background_thread",true,"elapsed_ms",SystemClock.elapsedRealtime()-began,"exception",Diagnostics.exception(error)));}},"DisneyMediaCleanup");cleanup.start();
        log.event("player_released","player",rendered?"success":"cancel",op,Diagnostics.obj("reason",reason,"video_frame_rendered",rendered,"transport_cleanup_queued",true));op.finish(log,rendered?"success":"cancel",Diagnostics.obj("reason",reason,"video_frame_rendered",rendered));
    }
}
