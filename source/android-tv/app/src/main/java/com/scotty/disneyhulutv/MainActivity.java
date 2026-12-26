package com.scotty.disneyhulutv;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.ArrayList;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Set;

/** Native TV browsing and playback; the user is designing the final visual UI. */
public final class MainActivity extends Activity {
    private Diagnostics log;
    private SessionStore store;
    private PlaybackProgress progress;
    private PlaybackHistory playbackHistory;
    private DisneyAuth auth;
    // A closing activity must finish rotation before a new one reads the session.
    private static final ExecutorService ACCOUNT_EXECUTOR=Executors.newSingleThreadExecutor();
    private static final ExecutorService CATALOG_EXECUTOR=new java.util.concurrent.ThreadPoolExecutor(5,5,0,java.util.concurrent.TimeUnit.MILLISECONDS,new java.util.concurrent.ArrayBlockingQueue<>(24),r->{Thread t=new Thread(r,"VerifiedCatalogRead");t.setPriority(Thread.NORM_PRIORITY-1);return t;});
    private static final java.util.concurrent.atomic.AtomicInteger CATALOG_ACTIVE=new java.util.concurrent.atomic.AtomicInteger();
    private final java.util.Set<Diagnostics.Operation> catalogWork=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private int warmGeneration=-1;
    private interface CatalogJob<T>{T read(DisneyAuth reader,Diagnostics.Operation op)throws Exception;}
    private final ExecutorService executor=ACCOUNT_EXECUTOR;
    private Diagnostics.Operation active;
    private LinearLayout panel;
    private TextView status;
    private TextView activationCode,activationExpiry,accountHeading;
    private final Handler pairingTimer=new Handler(Looper.getMainLooper());
    private EditText email,code;
    private Button primary,resend,cancel,reports,otherDevice,restoreRetry;
    private boolean codeRequested,busy;
    private volatile boolean destroyed;
    private String pendingEmail;
    private final List<Button> screenButtons=new ArrayList<>();
    private DisneyAuth.Account currentAccount;
    private DisneyAuth.Profiles currentProfiles;
    private boolean postLoginScreen;
    private ScrollView rootScroll;
    private CatalogBrowser.Page browserPage;
    private CatalogBrowser.Page seriesPage;
    private record BrowserPosition(CatalogBrowser.Page page,int focus,int scroll,String seasonId,CatalogBrowser.Page series,String screen,String landingFocus,String query){}
    private record CatalogOpen(CatalogBrowser.Page page,CatalogBrowser.Page series,String seasonId){}
    private String selectedSeasonId;
    private final Deque<BrowserPosition> browserHistory=new ArrayDeque<>();
    private final Map<String,CatalogBrowser.Page> genrePages=new HashMap<>();
    private PlaybackController playbackController;
    private BrowserPosition playbackReturn;
    private PlaybackController backgroundTrailer;
    private TvUi.Stage trailerScene;
    private CatalogBrowser.PlayRef trailerAction;
    private Diagnostics.Operation trailerPreparation;
    private int trailerGeneration;
    private boolean activityStopped=true;
    private boolean changingEpisode;
    private ArtworkLoader artwork;
    private TvUi ui;
    private TvUi.Stage scene;
    private DisneyAuth.Menus menus;
    private MenuCache menuCache;
    private String profileAvatar="",menuAfter;
    private Diagnostics.Operation menuPreparation;
    private boolean startupAvatarReady,startupReported;
    private record ProfileHome(DisneyAuth.Profiles profiles,MenuCache.Snapshot snapshot){}
    private boolean mainVisible,landingVisible,disneyRoot;
    private static final long EXIT_CONFIRM_MS=3000;
    private long exitPromptAt=-1;
    private Toast exitPrompt;
    private String pendingMainSelection;
    private int catalogGeneration;
    private Diagnostics.Operation catalogPrefetch;
    private volatile Diagnostics.Operation progressHydration,warmOperation,searchOperation;
    private long prefetchRetryAt;
    private String searchQuery="";
    private String displayedSearchQuery="",requestedSearchQuery="";
    private int pendingSearchGeneration=-1;
    private volatile int searchGeneration;
    private final Handler searchTimer=new Handler(Looper.getMainLooper());
    private AlertDialog searchDialog;
    private boolean watchlistDirty;
    private CatalogBrowser.Page lastSearchResults;
    private View dialogReturnFocus;
    private View busyReturnFocus;
    private String dialogLandingAnchor="For You";
    private boolean dialogFocusPending;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(android.os.Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::handleBack);
        log=new Diagnostics(this);store=new SessionStore(this);auth=new DisneyAuth(log,store,this);progress=new PlaybackProgress(this,log);playbackHistory=new PlaybackHistory(this,progress,log);
        menuCache=new MenuCache(this,log);artwork=new ArtworkLoader(this,log);ui=new TvUi(this,artwork,log);
        executor.execute(()->PlaybackController.recordEnvironment(log));
        showMainMenu();
        if(store.exists())run("session_restore",op->auth.restore(op),account->{currentAccount=account;run("profiles",op->prepareProfileHome(auth.profiles(op),op),this::showProfileHome);});
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size){TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(TvUi.IVORY);if(size>=21)view.setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.NORMAL));view.setPadding(0,dp(6),0,dp(8));return view;}
    private void root(){
        stopBackgroundTrailer("navigation",true);
        catalogGeneration++;landingVisible=false;mainVisible=false;scene=null;getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        screenButtons.clear();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(TvUi.BLACK);
        LinearLayout outer=new LinearLayout(this);outer.setOrientation(LinearLayout.VERTICAL);outer.setGravity(Gravity.CENTER);
        outer.setPadding(dp(36),dp(24),dp(36),dp(24));
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        outer.addView(panel,new LinearLayout.LayoutParams(Math.min(dp(640),getResources().getDisplayMetrics().widthPixels-dp(72)),LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.addView(outer);setContentView(scroll);rootScroll=scroll;
        panel.addView(ui.wordmark(),new LinearLayout.LayoutParams(dp(310),dp(73)));
    }
    private Button button(String value,Runnable action){Button button=new Button(this);button.setText(value);TvUi.style(button);button.setSaveEnabled(false);button.setMinHeight(dp(46));button.setOnClickListener(v->action.run());screenButtons.add(button);return button;}
    private void displayScene(TvUi.Stage value){clearExitPrompt("screen_changed");abandonPrefetch("screen_changed");prefetchRetryAt=0;stopBackgroundTrailer("navigation",true);catalogGeneration++;landingVisible=false;mainVisible=false;scene=value;rootScroll=null;screenButtons.clear();primary=null;otherDevice=null;resend=null;restoreRetry=null;cancel=null;reports=null;accountHeading=null;status=value.status;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);setContentView(value);}
    private TvUi.Actions sceneActions(){return new TvUi.Actions(){
        public boolean signedIn(){return currentAccount!=null;}
        public void back(){handleBack();}
        public void account(){if(busy)return;if(currentAccount==null){showForm();prepare();}else signOutFromMain();}
        public void report(){showReport();}public void genres(){loadGenres();}public void home(){if(currentProfiles==null){pendingMainSelection="__home";showForm();prepare();}else loadHome(currentProfiles.activeId());}
        public void open(CatalogBrowser.Row row,int index){log.event("catalog_selection","catalog_navigation","started",null,Diagnostics.obj("label",row.label(),"index",index,"target_kind",row.target()==null?null:row.target().kind(),"target_fingerprint",CatalogBrowser.referenceFingerprint(row.target()),"screen",screenKind(),"busy",busy));if(mainVisible){if(currentProfiles==null){pendingMainSelection=row.label();showForm();prepare();}else if(row.target()==null)loadMenus(row.label());else openCatalog(row.target(),index);}else if(row.target()!=null)openCatalog(row.target(),index);else if(row.play()!=null)startPlayback(row.play(),index);else if(currentProfiles==null){pendingMainSelection="__category:"+row.label();showForm();prepare();}}
        public void destination(String label){openDestination(label);}
        public void avatarReady(){startupAvatarReady=true;maybeStartupReady();}
        public void format(CatalogBrowser.Format format){selectFormat(format);}
        public void profiles(){if(busy)return;if(currentAccount==null){showForm();prepare();}else loadProfiles();}
        public void details(CatalogBrowser.Row row,int index){if(busy)return;if(row.target()!=null){openCatalog(row.target(),index);return;}CatalogBrowser.Page scope=browserPage==null?null:browserPage.sections();pushPosition(position(index));showBrowser(new CatalogBrowser.Page(row.label(),row.description(),List.of(),null,"",Diagnostics.obj("details_from_returned_row",true),row.play(),Map.of(),row.info().withKind("movie"),null).withSections(scope),-1,0);}
        public void prefetch(int position){prefetchCatalog(position);}
        public void play(CatalogBrowser.PlayRef action,int index){startPlayback(action,index);}public void next(){if(browserPage!=null&&browserPage.next()!=null)openCatalog(browserPage.next(),browserPage.rows().size());}
        public void restart(CatalogBrowser.PlayRef action,int index){startPlayback(action,index,true);}
        public void save(WatchlistAction action){if(busy||currentProfiles==null)return;String profileId=currentProfiles.activeId();showOptions("Watchlist",new String[]{"Add to Watchlist","Remove from Watchlist"},which->run("watchlist_update",op->{auth.save(profileId,action,which==0,op);return which==0;},added->{watchlistDirty=true;status.setText(added?"Added to Watchlist":"Removed from Watchlist");}));}
    };}
    private void showMainMenu(){
        searchGeneration++;clearBrowser();postLoginScreen=true;DisneyAuth.Profile profile=currentProfiles==null?null:currentProfiles.active();
        displayScene(ui.landing(profile==null?"":profile.name(),profileAvatar,profile!=null,sceneActions()));mainVisible=true;landingVisible=true;disneyRoot=false;
        log.event("main_menu_displayed","ui","success",null,Diagnostics.obj("screen","profile_landing","sign_in_button",currentAccount==null,"sign_out_button",currentAccount!=null,"account_screen",false,"on_screen_back",false,"frames",false,"content_cards",false,"profile_avatar_present",!profileAvatar.isEmpty(),"profile_values_omitted",true));scheduleWarmMenus();
    }
    private void showDisneyMenu(){showDisneyMenu(0);}
    private void showDisneyMenu(int focus){
        browserPage=null;selectedSeasonId=null;postLoginScreen=true;List<CatalogBrowser.Row> rows=menus==null?new ArrayList<>():menus.brands().rows();
        if(menus==null)for(String name:List.of("Disney","Pixar","Marvel","Star Wars","National Geographic","The Simpsons"))rows.add(new CatalogBrowser.Row(name,"",null));
        displayScene(ui.arc("Disney+",rows,Math.max(0,focus),true,sceneActions()));mainVisible=true;landingVisible=false;disneyRoot=true;
        log.event("disney_menu_displayed","ui","success",null,Diagnostics.obj("on_screen_back",false,"frames",false,"provider_menu_loaded",menus!=null));
    }
    private void openDestination(String label){
        if(landingVisible)dialogLandingAnchor=label;
        if(label.equals("Settings")){if(!busy)showSettings();return;}
        if(busy)return;if(currentProfiles==null){pendingMainSelection="__landing:"+label;showForm();prepare();return;}
        if(label.equals("Search")){showSearch();return;}
        if(menus==null){loadMenus("__landing:"+label);return;}
        BrowserPosition origin=position(-1,label);
        if(label.equals("Disney+")){pushPosition(origin);showDisneyMenu();return;}
        if(label.equals("Continue Watching")){run("catalog_continue_watching",op->{try{return auth.continueWatching(currentProfiles.activeId(),op);}catch(IOException error){if(error instanceof DisneyAuth.Failure)throw error;op.check();log.event("continue_watching_provider_unavailable","catalog_navigation","failure",op,Diagnostics.obj("local_history_available",true,"exception",Diagnostics.exception(error)));return new CatalogBrowser.Page("Continue watching","",List.of(),null,"",Diagnostics.obj("offline_history",true),null,Map.of(),UiData.Info.EMPTY.withKind("continue_watching"),null);}},page->{pushPosition(origin);selectedSeasonId=null;showBrowser(page,-1,0);if(page.structure().optBoolean("offline_history"))status.setText("Connection unavailable. Showing saved positions on this TV.");});return;}
        CatalogBrowser.Row row=menus.destinations().get(label);if(row==null||row.target()==null){status.setText(label+" is not available for this profile.");log.event("landing_destination_unavailable","catalog_navigation","failure",null,Diagnostics.obj("destination",label,"provider_action_present",false));return;}
        log.event("landing_destination_selected","catalog_navigation","started",null,Diagnostics.obj("destination",label,"provider_action_present",true));
        if(label.equals("Hulu")){run("catalog_hulu_studios",op->auth.huluStudios(currentProfiles.activeId(),row.target(),op),page->{pushPosition(origin);selectedSeasonId=null;showBrowser(page,0,0);});return;}
        run(label.equals("Watchlist")?"catalog_watchlist":"catalog_browse",op->{CatalogBrowser.Page page=auth.catalog(currentProfiles.activeId(),row.target(),op);if(label.equals("Watchlist")&&page.rows().size()==1&&page.rows().get(0).target()!=null&&page.rows().get(0).target().kind().equals("set"))return auth.catalog(currentProfiles.activeId(),page.rows().get(0).target(),op);return page;},page->{pushPosition(origin);selectedSeasonId=null;CatalogBrowser.Page result=label.equals("Watchlist")?page.withKind("watchlist"):page;if(label.equals("Watchlist"))watchlistDirty=false;showBrowser(result,-1,0);
        });
    }
    private void returnMain(){
        if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("user_requested",true));active=null;}busy=false;clearActivationDisplay();if(currentAccount==null)auth.invalidate();clearForms();showMainMenu();
    }
    private void clearForms(){if(email!=null)email.setText("");if(code!=null)code.setText("");pendingEmail=null;codeRequested=false;}
    private void startupMark(String milestone){log.event("startup_milestone","startup","success",null,Diagnostics.obj("milestone",milestone,"menus_ready",menus!=null,"profile_verified",currentProfiles!=null&&currentProfiles.active()!=null,"avatar_ready",startupAvatarReady,"controls_enabled",!busy,"private_values_omitted",true));}
    private void maybeStartupReady(){
        if(startupReported||destroyed||busy||menus==null||currentProfiles==null||currentProfiles.active()==null||!startupAvatarReady)return;
        startupReported=true;getWindow().getDecorView().postOnAnimation(()->{if(!destroyed){startupMark("interactive_with_avatar_and_menus");reportFullyDrawn();}});
    }
    private ProfileHome prepareProfileHome(DisneyAuth.Profiles profiles,Diagnostics.Operation op){
        MenuCache.Snapshot snapshot=menuCache.read(profiles.active(),auth.menuContext(),op);String avatar=snapshot.avatar();
        if(profiles.active()!=null&&avatar.isEmpty())try{avatar=auth.profileAvatar(profiles.active(),op);menuCache.write(profiles.active(),auth.menuContext(),snapshot.menus(),avatar,op);}catch(Exception error){log.event("optional_profile_avatar_unavailable","profile_avatar","failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"menus_not_blocked",true));}
        return new ProfileHome(profiles,new MenuCache.Snapshot(snapshot.menus(),avatar));
    }
    private void applyMenuAction(String after){
        if(after==null)return;
        if("__genres".equals(after)){pushPosition(position(-1));showBrowser(menus.categories(),0,0);return;}
        if(after.startsWith("__landing:")){openDestination(after.substring(10));return;}
        if(after.equals("__home")){loadHome(currentProfiles.activeId());return;}
        String name=after.startsWith("__category:")?after.substring(11):after;List<CatalogBrowser.Row> choices=after.startsWith("__category:")?menus.categories().rows():menus.brands().rows();
        for(CatalogBrowser.Row row:choices)if(row.label().equalsIgnoreCase(name)){openCatalog(row.target(),0);return;}
        status.setText("This collection is not available for the current profile.");
    }
    private void loadMenus(String after){
        if(after!=null)abandonPrefetch("menu_request");
        if(busy)return;if(currentProfiles==null){pendingMainSelection=after;showForm();prepare();return;}
        boolean fullGenres="__genres".equals(after)||after!=null&&after.startsWith("__category:");
        if(menus!=null&&(!fullGenres||!menus.categories().rows().isEmpty())){applyMenuAction(after);maybeStartupReady();return;}
        if(menuPreparation!=null&&menuPreparation.navigationAbandoned){log.event("menu_request_replaced","startup_menus","cancel",menuPreparation,Diagnostics.obj("abandoned_request_not_reused",true,"inflight_rotation_allowed_to_finish",true));menuPreparation=null;menuAfter=null;}
        if(menuPreparation!=null){if(after!=null){menuAfter=after;active=menuPreparation;setBusy(true);}return;}
        DisneyAuth.Profile profile=currentProfiles.active();String profileId=currentProfiles.activeId(),context=auth.menuContext(),avatar=profileAvatar;
        Diagnostics.Operation op=new Diagnostics.Operation("catalog_menus");menuPreparation=op;menuAfter=after;
        if(after!=null){active=op;setBusy(true);}
        log.event("operation_started","catalog_menus","started",op,Diagnostics.obj("background_setup",after==null,"controls_disabled",busy,"loading_text_visible",false));
        executor.execute(()->{
            try{DisneyAuth.Menus loaded=fullGenres?auth.menus(profileId,avatar,op):auth.navigationMenus(profileId,avatar,op);op.check();menuCache.write(profile,context,loaded,avatar,op);op.finish(log,"success",Diagnostics.obj("account_verified",auth.verified(),"background_setup",true));
                runOnUiThread(()->{if(destroyed||menuPreparation!=op)return;menuPreparation=null;
                    if(currentProfiles==null||!profileId.equals(currentProfiles.activeId())){log.event("menu_result_discarded","startup_menus","cancel",op,Diagnostics.obj("profile_changed",true));return;}
                    menus=loaded;boolean waiting=active==op;String action=menuAfter;menuAfter=null;
                    if(waiting){active=null;setBusy(false);status.setText("");}startupMark("menus_ready");maybeStartupReady();
                    if(waiting&&action!=null)try{applyMenuAction(action);}catch(Exception error){log.event("ui_transition_failure","catalog_menus","failure",op,Diagnostics.exception(error));showRecovery("catalog_menus",()->loadMenus(action));}scheduleWarmMenus();
                });
            }catch(Exception error){op.finish(log,op.cancelled||op.navigationAbandoned?"cancel":"failure",Diagnostics.obj("navigation_abandoned",op.navigationAbandoned,"exception",Diagnostics.exception(error)));
                runOnUiThread(()->{if(destroyed||menuPreparation!=op)return;menuPreparation=null;boolean waiting=active==op;String action=menuAfter;menuAfter=null;
                    if(waiting){active=null;setBusy(false);status.setText(errorMessage(error,op));showRecovery("catalog_menus",()->loadMenus(action));}
                    else log.event("background_menu_setup_unavailable","startup_menus","failure",op,Diagnostics.obj("retry_on_section_selection",true,"profile_screen_retained",true,"exception",Diagnostics.exception(error)));
                });
            }
        });
    }
    private int scrollValue(){return rootScroll!=null?rootScroll.getScrollY():scene!=null?scene.scrollValue():0;}
    private EditText field(String hint,int type){
        EditText view=new EditText(this);view.setHint(hint);view.setTextColor(Color.WHITE);view.setHintTextColor(Color.LTGRAY);view.setSingleLine(true);
        view.setInputType(type);view.setSaveEnabled(false);view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        view.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);view.setMinHeight(dp(48));return view;
    }
    private void showForm(){
        searchQuery="";lastSearchResults=null;searchGeneration++;
        clearBrowser();
        postLoginScreen=false;currentAccount=null;currentProfiles=null;
        menus=null;
        accountHeading=null;restoreRetry=null;clearActivationDisplay();
        root();panel.addView(text("Sign in with MyDisney",21));
        panel.addView(text("Use the email associated with your Disney+ and Hulu subscriptions. Disney will send your sign-in code by email.",16));
        email=field("MyDisney email",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        code=field("Email verification code",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);code.setVisibility(View.GONE);
        panel.addView(email);panel.addView(code);status=text("",15);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);panel.addView(status);
        primary=button("Send sign-in code",this::submit);panel.addView(primary);
        resend=button("Send another code",this::send);resend.setVisibility(View.GONE);panel.addView(resend);
        otherDevice=button("Sign in using another device",this::pair);panel.addView(otherDevice);
        if(store.exists()){restoreRetry=button("Retry saved sign-in",()->run("session_restore",op->auth.restore(op),this::enterAccount));panel.addView(restoreRetry);}
        cancel=button("Cancel",this::cancelAttempt);panel.addView(cancel);
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);
        email.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE){submit();return true;}return false;});
        code.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE){submit();return true;}return false;});
        primary.requestFocus();
    }
    private void prepare(){run("login_prepare",op->{auth.prepare(op);return null;},ignored->{
        status.setText("Enter your MyDisney email.");boolean requested=primary.requestFocus();
        log.event("login_ready_focus","login_prepare","success",null,Diagnostics.obj("control","send_code","request_granted",requested,"has_focus",primary.hasFocus()));
    });}
    private void submit(){if(busy)return;if(codeRequested)confirm();else send();}
    private void send(){
        if(busy)return;String address=codeRequested?pendingEmail:email.getText().toString().trim();
        if(address==null||address.length()>254||!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()){status.setText("Enter a valid email address.");email.requestFocus();return;}
        hideKeyboard();pendingEmail=address;
        run("request_code",op->{auth.sendCode(address,op);return null;},ignored->{
            codeRequested=true;email.setEnabled(false);code.setText("");code.setVisibility(View.VISIBLE);resend.setVisibility(View.VISIBLE);
            primary.setText("Verify sign-in code");status.setText("Code requested. Check your email and enter the code here.");code.requestFocus();
        });
    }
    private void confirm(){
        if(busy)return;String passcode=code.getText().toString().trim();
        if(!passcode.matches("[0-9]{4,12}")){status.setText("Enter the verification code from Disney's email.");code.requestFocus();return;}
        code.setText("");hideKeyboard();run("verify_login",op->auth.confirmCode(passcode,op),account->{pendingEmail=null;enterAccount(account);});
    }
    private void pair(){
        if(busy)return;hideKeyboard();auth.invalidate();pendingEmail=null;codeRequested=false;email.setText("");code.setText("");
        run("device_pairing",op->auth.pairDevice(op,(value,expires)->runOnUiThread(()->{
            if(!destroyed&&active==op&&!op.cancelled)showActivation(value,expires,op);
        })),this::enterAccount);
    }
    private void showActivation(String value,long expires,Diagnostics.Operation op){
        root();accountHeading=null;restoreRetry=null;otherDevice=null;resend=null;
        panel.addView(text("Sign in on your phone or computer",22));
        panel.addView(text("Open disneyplus.com/begin and enter the TV code below. Use the MyDisney account for your subscriptions.",16));
        activationCode=text(value,40);activationCode.setSaveEnabled(false);panel.addView(activationCode);
        activationExpiry=text("",15);panel.addView(activationExpiry);
        status=text("",16);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);panel.addView(status);
        primary=button("Get a new TV code",this::pair);primary.setEnabled(false);panel.addView(primary);
        cancel=button("Cancel / use email instead",this::cancelAttempt);panel.addView(cancel);
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);cancel.requestFocus();
        pairingTimer.post(new Runnable(){@Override public void run(){
            if(destroyed||active!=op||op.cancelled||activationExpiry==null)return;
            long seconds=Math.max(0,(expires-SystemClock.elapsedRealtime()+999)/1000);
            activationExpiry.setText("Code expires in "+seconds/60+":"+String.format(java.util.Locale.ROOT,"%02d",seconds%60));
            if(seconds>0)pairingTimer.postDelayed(this,1000);
        }});
    }
    private void clearActivationDisplay(){pairingTimer.removeCallbacksAndMessages(null);if(activationCode!=null)activationCode.setText("Code no longer active");activationCode=null;activationExpiry=null;}
    private void hideKeyboard(){InputMethodManager manager=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(manager!=null)manager.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(),0);}
    private void setBusy(boolean value){
        if(value&&!busy)busyReturnFocus=getWindow().getDecorView().findFocus();busy=value;if(scene!=null)scene.busy(value);for(Button button:screenButtons)if(button!=cancel&&button!=reports)button.setEnabled(!value);if(email!=null)email.setEnabled(!value&&!codeRequested);if(code!=null)code.setEnabled(!value);
        if(!value){if(!dialogFocusPending&&(busyReturnFocus!=null||scene!=null&&!scene.hasFocus())){dialogReturnFocus=busyReturnFocus;dialogFocusPending=true;}busyReturnFocus=null;restoreDialogFocus();maybeStartupReady();}
    }
    private interface Job<T>{T call(Diagnostics.Operation operation)throws Exception;}
    private interface Done<T>{void accept(T value);}
    private <T> void run(String kind,Job<T> task,Done<T> done){
        if(busy)return;abandonPrefetch("foreground_request");catalogGeneration++;Diagnostics.Operation op=new Diagnostics.Operation(kind);active=op;setBusy(true);
        status.setText("");
        log.event("operation_started",kind,"started",op,Diagnostics.obj("loading_text_visible",status.length()>0,"controls_disabled",busy));
        executor.execute(()->{
            try{T value=task.call(op);CatalogBrowser.Page loaded=value instanceof CatalogBrowser.Page page?page:value instanceof CatalogOpen opened?opened.page():null;if(loaded!=null&&railPage(loaded)){
                    long artStarted=android.os.SystemClock.elapsedRealtime();boolean completed=true;
                    java.util.concurrent.CompletableFuture<Void> first=artwork.prepare(loaded.rows(),0,Math.min(3,loaded.rows().size()),false);artwork.prepare(loaded.rows(),0,Math.min(1,loaded.rows().size()),true);
                    try{first.get(200,TimeUnit.MILLISECONDS);}catch(java.util.concurrent.TimeoutException slowArtwork){completed=false;}
                    artwork.prepare(loaded.rows(),3,Math.min(8,loaded.rows().size()),false);artwork.prepare(loaded.rows(),1,Math.min(3,loaded.rows().size()),true);
                    log.event("initial_artwork_budget","catalog_ui","success",op,Diagnostics.obj("budget_ms",200,"elapsed_ms",android.os.SystemClock.elapsedRealtime()-artStarted,"initial_posters_ready",completed,"remaining_artwork_async",true,"catalog_actions_not_blocked_by_artwork",true));
                }op.check();op.finish(log,"success",Diagnostics.obj("account_verified",auth.verified()));
                runOnUiThread(()->{if(destroyed||active!=op){log.event("navigation_result_discarded",kind,"cancel",op,Diagnostics.obj("navigation_changed",true,"account_refresh_completed",true));return;}active=null;clearActivationDisplay();setBusy(false);status.setText("");try{done.accept(value);markScreenReady(op);}catch(Exception error){log.event("ui_transition_failure",kind,"failure",op,Diagnostics.exception(error));status.setText("This screen could not open. Try again or open Diagnostic report.");if(retryable(kind))showRecovery(kind,()->run(kind,task,done));}});
            }catch(Exception error){op.finish(log,op.cancelled||op.navigationAbandoned?"cancel":"failure",Diagnostics.obj("navigation_abandoned",op.navigationAbandoned,"exception",Diagnostics.exception(error)));
                runOnUiThread(()->{if(destroyed||active!=op)return;active=null;clearActivationDisplay();setBusy(false);if(accountHeading!=null&&!auth.verified())accountHeading.setText("Sign-in needs verification");status.setText(errorMessage(error,op));if(codeRequested&&code!=null)code.requestFocus();else if(primary!=null)primary.requestFocus();if(retryable(kind))showRecovery(kind,()->run(kind,task,done));});}
        });
    }
    private boolean retryable(String kind){return kind.startsWith("catalog_")||kind.equals("profiles")||kind.equals("session_restore")||kind.equals("watchlist_update")||kind.equals("playback_prepare");}
    private void showRecovery(String kind,Runnable retry){log.event("recovery_presented","recovery","success",null,Diagnostics.obj("operation_kind",kind,"previous_content_retained",true,"retry_available",true));showOptions("Couldn't finish this request",new String[]{"Retry","Cancel","Diagnostic report"},choice->{log.event("recovery_selection","recovery",choice==1?"cancel":"success",null,Diagnostics.obj("operation_kind",kind,"action",choice==0?"retry":choice==1?"cancel":"report"));if(choice==0)retry.run();else if(choice==2)showReport();});}
    private String errorMessage(Exception error,Diagnostics.Operation op){
        if(op.cancelled)return "Operation canceled.";
        if(op.kind.equals("sign_out"))return "Saved sign-in could not be removed from this TV. Save the diagnostic report before retrying.";
        if(error instanceof DisneyAuth.Failure f){
            log.event("login_failure",f.stage,"failure",op,Diagnostics.obj("reason",f.reason,"http_status",f.status));
            if(f.status==429)return "Disney is limiting requests. Wait before trying again. The diagnostic report has the details.";
            if(f.reason.equals("resend_cooldown"))return "Please wait one minute before requesting another code.";
            if(f.reason.equals("additional_security_action"))return "Disney requires another account security step. Complete it on Disney+ before retrying.";
            if(f.reason.equals("activation_code_expired"))return "This TV code expired. Select Get a new TV code and try again.";
            if(f.reason.equals("account.profile.pin.invalid"))return "Disney could not verify that profile PIN. Select the profile to try again.";
            if(f.reason.equals("profile_pin_required"))return "Enter this profile's four-digit PIN on the TV.";
            if(f.reason.equals("junior_exit_required"))return "This Junior Mode profile requires Disney's exit challenge. Switching away is not available in this build.";
            if(f.reason.equals("profile_changed_choose_again"))return "The active profile changed. Choose a profile again before loading titles.";
            if(f.reason.equals("widevine_not_supported"))return "This device does not provide Widevine playback support.";
            if(f.stage.startsWith("playback"))return "Playback could not start at "+f.stage.replace('_',' ')+" (HTTP "+f.status+"). Save the diagnostic report for details.";
            if(f.stage.equals("watchlist_update"))return "Disney did not confirm the Watchlist update. Save the diagnostic report before retrying.";
            if(f.stage.startsWith("profile")||f.stage.startsWith("catalog"))return "Disney could not complete "+f.stage.replace('_',' ')+". Retry or save the diagnostic report.";
            if(f.stage.equals("verify_code"))return "Disney could not verify that code. Try again or request another code. The diagnostic report has the details.";
            if(f.stage.equals("session_refresh")||f.stage.equals("session_verify"))return "Saved sign-in could not be verified. Retry, or cancel to sign in again. The diagnostic report has the details.";
            return "Disney sign-in stopped at "+f.stage.replace('_',' ')+" (HTTP "+f.status+"). Retry or save the diagnostic report.";
        }
        return op.kind.startsWith("catalog")?"Titles could not load. Retry or save the diagnostic report.":op.kind.equals("watchlist_update")?"The Watchlist update could not complete. Save the diagnostic report before retrying.":"Sign-in could not complete. Check your connection and retry. The diagnostic report has the failure details.";
    }
    private void cancelAttempt(){
        if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("user_requested",true));active=null;}
        auth.invalidate();pendingEmail=null;codeRequested=false;busy=false;
        clearActivationDisplay();
        log.event("login_cancelled","login","cancel",null,Diagnostics.obj("user_requested",true));
        email.setText("");code.setText("");showForm();status.setText("Sign-in canceled. Enter your email to start again.");setBusy(false);
    }
    private void signOutFromMain(){
        if(busy)return;run("sign_out",op->{menuCache.clear(op);auth.signOut(op);return null;},ignored->{currentAccount=null;currentProfiles=null;menus=null;profileAvatar="";searchQuery="";lastSearchResults=null;searchGeneration++;watchlistDirty=false;clearForms();showMainMenu();});
    }
    private void enterAccount(DisneyAuth.Account account){
        currentAccount=account;clearForms();showMainMenu();run("profiles",op->prepareProfileHome(auth.profiles(op),op),this::showProfileHome);
    }
    private void loadProfiles(){if(!busy){View origin=getWindow().getDecorView().findFocus();run("profiles",op->auth.profiles(op),profiles->showProfiles(profiles,origin));}}
    private void showProfiles(DisneyAuth.Profiles profiles){
        showProfiles(profiles,getWindow().getDecorView().findFocus());
    }
    private void showProfiles(DisneyAuth.Profiles profiles,View previous){
        currentProfiles=profiles;if(!landingVisible)showMainMenu();
        LinearLayout choices=new LinearLayout(this);choices.setOrientation(LinearLayout.VERTICAL);choices.setPadding(dp(24),dp(8),dp(24),dp(14));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Choose a profile").setView(choices).create();
        int others=0;Button first=null;for(DisneyAuth.Profile profile:profiles.items()){
            if(profile.id().equals(profiles.activeId()))continue;others++;
            String label=profile.name()+(profile.kidsMode()?" · Junior Mode":"")+(profile.pinProtected()?" · PIN required":"");
            Button choice=button(label,()->{dialog.dismiss();chooseProfile(profile);});choices.addView(choice);if(first==null)first=choice;
        }
        if(others==0)choices.addView(text(profiles.active()!=null?"There are no other profiles on this account.":"Disney returned no profiles. Manage profiles in Disney+ and retry.",17));
        dialog.setOnCancelListener(d->log.event("profile_chooser_closed","profile_ui","cancel",null,Diagnostics.obj("profile_change_requested",false)));
        dialog.setOnDismissListener(d->returnDialogFocus(previous));
        dialog.show();frameless(dialog);if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);if(first!=null)first.requestFocus();
        log.event("profile_popup_displayed","profile_ui","success",null,Diagnostics.obj("other_profile_count",others,"main_screen_retained",landingVisible,"account_screen",false,"private_profile_values_omitted",true));
    }
    private void frameless(AlertDialog dialog){if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(TvUi.BLACK));TvUi.borderless(dialog.getWindow().getDecorView());}for(int which:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}){Button button=dialog.getButton(which);if(button!=null)TvUi.style(button);}}
    private PlaybackPreferences preferences(){return new PlaybackPreferences(this,currentProfiles==null?null:currentProfiles.activeId(),log);}
    private void returnDialogFocus(View previous){dialogReturnFocus=previous;dialogFocusPending=true;getWindow().getDecorView().post(this::restoreDialogFocus);}
    private void restoreDialogFocus(){
        if(!dialogFocusPending||destroyed||!getWindow().getDecorView().hasWindowFocus()||busy)return;dialogFocusPending=false;
        boolean restored=dialogReturnFocus!=null&&dialogReturnFocus.isAttachedToWindow()&&dialogReturnFocus.isShown()&&dialogReturnFocus.isEnabled()&&dialogReturnFocus.requestFocusFromTouch();
        if(!restored&&playbackController!=null)playbackController.focusControls();
        else if(!restored&&scene!=null){
            if(landingVisible||browserPage!=null&&browserPage.rows().isEmpty()){
                String wanted=landingVisible?dialogLandingAnchor:browserPage.info().kind().equals("search")?"Search":browserPage.sections()==null?"Genres":"Collections";
                for(View view:scene.controls)if(wanted.contentEquals(view.getContentDescription()==null?"":view.getContentDescription())||view instanceof TextView text&&wanted.contentEquals(text.getText())){restored=view.requestFocusFromTouch();break;}
                if(!restored)for(View view:scene.controls)if(view.isShown()&&view.isEnabled()&&view.isFocusable()&&view.requestFocusFromTouch()){restored=true;break;}
            }else scene.restorePosition(Math.max(0,scene.selected),scene.scrollValue());
        }
        dialogReturnFocus=null;TvUi.Stage expectedScene=scene;
        getWindow().getDecorView().postDelayed(()->{boolean replaced=destroyed||scene!=expectedScene||busy||!getWindow().getDecorView().hasWindowFocus();log.event("dialog_focus_restored","navigation",replaced?"cancel":getWindow().getDecorView().hasFocus()?"success":"failure",null,Diagnostics.obj("native_focus_present",getWindow().getDecorView().hasFocus(),"window_focus_present",getWindow().getDecorView().hasWindowFocus(),"scene_replaced_or_suspended",replaced,"settled_check_ms",250,"private_control_values_omitted",true));},250);
    }
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)restoreDialogFocus();else clearExitPrompt("window_focus_lost");}
    private void showOptions(String title,String[] labels,java.util.function.IntConsumer action){
        View previous=getWindow().getDecorView().findFocus();LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);rows.setPadding(dp(20),dp(8),dp(20),dp(14));AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(rows).create();Button first=null;
        for(int index=0;index<labels.length;index++){final int choice=index;Button option=new Button(this);option.setText(labels[index]);TvUi.style(option);option.setOnClickListener(v->{dialog.dismiss();action.accept(choice);});rows.addView(option);if(first==null)first=option;}
        dialog.setOnDismissListener(d->returnDialogFocus(previous));dialog.show();frameless(dialog);if(first!=null)first.requestFocus();
    }
    private void showSettings(){
        PlaybackPreferences prefs=preferences();String quality=prefs.height()==0?"Automatic":prefs.height()+"p maximum";
        showOptions("Settings",new String[]{"Background trailers: "+(prefs.previews()?"On":"Off"),"Remember audio and subtitles: "+(prefs.remember()?"On":"Off"),"Video quality: "+quality,"Clear playback positions on this TV","Diagnostic report","About"},which->{
            try{if(which==0){prefs.set("previews",!prefs.previews());showSettings();}else if(which==1){prefs.set("remember",!prefs.remember());showSettings();}else if(which==2)showOptions("Video quality",new String[]{"Automatic","720p maximum","480p maximum"},choice->{try{prefs.height(choice==0?0:choice==1?720:480);showSettings();}catch(Exception error){settingsError(error);}});else if(which==3){if(currentProfiles==null){status.setText("Sign in to manage playback positions.");return;}showOptions("Clear this profile's positions on this TV?",new String[]{"Cancel","Clear positions"},choice->{if(choice==1)try{playbackHistory.clear(currentProfiles.activeId());progress.clear(currentProfiles.activeId());status.setText("Playback positions cleared on this TV.");}catch(Exception error){settingsError(error);}});}else if(which==4)showReport();else showOptions("Smooth Disney+ · "+BuildConfig.VERSION_NAME,new String[]{"Diagnostic report","Close"},choice->{if(choice==0)showReport();});}
            catch(Exception error){settingsError(error);}
        });log.event("settings_opened","settings","success",null,Diagnostics.obj("profile_scoped",currentProfiles!=null,"previews",prefs.previews(),"remember_tracks",prefs.remember(),"maximum_height",prefs.height()));
    }
    private void settingsError(Exception error){log.event("settings_failure","settings","failure",null,Diagnostics.exception(error));status.setText("The setting could not be saved. Open Diagnostic report for details.");}
    private CatalogBrowser.Page emptySearch(){return new CatalogBrowser.Page("Search","Enter a movie, show or actor.",List.of(),null,"",Diagnostics.obj("empty_search",true),null,Map.of(),UiData.Info.EMPTY.withKind("search"),null);}
    private void showSearch(){
        if(browserPage==null||!browserPage.info().kind().equals("search")){pushPosition(position(-1,"Search"));showBrowser(lastSearchResults==null?emptySearch():lastSearchResults,0,0);}
        if(searchDialog!=null&&searchDialog.isShowing())return;View previous=getWindow().getDecorView().findFocus();EditText input=field("Movie, show or actor",InputType.TYPE_CLASS_TEXT);input.setId(R.id.search_query);input.setBackgroundColor(Color.TRANSPARENT);input.setText(searchQuery);input.setSelection(input.length());
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Search Disney+ and Hulu").setView(input).setPositiveButton("Show results",null).setNegativeButton("Close",null).create();searchDialog=dialog;
        input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){searchQuery=s.toString();scheduleSearch();}public void afterTextChanged(android.text.Editable value){}});
        dialog.setOnDismissListener(d->{searchDialog=null;hideKeyboard();returnDialogFocus(previous);});dialog.show();frameless(dialog);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{dialog.dismiss();scheduleSearch();});input.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);input.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_SEARCH){dialog.dismiss();scheduleSearch();return true;}return false;});input.requestFocus();if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        if(!searchQuery.isBlank()&&lastSearchResults==null)scheduleSearch();
    }
    private void scheduleSearch(){
        String query=searchQuery.trim();if(pendingSearchGeneration==searchGeneration&&requestedSearchQuery.equals(query))return;
        int generation=++searchGeneration;searchTimer.removeCallbacksAndMessages(null);if(searchOperation!=null)searchOperation.abandonNavigation();
        if(query.isEmpty()){lastSearchResults=null;if(browserPage!=null&&browserPage.info().kind().equals("search"))showBrowser(emptySearch(),0,0);return;}if(query.length()>200){status.setText("Use a shorter search.");return;}
        if(lastSearchResults!=null&&query.equals(displayedSearchQuery)){if(browserPage!=null&&browserPage.info().kind().equals("search"))showBrowser(lastSearchResults,scene==null?0:Math.max(0,scene.selected),scrollValue());log.event("search_results_reused","catalog_search","success",null,Diagnostics.obj("same_profile_query",true,"query_length",query.length()));return;}
        searchTimer.postDelayed(()->{if(destroyed||currentProfiles==null||browserPage==null||!browserPage.info().kind().equals("search"))return;String profile=currentProfiles.activeId();Diagnostics.Operation op=new Diagnostics.Operation("catalog_search");log.event("operation_started","catalog_search","started",op,Diagnostics.obj("query_length",query.length(),"query_fingerprint",PlaybackProgress.hash(query),"loading_text_visible",false));
            pendingSearchGeneration=generation;requestedSearchQuery=query;searchOperation=op;
            executor.execute(()->{try{if(destroyed||generation!=searchGeneration){op.finish(log,"cancel",Diagnostics.obj("superseded_before_request",true));return;}CatalogBrowser.Page page=auth.search(profile,query,op);if(destroyed||generation!=searchGeneration){op.finish(log,"cancel",Diagnostics.obj("superseded_after_provider_response",true));return;}artwork.prepare(page.rows(),0,Math.min(3,page.rows().size()),false);op.finish(log,"success",Diagnostics.obj("returned_rows",page.rows().size()));runOnUiThread(()->{if(destroyed||generation!=searchGeneration||busy||currentProfiles==null||!profile.equals(currentProfiles.activeId())||browserPage==null||!browserPage.info().kind().equals("search")){log.event("search_result_discarded","catalog_search","cancel",op,Diagnostics.obj("stale_result",true));return;}pendingSearchGeneration=-1;displayedSearchQuery=query;lastSearchResults=page;showBrowser(page,0,0);markScreenReady(op);status.setText(page.rows().isEmpty()?"No matching titles.":"Results for "+query);});}catch(Exception error){op.finish(log,op.navigationAbandoned||op.cancelled?"cancel":"failure",Diagnostics.exception(error));runOnUiThread(()->{if(!destroyed&&generation==searchGeneration&&browserPage!=null&&browserPage.info().kind().equals("search")){pendingSearchGeneration=-1;status.setText("Search could not finish. Try again.");showOptions("Search could not finish",new String[]{"Retry","Cancel","Diagnostic report"},choice->{if(choice==0)scheduleSearch();else if(choice==2)showReport();});}});}});
        },450);
    }
    private CatalogBrowser.Page withProgress(CatalogBrowser.Page page){
        if(currentProfiles!=null&&page.info().kind().equals("continue_watching"))page=playbackHistory.merge(currentProfiles.activeId(),page);
        if(currentProfiles==null)return page;String profile=currentProfiles.activeId();List<CatalogBrowser.Row> rows=new ArrayList<>();for(CatalogBrowser.Row row:page.rows()){if(CatalogBrowser.hidden(row))continue;PlaybackProgress.State saved=progress.readForTitle(profile,row);if(saved!=null&&saved.completed()&&page.info().kind().equals("continue_watching"))continue;rows.add(saved==null?row:new CatalogBrowser.Row(row.label(),row.description(),row.target(),row.play(),row.info().withPlayback(saved)));}PlaybackProgress.State saved=progress.read(profile,page.play());UiData.Info info=saved==null?page.info():page.info().withPlayback(saved);return new CatalogBrowser.Page(page.title(),page.description(),List.copyOf(rows),page.next(),page.pagination(),page.structure(),page.play(),page.genres(),info,page.trailer(),page.save(),page.sections(),page.selection());
    }
    private void chooseProfile(DisneyAuth.Profile profile){
        if(busy)return;
        DisneyAuth.Profile activeProfile=currentProfiles==null?null:currentProfiles.active();
        if(activeProfile!=null&&activeProfile.kidsMode()&&activeProfile.exitProtected()&&!activeProfile.id().equals(profile.id())){
            status.setText("This Junior Mode profile requires Disney's exit challenge. Switching away is not available in this build.");
            log.event("profile_exit_required","profile_select","failure",null,Diagnostics.obj("exit_challenge_implemented",false));return;
        }
        if(!profile.pinProtected()){selectProfile(profile,null);return;}
        EditText pin=field("Profile PIN",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Enter profile PIN").setView(pin)
            .setPositiveButton("Continue",null).setNegativeButton("Cancel",(d,w)->{pin.setText("");log.event("profile_pin_cancelled","profile_select","cancel",null,Diagnostics.obj());}).create();
        dialog.setOnCancelListener(d->{pin.setText("");log.event("profile_pin_cancelled","profile_select","cancel",null,Diagnostics.obj());});
        View previous=getWindow().getDecorView().findFocus();dialog.setOnDismissListener(d->{pin.setText("");returnDialogFocus(previous);});dialog.show();frameless(dialog);
        if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=pin.getText().toString();if(!value.matches("[0-9]{4}")){pin.setError("Enter four digits");return;}
            pin.setText("");dialog.dismiss();hideKeyboard();selectProfile(profile,value);
        });pin.requestFocus();
    }
    private void selectProfile(DisneyAuth.Profile profile,String pin){
        run("profile_select",op->prepareProfileHome(auth.selectProfile(profile.id(),pin,op),op),this::showProfileHome);
    }
    private void showProfileHome(ProfileHome ready){
        DisneyAuth.Profiles profiles=ready.profiles();currentProfiles=profiles;menus=ready.snapshot().menus();profileAvatar=ready.snapshot().avatar();startupAvatarReady=profileAvatar.isEmpty();
        searchQuery="";lastSearchResults=null;searchGeneration++;watchlistDirty=false;String pending=pendingMainSelection;pendingMainSelection=null;showMainMenu();startupMark("profile_home_displayed");
        if(profiles.active()!=null)loadMenus(pending);else showProfiles(profiles);
    }
    private void loadHome(String profileId){
        BrowserPosition origin=position(-1);run("catalog_home",op->auth.catalog(profileId,menus!=null&&menus.destinations().containsKey("For You")?menus.destinations().get("For You").target():new CatalogBrowser.Ref("deeplink","home",0),op),page->{pushPosition(origin);selectedSeasonId=null;showBrowser(page,-1,0);});
    }
    private String screenKind(){return landingVisible?"landing":mainVisible?"disney_studios":browserPage==null?"account":browserPage.info().kind();}
    private BrowserPosition position(int focus){View focused=scene==null?null:scene.findFocus();String label=focused==null||focused.getContentDescription()==null?"":focused.getContentDescription().toString();return position(focus,label);}
    private BrowserPosition position(int focus,String landingFocus){return new BrowserPosition(browserPage,focus>=0?focus:scene==null?-1:scene.selected,scrollValue(),selectedSeasonId,seriesPage,landingVisible?"landing":mainVisible?"disney_studios":"browse",landingFocus,searchQuery);}
    private void pushPosition(BrowserPosition position){if(browserHistory.size()>=32)browserHistory.removeFirst();browserHistory.addLast(position);log.event("navigation_parent_saved","navigation","success",null,Diagnostics.obj("screen",position.screen(),"page_kind",position.page()==null?null:position.page().info().kind(),"focus",position.focus(),"history_depth",browserHistory.size()));}
    private void restorePosition(BrowserPosition previous){
        selectedSeasonId=previous.seasonId();seriesPage=previous.series();searchQuery=previous.query();searchGeneration++;
        if(previous.screen().equals("landing")){showMainMenu();TvUi.Stage target=scene;target.post(()->{if(scene!=target)return;for(View control:target.controls)if(previous.landingFocus().contentEquals(control.getContentDescription()==null?"":control.getContentDescription())){control.requestFocusFromTouch();break;}});}
        else if(previous.screen().equals("disney_studios"))showDisneyMenu(previous.focus());
        else if(previous.page()!=null){showBrowser(previous.page(),previous.focus(),previous.scroll());if(previous.page().info().kind().equals("watchlist")&&watchlistDirty&&menus!=null){CatalogBrowser.Row row=menus.destinations().get("Watchlist");if(row!=null&&row.target()!=null)run("catalog_watchlist_refresh",op->auth.catalog(currentProfiles.activeId(),row.target(),op),page->{watchlistDirty=false;showBrowser(page.withKind("watchlist"),Math.max(0,Math.min(previous.focus(),page.rows().size()-1)),0);});}}else showMainMenu();
    }
    private void clearBrowser(){browserPage=null;seriesPage=null;selectedSeasonId=null;browserHistory.clear();genrePages.clear();}
    private CatalogBrowser.Page visibleGenreMenu(CatalogBrowser.Page page){
        if(!java.util.Set.of("categories","genres").contains(page.info().kind()))return page;
        Diagnostics.Operation op=new Diagnostics.Operation("genre_menu_filter");
        java.util.Set<String> hidden=java.util.Set.of("audio description","sports","stories matter","genres","music videos","shorts");
        List<CatalogBrowser.Row> visible=new ArrayList<>();List<String> removed=new ArrayList<>(),input=new ArrayList<>(),labels=new ArrayList<>();
        for(CatalogBrowser.Row row:page.rows()){
            input.add(row.label());String name=row.label().replace('\u00a0',' ').trim().replaceAll("\\s+"," ").toLowerCase(java.util.Locale.ROOT);
            if(hidden.contains(name))removed.add(row.label());else{visible.add(row);labels.add(row.label());}
        }
        org.json.JSONObject details=Diagnostics.obj("input_count",page.rows().size(),"visible_count",visible.size(),"removed_count",removed.size(),"input_labels",new org.json.JSONArray(input),"visible_labels",new org.json.JSONArray(labels),"removed_labels",new org.json.JSONArray(removed),"provider_order_and_actions_preserved",true);
        log.event("genre_menu_filtered","genre_menu_filter","success",op,details);op.finish(log,"success",details);
        return new CatalogBrowser.Page(page.title(),page.description(),List.copyOf(visible),page.next(),page.pagination(),page.structure(),page.play(),page.genres(),page.info(),page.trailer(),page.save(),page.sections());
    }
    private void loadGenres(){
        if(busy)return;if(browserPage!=null&&java.util.Set.of("categories","genres").contains(browserPage.info().kind()))return;
        if(currentProfiles==null){List<CatalogBrowser.Row> rows=new ArrayList<>();for(String label:List.of("Featured","Seasonal","Stories Matter","Animation","Action/Adventure","Comedy"))rows.add(new CatalogBrowser.Row(label,"",null));pushPosition(position(-1));showBrowser(new CatalogBrowser.Page("Disney+","",List.copyOf(rows),null,"",Diagnostics.obj("sign_in_required",true),null,Map.of(),UiData.Info.EMPTY.withKind("categories"),null),1,0);return;}
        CatalogBrowser.Page scope=browserPage==null?null:browserPage.sections();
        if(scope!=null&&!CatalogBrowser.collections(scope).isEmpty()){pushPosition(position(-1));List<CatalogBrowser.Row> rows=CatalogBrowser.collections(scope);log.event("scoped_categories_opened","catalog_navigation","success",null,Diagnostics.obj("scope_title",scope.title(),"returned_collections",rows.size(),"provider_actions_preserved",true));showBrowser(new CatalogBrowser.Page(scope.title(),"",rows,null,"",Diagnostics.obj("network_or_studio_scoped",true),null,Map.of(),UiData.Info.EMPTY.withKind("categories"),null).withSections(scope),0,0);return;}
        if(menus==null||menus.categories().rows().isEmpty())loadMenus("__genres");else{pushPosition(position(-1));showBrowser(menus.categories(),0,0);}
    }
    private void selectFormat(CatalogBrowser.Format format){
        if(busy||currentProfiles==null||browserPage==null||browserPage.selection()==null||browserPage.selection().origin()==null||browserPage.selection().format()==format)return;
        CatalogBrowser.Page previous=browserPage;CatalogBrowser.BrowseSelection selected=previous.selection();String profileId=currentProfiles.activeId();
        run("catalog_format",op->{log.event("catalog_format_selected","catalog_filter","started",op,Diagnostics.obj("from_format",selected.format().name(),"format",format.name(),"source_reference",CatalogBrowser.referenceFingerprint(selected.origin()),"history_depth",browserHistory.size(),"provider_scope_preserved",true));return auth.catalog(profileId,selected.origin(),format,op);},page->{
            if(previous.sections()!=null)page=page.withSections(previous.sections());
            showBrowser(page,-1,0);TvUi.Stage recipient=scene;recipient.post(()->{if(scene==recipient)for(View control:recipient.controls)if(format.label.contentEquals(control.getContentDescription()==null?"":control.getContentDescription())){control.requestFocus();break;}});
            log.event("catalog_format_displayed","catalog_filter","success",null,Diagnostics.obj("format",format.name(),"source_reference",CatalogBrowser.referenceFingerprint(selected.origin()),"visible_rows",page.rows().size(),"rows",CatalogBrowser.rowStructure(page.rows()),"next_page",page.next()!=null,"same_parent",true,"history_depth",browserHistory.size()));
        });
    }
    private void openCatalog(CatalogBrowser.Ref target,int focus){
        if(busy||currentProfiles==null)return;
        String profileId=currentProfiles.activeId();
        BrowserPosition previous=position(focus);
        if(target.kind().equals("genre")){
            CatalogBrowser.Page page=genrePages.get(target.id());
            if(page==null){status.setText("Reload Genres to browse this category.");return;}
            pushPosition(previous);showBrowser(page,-1,0);return;
        }
        run("catalog_browse",op->{
            log.event("catalog_selection","catalog_navigation","started",op,Diagnostics.obj("target_kind",target.kind(),"target_fingerprint",CatalogBrowser.referenceFingerprint(target),"target_offset",target.offset(),"source_screen",previous.page()==null?previous.screen():previous.page().info().kind(),"source_selection",previous.focus()));
            CatalogBrowser.Row selected=previous.page()!=null&&focus>=0&&focus<previous.page().rows().size()?previous.page().rows().get(focus):null;
            String selectedKind=selected==null?"":selected.info().kind();boolean entity=selected!=null&&target.equals(selected.target())&&java.util.Set.of("page","deeplink").contains(target.kind())&&java.util.Set.of("movie","series","episode").contains(selectedKind);
            CatalogBrowser.Page page=entity?auth.browse(profileId,target,op):auth.catalog(profileId,target,op);
            if(entity&&page.play()==null&&page.structure().optBoolean("provider_empty_state_present")){
                    String detailsKind=selectedKind.equals("series")?"series":"movie";UiData.Info info=UiData.prefer(page.info(),selected.info()).withKind(detailsKind);
                    page=new CatalogBrowser.Page(page.title(),page.description(),page.rows(),page.next(),page.pagination(),page.structure(),page.play(),page.genres(),info,page.trailer(),page.save(),page.sections(),page.selection());
                    log.event("unavailable_title_details","catalog_navigation","success",op,Diagnostics.obj("selected_kind",selectedKind,"screen_kind",detailsKind,"provider_empty_state",true,"playback_action_available",false,"actual_selected_reference_preserved",true));
            }
            if(page.info().kind().equals("series")){
                log.event("series_seasons_opened","catalog_navigation","success",op,Diagnostics.obj("season_count",page.rows().stream().filter(r->r.target()!=null&&r.target().kind().equals("season")).count(),"returned_seasons",CatalogBrowser.rowStructure(page.rows()),"automatic_season_selection",false,"source_screen",previous.page()==null?previous.screen():previous.page().info().kind()));
                return new CatalogOpen(page,page,null);
            }
            if(target.kind().equals("season")){
                CatalogBrowser.Page series=previous.page()!=null&&previous.page().info().kind().equals("series")?previous.page():previous.series();
                log.event("season_episode_page_loaded","catalog_navigation","success",op,Diagnostics.obj("season_reference",CatalogBrowser.referenceFingerprint(target),"offset",target.offset(),"returned_rows",page.rows().size(),"returned_episodes",CatalogBrowser.rowStructure(page.rows()),"has_next",page.next()!=null));
                log.event("season_episodes_opened","catalog_navigation","success",op,Diagnostics.obj("season_reference",CatalogBrowser.referenceFingerprint(target),"episode_count",page.rows().size(),"provider_pages",1,"remaining_pages_async",page.next()!=null,"selected_by_user",true,"series_parent_available",series!=null));
                return new CatalogOpen(page,series,target.id());
            }
            return new CatalogOpen(page,null,null);
        },opened->{
            CatalogBrowser.Page page=opened.page();seriesPage=opened.series();
            if(!(previous.page()!=null&&previous.page().info().kind().equals("season")&&target.kind().equals("season")))pushPosition(previous);
            if(page.sections()==null&&previous.page()!=null&&previous.page().sections()!=null)page=page.withSections(previous.page().sections());
            selectedSeasonId=opened.seasonId();
            showBrowser(page,-1,0);
        });
    }
    private void showBrowser(CatalogBrowser.Page page,int restoreFocus,int restoreScroll){
        page=withProgress(visibleGenreMenu(page));
        browserPage=page;postLoginScreen=true;
        String kind=page.info().kind();TvUi.Actions actions=sceneActions();TvUi.Stage stage;CatalogBrowser.PlayRef preview=page.trailer();
        if(kind.equals("hulu_studios"))stage=ui.studios(page,Math.max(0,restoreFocus),actions);
        else if(kind.equals("brands")||kind.equals("categories")||kind.equals("genres")){stage=ui.arc(page.title(),page.rows(),Math.max(0,restoreFocus),false,actions);stage.containCircleArt();}
        else if(kind.equals("series"))stage=ui.seasons(page,actions);
        else if(kind.equals("season")){
            CatalogBrowser.Page parent=seriesPage;
            if(parent==null)for(java.util.Iterator<BrowserPosition> it=browserHistory.descendingIterator();it.hasNext();){CatalogBrowser.Page candidate=it.next().page();if(candidate!=null&&candidate.info().kind().equals("series")){parent=candidate;break;}}
            if(preview==null&&parent!=null)preview=parent.trailer();
            stage=ui.episodes(page,parent,selectedSeasonId,actions);
        }else if(kind.equals("movie"))stage=ui.details(page,actions);
        else if(kind.equals("continue_watching"))stage=ui.resume(page,Math.max(0,restoreFocus),actions);
        else stage=ui.gallery(page,Math.max(0,restoreFocus),actions);
        displayScene(stage);stage.restorePosition(restoreFocus,restoreScroll);
        if(stage.rail!=null){int generation=catalogGeneration;pairingTimer.postDelayed(()->refreshVisibleProgress(stage,generation),250);}
        if(page.structure().optBoolean("catalog_cache_stale"))refreshStalePage(page,stage,catalogGeneration);
        log.event("catalog_page_displayed","catalog_ui","success",null,Diagnostics.obj("screen_kind",kind,"row_count",page.rows().size(),"next_page",page.next()!=null,"history_depth",browserHistory.size(),"restored_position",restoreFocus>=0,"format",page.selection()==null?null:page.selection().format().name(),"format_selector",page.selection()!=null&&page.selection().origin()!=null));
        if(java.util.Set.of("movie","series","season").contains(kind)){
            trailerScene=stage;trailerAction=preview;
            log.event("background_trailer_available","ui_description",preview==null?"cancel":"success",null,Diagnostics.obj("screen_kind",kind,"provider_trailer_action",preview!=null,"circle_art_visible",stage.circleArtwork!=null&&stage.circleArtwork.getVisibility()==View.VISIBLE,"reason",preview==null?"no_returned_trailer":"returned_trailer","feature_fallback",false));
            startBackgroundTrailer();
        }
    }
    private static boolean railPage(CatalogBrowser.Page page){return !java.util.Set.of("brands","categories","genres","hulu_studios","series","season","movie").contains(page.info().kind());}
    private void markScreenReady(Diagnostics.Operation op){
        TvUi.Stage recipient=scene;if(recipient==null)return;int generation=catalogGeneration;CatalogBrowser.Page page=browserPage;
        recipient.postOnAnimation(()->{if(scene!=recipient||destroyed)return;int prepared=0;if(page!=null)for(int i=0;i<Math.min(3,page.rows().size());i++)if(artwork.ready(page.rows().get(i).info().art().poster()))prepared++;
            log.event("screen_ready_frame","loading_speed","success",op,Diagnostics.obj("input_to_frame_ms",SystemClock.elapsedRealtime()-op.started,"screen_kind",page==null?screenKind():page.info().kind(),"rows",page==null?0:page.rows().size(),"prepared_first_posters",prepared,"current_scene",true));});
        if(page!=null&&recipient.rail!=null)artwork.prepare(page.rows(),0,Math.min(3,page.rows().size()),false).whenComplete((value,error)->recipient.postOnAnimation(()->{if(scene==recipient&&generation==catalogGeneration&&!destroyed)log.event("first_posters_ready_frame","loading_speed",error==null?"success":"failure",op,Diagnostics.obj("input_to_art_frame_ms",SystemClock.elapsedRealtime()-op.started,"first_posters",Math.min(3,page.rows().size()),"exception",error==null?null:Diagnostics.exception(error)));}));
    }
    private void refreshVisibleProgress(TvUi.Stage recipient,int generation){
        if(destroyed||busy||scene!=recipient||generation!=catalogGeneration||recipient.rail==null||currentProfiles==null||progressHydration!=null)return;
        CatalogBrowser.Page base=browserPage;String profile=currentProfiles.activeId();Diagnostics.Operation op=new Diagnostics.Operation("catalog_progress_background");progressHydration=op;
        executor.execute(()->{try{CatalogBrowser.Page refreshed=auth.refreshProgress(profile,base,op);op.checkNavigation();op.finish(log,"success",Diagnostics.obj("foreground_blocked",false,"rows",refreshed.rows().size()));runOnUiThread(()->{if(progressHydration==op)progressHydration=null;if(destroyed||scene!=recipient||generation!=catalogGeneration)return;if(browserPage!=base){refreshVisibleProgress(recipient,generation);return;}browserPage=withProgress(refreshed);recipient.updatePage(browserPage);});}
            catch(Exception error){op.finish(log,op.navigationAbandoned||op.cancelled?"cancel":"failure",Diagnostics.obj("optional_progress_only",true,"content_retained",true,"exception",Diagnostics.exception(error)));runOnUiThread(()->{if(progressHydration==op)progressHydration=null;});}});
    }
    private <T> void backgroundCatalog(String kind,TvUi.Stage owner,int generation,boolean refresh,CatalogJob<T> job,java.util.function.Consumer<T> success){
        if(destroyed||currentProfiles==null)return;String profile=currentProfiles.activeId();Diagnostics.Operation op=new Diagnostics.Operation(kind);catalogWork.add(op);
        executor.execute(()->{
            try{
                op.checkNavigation();DisneyAuth reader=auth.catalogSnapshot(profile,op);
                CATALOG_EXECUTOR.execute(()->{
                    int parallel=CATALOG_ACTIVE.incrementAndGet();reader.revalidating(refresh);
                    log.event("catalog_parallel_read_started","catalog_warm","started",op,Diagnostics.obj("active_readers",parallel,"worker_limit",5,"read_only_snapshot",true,"foreground_blocked",false,"refresh_stale",refresh));
                    try{
                        op.checkNavigation();T result=job.read(reader,op);op.checkNavigation();
                        executor.execute(()->{try{auth.acceptCatalogMetadata(reader,op);}catch(Exception error){log.event("catalog_snapshot_metadata_discarded","catalog_warm","cancel",op,Diagnostics.exception(error));}});
                        op.finish(log,"success",Diagnostics.obj("foreground_blocked",false,"read_only_snapshot",true,"refresh_stale",refresh));
                        runOnUiThread(()->{if(!destroyed&&scene==owner&&generation==catalogGeneration&&currentProfiles!=null&&profile.equals(currentProfiles.activeId())&&auth.snapshotCurrent(reader))success.accept(result);});
                    }catch(Exception error){op.finish(log,op.navigationAbandoned||op.cancelled?"cancel":"failure",Diagnostics.obj("foreground_blocked",false,"exception",Diagnostics.exception(error)));}
                    finally{reader.revalidating(false);CATALOG_ACTIVE.decrementAndGet();catalogWork.remove(op);}
                });
            }catch(Exception error){catalogWork.remove(op);op.finish(log,op.navigationAbandoned||op.cancelled?"cancel":"failure",Diagnostics.obj("foreground_blocked",false,"exception",Diagnostics.exception(error)));}
        });
    }
    private void acceptWarmMenus(DisneyAuth.Menus loaded,boolean genres){
        if(currentProfiles==null)return;
        CatalogBrowser.Page categories=genres||menus==null?loaded.categories():menus.categories();
        menus=new DisneyAuth.Menus(loaded.brands(),categories,loaded.destinations(),profileAvatar);
        DisneyAuth.Menus snapshot=menus;DisneyAuth.Profile profile=currentProfiles.active();String context=auth.menuContext(),avatar=profileAvatar;long epoch=auth.generation();
        executor.execute(()->{if(!destroyed&&epoch==auth.generation())menuCache.write(profile,context,snapshot,avatar,new Diagnostics.Operation("catalog_warm_menu_save"));});
    }
    private void warmArt(CatalogBrowser.Page page){for(int i=0;i<Math.min(3,page.rows().size());i++){UiData.Art art=page.rows().get(i).info().art();artwork.preloadAhead(art.poster());if(i==0)artwork.preloadAhead(art.hero());}}
    private void scheduleWarmMenus(){
        if(destroyed||currentProfiles==null||!landingVisible||scene==null||menus==null||warmGeneration==catalogGeneration)return;
        TvUi.Stage owner=scene;int generation=catalogGeneration;warmGeneration=generation;String profile=currentProfiles.activeId(),avatar=profileAvatar;
        Map<String,CatalogBrowser.Row> navigation=menus.destinations();CatalogBrowser.Row home=navigation.get("For You"),hulu=navigation.get("Hulu"),watchlist=navigation.get("Watchlist");
        if(home!=null&&home.target()!=null)backgroundCatalog("catalog_warm_home",owner,generation,true,(reader,op)->reader.catalog(profile,home.target(),op),this::warmArt);
        backgroundCatalog("catalog_menus",owner,generation,true,(reader,op)->reader.navigationMenus(profile,avatar,op),loaded->acceptWarmMenus(loaded,false));
        if(hulu!=null&&hulu.target()!=null)backgroundCatalog("catalog_warm_hulu",owner,generation,true,(reader,op)->reader.huluStudios(profile,hulu.target(),op),this::warmArt);
        backgroundCatalog("catalog_menus",owner,generation,true,(reader,op)->reader.menus(profile,avatar,op),loaded->acceptWarmMenus(loaded,true));
        if(watchlist!=null&&watchlist.target()!=null)backgroundCatalog("catalog_warm_watchlist",owner,generation,true,(reader,op)->reader.catalog(profile,watchlist.target(),op),this::warmArt);
    }
    private void refreshStalePage(CatalogBrowser.Page base,TvUi.Stage owner,int generation){
        if(currentProfiles==null)return;String profile=currentProfiles.activeId(),kind=base.info().kind();CatalogBrowser.BrowseSelection selected=base.selection();CatalogBrowser.Row hulu=menus==null?null:menus.destinations().get("Hulu");
        if(selected==null&&!kind.equals("continue_watching")&&!(kind.equals("hulu_studios")&&hulu!=null))return;
        backgroundCatalog("catalog_revalidate_"+(kind.equals("watchlist")?"watchlist":kind.equals("continue_watching")?"continue":kind),owner,generation,true,(reader,op)->{
            if(kind.equals("continue_watching"))return reader.continueWatching(profile,op);
            if(kind.equals("hulu_studios"))return reader.huluStudios(profile,hulu.target(),op);
            return reader.catalog(profile,selected.origin(),selected.format(),op);
        },fresh->{
            boolean merged=browserPage==base&&owner.rail!=null;
            if(merged){browserPage=withProgress(base.append(fresh));owner.updatePage(browserPage);prefetchCatalog(owner.selected);}
            log.event("catalog_stale_revalidated","catalog_cache","success",null,Diagnostics.obj("cache_refreshed",true,"visible_rail_appended",merged,"selection_retained",true,"arc_redrawn",false,"loading_text_visible",false));
        });
    }
    private void abandonPrefetch(String reason){
        for(Diagnostics.Operation work:catalogWork)work.abandonNavigation();
        for(Diagnostics.Operation auxiliary:new Diagnostics.Operation[]{progressHydration,warmOperation,searchOperation})if(auxiliary!=null)auxiliary.abandonNavigation();
        Diagnostics.Operation previous=catalogPrefetch;if(previous==null||previous.navigationAbandoned)return;
        previous.abandonNavigation();log.event("catalog_prefetch_abandoned","catalog_prefetch","cancel",previous,Diagnostics.obj("reason",reason,"finish_inflight_account_rotation",true,"stop_before_next_source",true));
    }
    private void prefetchCatalog(int position){
        if(destroyed||busy||playbackController!=null||currentProfiles==null||browserPage==null||scene==null||(scene.rail==null&&!browserPage.info().kind().equals("season"))||browserPage.next()==null||catalogPrefetch!=null||position+(browserPage.info().kind().equals("season")?12:80)<browserPage.rows().size()||SystemClock.elapsedRealtime()<prefetchRetryAt)return;
        CatalogBrowser.Page base=browserPage;CatalogBrowser.Ref next=base.next();TvUi.Stage recipient=scene;int generation=catalogGeneration;
        String profileId=currentProfiles.activeId();Diagnostics.Operation op=new Diagnostics.Operation("catalog_prefetch");catalogPrefetch=op;
        log.event("catalog_prefetch_started","catalog_prefetch","started",op,Diagnostics.obj("selected_index",position,"loaded_rows",base.rows().size(),"rows_ahead",base.rows().size()-position-1,"request_offset",next.offset(),"request_kind",next.kind(),"foreground_blocked",false));
        // Share the serialized account executor: never discard a rotated session by cancelling a refresh on navigation.
        executor.execute(()->{
            try{CatalogBrowser.Page following=auth.browse(profileId,next,op);op.check();if(next.equals(following.next()))throw new IOException("Provider pagination did not advance");op.finish(log,"success",Diagnostics.obj("returned_rows",following.rows().size(),"next_page",following.next()!=null));
                runOnUiThread(()->{if(catalogPrefetch==op)catalogPrefetch=null;if(destroyed)return;
                    if(generation!=catalogGeneration||scene!=recipient||browserPage!=base){log.event("catalog_prefetch_discarded","catalog_prefetch","cancel",op,Diagnostics.obj("navigation_changed",true,"session_refresh_completed",true));if(scene!=null)prefetchCatalog(scene.selected);return;}
                    browserPage=withProgress(base.append(following));recipient.updatePage(browserPage);prefetchRetryAt=0;
                    log.event("catalog_prefetch_applied","catalog_prefetch","success",op,Diagnostics.obj("previous_rows",base.rows().size(),"loaded_rows",browserPage.rows().size(),"appended_rows",browserPage.rows().size()-base.rows().size(),"selected_index",recipient.selected,"same_screen",true,"focus_preserved",true,"history_depth",browserHistory.size(),"next_page",browserPage.next()!=null));refreshVisibleProgress(recipient,generation);prefetchCatalog(recipient.selected);
                });
            }catch(Exception error){op.finish(log,op.cancelled||op.navigationAbandoned?"cancel":"failure",Diagnostics.obj("exception",Diagnostics.exception(error),"navigation_abandoned",op.navigationAbandoned,"filled_viewport_retained",true));runOnUiThread(()->{
                if(catalogPrefetch==op)catalogPrefetch=null;if(destroyed)return;
                if(op.navigationAbandoned||generation!=catalogGeneration||scene!=recipient){log.event("catalog_prefetch_discarded","catalog_prefetch","cancel",op,Diagnostics.obj("navigation_changed",true,"session_refresh_completed",true,"retry_delay_applied_to_new_screen",false));if(scene!=null)prefetchCatalog(scene.selected);return;}
                prefetchRetryAt=SystemClock.elapsedRealtime()+10000;pairingTimer.postDelayed(()->{if(scene!=null)prefetchCatalog(scene.selected);},10000);
            });}
        });
    }
    private void backFromBrowser(){
        if(busy){cancelContentOperation();return;}
        if(!browserHistory.isEmpty())restorePosition(browserHistory.removeLast());else showMainMenu();
    }
    private final class Tracking {
        final String profile;final CatalogBrowser.PlayRef selected;final PlaybackPlan plan;
        final CatalogBrowser.Row recent;
        final String season;
        long latestPosition,latestDuration,lastCloudAt,revision;boolean completed,queued,force;
        Tracking(String profile,CatalogBrowser.PlayRef selected,PlaybackPlan plan,CatalogBrowser.Row recent,BrowserPosition saved){
            this.profile=profile;this.selected=selected;this.plan=plan;this.recent=recent;
            season=saved.page()==null?null:switch(saved.page().info().kind()){
                case "season" -> saved.seasonId();
                case "continue_watching" -> playbackHistory.seasonFor(profile,selected);
                default -> null;
            };
        }
        void sample(long position,long duration,boolean ended,String reason){
            if(latestPosition==position&&latestDuration==duration&&completed==ended&&revision>0)return;latestPosition=position;latestDuration=duration;completed=ended;revision++;
            progress.write(profile,selected,position,duration,ended);if(!selected.equals(plan.resolved))progress.write(profile,plan.resolved,position,duration,ended);
            playbackHistory.remember(profile,recent,season);auth.progressSaved();
            force|=!reason.equals("interval")&&!reason.equals("seek");if(force||SystemClock.elapsedRealtime()-lastCloudAt>=30000)queue();
        }
        void queue(){
            if(queued||plan.mediaId.isEmpty()||plan.fguid.isEmpty())return;queued=true;long sentRevision=revision,position=latestPosition;force=false;
            executor.execute(()->{Diagnostics.Operation op=new Diagnostics.Operation("playback_progress");try{boolean saved=auth.updateProgress(profile,plan,position,op);op.finish(log,saved?"success":"cancel",Diagnostics.obj("position_ms",position,"provider_saved",saved,"local_progress_retained",true));}catch(Exception error){op.finish(log,destroyed?"cancel":"failure",Diagnostics.exception(error));}runOnUiThread(()->{queued=false;lastCloudAt=SystemClock.elapsedRealtime();if(!destroyed&&force&&revision!=sentRevision)queue();});});
        }
    }
    private CatalogBrowser.Row recentPlayback(BrowserPosition saved,CatalogBrowser.PlayRef selected){
        CatalogBrowser.Page page=saved.page();if(page==null)return null;CatalogBrowser.Row source=null;
        if(page.info().kind().equals("continue_watching")&&saved.focus()>=0&&saved.focus()<page.rows().size())source=page.rows().get(saved.focus());
        if(source==null){Iterator<BrowserPosition> parents=browserHistory.descendingIterator();while(parents.hasNext()){BrowserPosition parent=parents.next();if(parent.page()==null||parent.focus()<0||parent.focus()>=parent.page().rows().size())continue;CatalogBrowser.Row row=parent.page().rows().get(parent.focus());if(row.target()!=null&&Set.of("title","movie","series").contains(row.info().kind())&&Set.of("page","deeplink").contains(row.target().kind())){source=row;break;}}}
        CatalogBrowser.Row episode=saved.focus()>=0&&saved.focus()<page.rows().size()?page.rows().get(saved.focus()):null;
        if(source!=null)return new CatalogBrowser.Row(source.label(),episode!=null&&page.info().kind().equals("season")?episode.description():source.description(),source.target(),selected,source.info());
        CatalogBrowser.Ref target=selected.deeplinkId()!=null&&selected.deeplinkId().matches("[A-Za-z0-9_-]{1,200}")?new CatalogBrowser.Ref("deeplink",selected.deeplinkId(),0):null;
        return new CatalogBrowser.Row(page.title(),page.description(),target,selected,page.info());
    }
    private void startPlayback(CatalogBrowser.PlayRef selected,int focus){startPlayback(selected,focus,false);}
    private void startPlayback(CatalogBrowser.PlayRef selected,int focus,boolean restart){
        if(busy||currentProfiles==null)return;
        stopBackgroundTrailer("foreground_playback",false);
        String profileId=currentProfiles.activeId();BrowserPosition saved=position(focus);boolean trailer=browserPage!=null&&selected!=null&&selected.equals(browserPage.trailer());
        CatalogBrowser.PlayRef nextAction=null;int nextIndex=-1;if(!trailer&&browserPage!=null&&browserPage.info().kind().equals("season")&&focus>=0)for(int i=focus+1;i<browserPage.rows().size();i++)if(browserPage.rows().get(i).play()!=null){nextAction=browserPage.rows().get(i).play();nextIndex=i;break;}CatalogBrowser.PlayRef following=nextAction;int followingIndex=nextIndex;
        run("playback_prepare",op->auth.playback(profileId,selected,PlaybackController.secureDevice(log,op),op),plan->{
            try{
                PlaybackProgress.State local=trailer?null:progress.read(profileId,selected);if(local==null&&!trailer)local=progress.read(profileId,plan.resolved);long initial=restart||trailer?0:local==null?plan.position:local.completed()?0:local.position();
                log.event("playback_resume_selected","playback_prepare","success",null,Diagnostics.obj("provider_position_ms",plan.position,"local_position_available",local!=null,"selected_position_ms",initial,"restart",restart,"trailer",trailer,"linear",plan.resolved.linear()));PlaybackPlan actual=plan.at(initial);
                Tracking tracking=trailer||plan.resolved.linear()?null:new Tracking(profileId,selected,actual,recentPlayback(saved,selected),saved);
                playbackReturn=saved;
                playbackController=new PlaybackController(this,actual,log,()->playbackFinished(saved,tracking),this::showReport,()->{
                    stopPlayback("user_retry",true);startPlayback(selected,focus);
                },preferences(),tracking==null?null:tracking::sample,following==null?null:()->{stopPlayback("next_episode",true);startPlayback(following,followingIndex);},awake->{if(awake&&!activityStopped)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});
                if(activityStopped){playbackController.hostStopped();log.event("foreground_plan_completed_while_backgrounded","player_lifecycle","success",null,Diagnostics.obj("paused_before_presentation",true,"user_resume_required",true));}
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);if(!activityStopped)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setContentView(playbackController.view);
                PlaybackController opened=playbackController;opened.configureSystemSession(this,recentPlayback(saved,selected).label(),()->{if(playbackController==opened)stopPlayback("media_stop",true);},following==null?null:()->{if(playbackController==opened){stopPlayback("next_episode",true);startPlayback(following,followingIndex);}});opened.view.post(()->{if(playbackController==opened&&!activityStopped)opened.focusControls();});
            }catch(Exception error){
                log.event("player_initialization_failure","player","failure",null,Diagnostics.exception(error));
                stopPlayback("initialization_failure",true);status.setText("The player could not start. Save the diagnostic report for details.");
            }
        });
    }
    private void playbackFinished(BrowserPosition saved, Tracking track) {
        if (playbackReturn != saved || playbackController == null) return;
        boolean advance = track != null && track.season != null && track.completed
                && !destroyed && !activityStopped && !isFinishing() && !busy
                && currentProfiles != null && track.profile.equals(currentProfiles.activeId());
        // Finish and flush the current episode exactly once, including at a season boundary.
        // Keep a real, usable episode screen behind preparation so Back cancels cleanly.
        changingEpisode = advance;
        try { stopPlayback("ended", true); } finally { changingEpisode = false; }
        if (!advance) return;
        boolean resume = saved.page().info().kind().equals("continue_watching");
        run("catalog_next_episode", op -> {
            EpisodeSequence.Step next = EpisodeSequence.following(
                    resume ? null : saved.page(), track.season, saved.series(), saved.focus(), track.selected,
                    ref -> {
                        op.checkNavigation();
                        log.event("episode_page_requested","episode_autoplay","started",op,Diagnostics.obj(
                                "offset",ref.offset(),"same_season",ref.id().equals(track.season)));
                        return auth.browse(track.profile, ref, op);
                    });
            op.checkNavigation();
            log.event("episode_autoplay_resolved","episode_autoplay","success",op,Diagnostics.obj(
                    "from_resume",resume,"next_found",next!=null,"previous_index",saved.focus(),
                    "next_index",next==null?-1:next.index(),"season_change",next!=null&&next.seasonIndex()>=0));
            return next;
        }, next -> {
            if (next == null || destroyed || activityStopped || isFinishing() || playbackController != null
                    || currentProfiles == null || !track.profile.equals(currentProfiles.activeId())) return;
            if (resume) pushPosition(saved);
            if (next.seasonIndex() >= 0 && !browserHistory.isEmpty()) {
                BrowserPosition parent = browserHistory.peekLast();
                if (parent.page() == saved.series()) {
                    browserHistory.removeLast();
                    browserHistory.addLast(new BrowserPosition(parent.page(),next.seasonIndex(),0,null,
                            parent.series(),parent.screen(),parent.landingFocus(),parent.query()));
                }
            }
            changingEpisode = true;
            try {
                selectedSeasonId = next.season();
                seriesPage = saved.series();
                if (next.page() != saved.page()) showBrowser(next.page(),next.index(),0);
                startPlayback(next.play(), next.index());
            } finally { changingEpisode = false; }
        });
    }
    private void stopPlayback(String reason,boolean restore){
        PlaybackController current=playbackController;playbackController=null;
        if(current!=null)current.release(reason);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        BrowserPosition previous=playbackReturn;playbackReturn=null;
        if(restore&&!destroyed&&previous!=null&&previous.page()!=null){restorePosition(previous);log.event("playback_parent_restored","navigation","success",null,Diagnostics.obj("reason",reason,"page_kind",previous.page().info().kind(),"selected_index",previous.focus(),"scroll_position",previous.scroll(),"history_depth",browserHistory.size(),"player_active",playbackController!=null));}
    }
    private void startBackgroundTrailer(){
        if(changingEpisode||destroyed||activityStopped||playbackController!=null||currentProfiles==null||!preferences().previews()||trailerScene==null||trailerScene!=scene||trailerAction==null||backgroundTrailer!=null||trailerPreparation!=null)return;
        TvUi.Stage recipient=trailerScene;CatalogBrowser.PlayRef selected=trailerAction;int generation=trailerGeneration;
        String profileId=currentProfiles.activeId();Diagnostics.Operation op=new Diagnostics.Operation("background_trailer_prepare");trailerPreparation=op;
        log.event("operation_started","background_trailer_prepare","started",op,Diagnostics.obj("provider_trailer_action",true,"foreground_blocked",false,"loading_text_visible",false,"generation",generation));
        // Finish serialized account refreshes even after navigation; only discard their stale media plans.
        executor.execute(()->{
            try{
                PlaybackPlan plan=auth.playback(profileId,selected,PlaybackController.secureDevice(log,op),op);op.check();op.finish(log,"success",Diagnostics.obj("provider_trailer_plan",true));
                runOnUiThread(()->{
                    if(trailerPreparation==op)trailerPreparation=null;
                    if(destroyed||activityStopped||generation!=trailerGeneration||scene!=recipient||playbackController!=null){log.event("background_trailer_discarded","background_trailer_prepare","cancel",op,Diagnostics.obj("navigation_or_lifecycle_changed",true,"session_refresh_completed",true));return;}
                    try{
                        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                        PlaybackController opened=new PlaybackController(this,plan,log,new PlaybackController.BackgroundListener(){
                            public void playing(Diagnostics.Operation playerOperation){if(!destroyed&&!activityStopped&&generation==trailerGeneration&&scene==recipient&&backgroundTrailer!=null)recipient.trailerPlaying(playerOperation);}
                            public void finished(String reason){if(generation==trailerGeneration&&scene==recipient)stopBackgroundTrailer(reason,false);}
                        });
                        backgroundTrailer=opened;recipient.attachTrailer(opened.view,op);
                    }catch(Exception error){log.event("background_trailer_initialization_failure","background_trailer_player","failure",op,Diagnostics.exception(error));stopBackgroundTrailer("initialization_failure",false);}
                });
            }catch(Exception error){
                log.event("background_trailer_prepare_failure","background_trailer_prepare",op.cancelled?"cancel":"failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"artwork_retained",true,"feature_fallback",false));op.finish(log,op.cancelled?"cancel":"failure",Diagnostics.exception(error));
                runOnUiThread(()->{if(trailerPreparation==op)trailerPreparation=null;});
            }
        });
    }
    private void stopBackgroundTrailer(String reason,boolean clearDescription){
        trailerGeneration++;Diagnostics.Operation pending=trailerPreparation;trailerPreparation=null;
        PlaybackController current=backgroundTrailer;backgroundTrailer=null;
        if(current!=null)current.release(reason);if(trailerScene!=null)trailerScene.clearTrailer();
        if(current!=null||pending!=null)log.event("background_trailer_stopped","ui_description","cancel",pending,Diagnostics.obj("reason",reason,"player_released",current!=null,"pending_plan_invalidated",pending!=null,"generation",trailerGeneration,"circle_art_restored",trailerScene!=null&&trailerScene.circleArtwork!=null&&trailerScene.circleArtwork.getVisibility()==View.VISIBLE));
        if(current!=null&&playbackController==null)getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(clearDescription){trailerScene=null;trailerAction=null;}
    }
    private void cancelContentOperation(){
        if(active==null){status.setText("No operation is running.");return;}
        Diagnostics.Operation stopped=active;if(stopped==menuPreparation)menuAfter=null;boolean finishRefresh=retryable(stopped.kind)||stopped.kind.equals("profile_select");if(finishRefresh)stopped.abandonNavigation();else stopped.cancel();if(stopped.kind.equals("watchlist_update"))watchlistDirty=true;stopped.finish(log,"cancel",Diagnostics.obj("user_requested",true,"stale_result_will_be_discarded",finishRefresh,"account_refresh_allowed_to_finish",finishRefresh,"stop_before_next_catalog_step",finishRefresh));active=null;setBusy(false);
        status.setText("Operation canceled. Retry when ready.");
    }
    private void clearExitPrompt(String reason){
        if(exitPromptAt<0)return;exitPromptAt=-1;if(exitPrompt!=null){exitPrompt.cancel();exitPrompt=null;}
        log.event("root_exit_prompt_cleared","navigation_exit","cancel",null,Diagnostics.obj("reason",reason));
    }
    private boolean backOnMainMenu(Diagnostics.Operation operation){
        long now=android.os.SystemClock.elapsedRealtime();
        if(exitPromptAt>=0&&now-exitPromptAt<=EXIT_CONFIRM_MS){
            long interval=now-exitPromptAt;clearExitPrompt("exit_confirmed");
            log.event("root_exit_confirmed","navigation_exit","success",operation,Diagnostics.obj("interval_ms",interval,"window_ms",EXIT_CONFIRM_MS,"account_clear_requested",false,"task_removal_requested",true));
            finishAndRemoveTask();return true;
        }
        clearExitPrompt("confirmation_expired");exitPromptAt=now;
        Toast shown=Toast.makeText(this,"Hit Back again to exit",Toast.LENGTH_SHORT);exitPrompt=shown;
        if(android.os.Build.VERSION.SDK_INT>=30)shown.addCallback(new Toast.Callback(){
            @Override public void onToastShown(){log.event("root_exit_prompt_visibility","navigation_exit","success",operation,Diagnostics.obj("visible",true,"message","Hit Back again to exit"));}
            @Override public void onToastHidden(){log.event("root_exit_prompt_visibility","navigation_exit","success",operation,Diagnostics.obj("visible",false));}
        });
        shown.show();log.event("root_exit_prompt_requested","navigation_exit","success",operation,Diagnostics.obj("message","Hit Back again to exit","window_ms",EXIT_CONFIRM_MS,"activity_retained",true));return false;
    }
    private void handleBack(){
        Diagnostics.Operation operation=new Diagnostics.Operation("remote_back");String before=playbackController==null?screenKind():"player";int depth=browserHistory.size();boolean dismissed=false,exitRequested=false;
        try{
            if(playbackController!=null){clearExitPrompt("player_back");dismissed=playbackController.dismissControls();if(!dismissed)stopPlayback("user_back",true);}
            else if(busy&&active!=null&&(active.kind.startsWith("catalog_")||active.kind.equals("playback_prepare")||active.kind.equals("profiles")||active.kind.equals("watchlist_update"))){clearExitPrompt("pending_request_back");cancelContentOperation();}
            else if(mainVisible&&landingVisible)exitRequested=backOnMainMenu(operation);
            else{clearExitPrompt("child_screen_back");if(busy)cancelContentOperation();else if(postLoginScreen)backFromBrowser();else returnMain();}
            operation.finish(log,"success",Diagnostics.obj("from_screen",before,"to_screen",playbackController==null?screenKind():"player","history_before",depth,"history_after",browserHistory.size(),"player_controls_dismissed",dismissed,"player_active",playbackController!=null,"exit_requested",exitRequested,"is_finishing",isFinishing()));
        }catch(Exception error){operation.finish(log,"failure",Diagnostics.exception(error));throw error;}
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();
        if(event.getAction()==KeyEvent.ACTION_DOWN&&key!=KeyEvent.KEYCODE_BACK&&key!=KeyEvent.KEYCODE_BUTTON_B)clearExitPrompt("other_remote_input");
        if(key==KeyEvent.KEYCODE_BUTTON_B){if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())handleBack();return true;}
        if(key==KeyEvent.KEYCODE_BUTTON_A||key==KeyEvent.KEYCODE_BUTTON_SELECT||key==KeyEvent.KEYCODE_NUMPAD_ENTER)
            event=new KeyEvent(event.getDownTime(),event.getEventTime(),event.getAction(),KeyEvent.KEYCODE_DPAD_CENTER,event.getRepeatCount(),event.getMetaState(),event.getDeviceId(),event.getScanCode(),event.getFlags(),event.getSource());
        if(android.os.Build.VERSION.SDK_INT<33&&event.getKeyCode()==KeyEvent.KEYCODE_BACK){
            if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())handleBack();return true;
        }
        return super.dispatchKeyEvent(event);
    }
    private void showReport(){
        View previous=getWindow().getDecorView().findFocus();
        String complete=log.report();String preview=complete;
        if(complete.length()>64000){int start=complete.indexOf('\n',complete.length()-64000);preview="Showing the most recent entries. Save / share includes the complete report and earlier attempts.\n\n"+complete.substring(start<0?complete.length()-64000:start+1);}
        log.event("report_opened","diagnostics","success",null,Diagnostics.obj("complete_characters",complete.length(),"preview_characters",preview.length(),"complete_export_available",true));
        TextView view=text(preview,12);view.setTextIsSelectable(true);view.setPadding(dp(16),dp(12),dp(16),dp(12));
        ScrollView scroll=new ScrollView(this);scroll.addView(view);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Complete diagnostic report").setView(scroll).setPositiveButton("Save / share",(d,w)->shareReport()).create();dialog.setOnDismissListener(d->returnDialogFocus(previous));dialog.show();frameless(dialog);
    }
    private void shareReport(){
        try{
            log.event("report_export","diagnostics","started",null,Diagnostics.obj());
            File target=new File(getCacheDir(),"diagnostic-report.jsonl");
            try(FileOutputStream output=new FileOutputStream(target)){output.write(log.report().getBytes(StandardCharsets.UTF_8));}
            Uri uri=Uri.parse("content://"+BuildConfig.APPLICATION_ID+".reports/diagnostic-report.jsonl");
            Intent intent=new Intent(Intent.ACTION_SEND).setType("application/x-ndjson").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("Diagnostic report",uri));
            startActivity(Intent.createChooser(intent,"Save or share diagnostic report"));
            log.event("report_export","diagnostics","success",null,Diagnostics.obj("chooser_opened",true,"delivery_confirmed",false));
        }catch(Exception error){log.event("report_export","diagnostics","failure",null,Diagnostics.exception(error));new AlertDialog.Builder(this).setMessage("Android could not open the report sharing chooser. The report remains available in this app.").setPositiveButton("OK",null).show();}
    }
    private void abandonDestroyedNavigation(){abandonPrefetch("activity_destroyed");if(active!=null&&(retryable(active.kind)||active.kind.equals("profile_select")))active.abandonNavigation();if(menuPreparation!=null)menuPreparation.abandonNavigation();}
    @Override protected void onStart(){super.onStart();activityStopped=false;if(playbackController!=null)playbackController.hostStarted();startBackgroundTrailer();}
    @Override protected void onStop(){clearExitPrompt("activity_stopped");activityStopped=true;stopBackgroundTrailer("background",false);if(playbackController!=null)playbackController.hostStopped();super.onStop();}
    @Override protected void onDestroy(){clearExitPrompt("activity_destroyed");destroyed=true;abandonDestroyedNavigation();searchGeneration++;searchTimer.removeCallbacksAndMessages(null);stopBackgroundTrailer("activity_destroyed",true);stopPlayback("activity_destroyed",false);if(active!=null&&!retryable(active.kind)&&!active.kind.equals("profile_select")){active.cancel();active.finish(log,"cancel",Diagnostics.obj("activity_destroyed",true));}active=null;menuPreparation=null;catalogPrefetch=null;clearActivationDisplay();if(email!=null)email.setText("");if(code!=null)code.setText("");pendingEmail=null;if(artwork!=null)artwork.close();log.event("activity_destroyed","lifecycle","success",null,Diagnostics.obj("player_released",playbackController==null,"serialized_account_rotation_allowed_to_finish",true,"ui_results_discarded",true));super.onDestroy();}
}
