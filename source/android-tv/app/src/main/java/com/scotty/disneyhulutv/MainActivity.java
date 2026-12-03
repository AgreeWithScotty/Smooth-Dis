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

/** Native TV browsing and playback; the user is designing the final visual UI. */
public final class MainActivity extends Activity {
    private Diagnostics log;
    private SessionStore store;
    private DisneyAuth auth;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private Diagnostics.Operation active;
    private LinearLayout panel;
    private TextView status;
    private TextView activationCode,activationExpiry,accountHeading;
    private final Handler pairingTimer=new Handler(Looper.getMainLooper());
    private EditText email,code;
    private Button primary,resend,cancel,reports,otherDevice,restoreRetry;
    private boolean codeRequested,busy,destroyed;
    private String pendingEmail;
    private final List<Button> screenButtons=new ArrayList<>();
    private DisneyAuth.Account currentAccount;
    private DisneyAuth.Profiles currentProfiles;
    private boolean postLoginScreen;
    private ScrollView rootScroll;
    private CatalogBrowser.Page browserPage;
    private CatalogBrowser.Page seriesPage;
    private record BrowserPosition(CatalogBrowser.Page page,int focus,int scroll,String seasonId,CatalogBrowser.Page series,String screen,String landingFocus){}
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
    private ArtworkLoader artwork;
    private TvUi ui;
    private TvUi.Stage scene;
    private DisneyAuth.Menus menus;
    private boolean mainVisible,landingVisible,disneyRoot;
    private String pendingMainSelection;
    private int catalogGeneration;
    private Diagnostics.Operation catalogPrefetch;
    private long prefetchRetryAt;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(android.os.Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::handleBack);
        log=new Diagnostics(this);store=new SessionStore(this);auth=new DisneyAuth(log,store);
        artwork=new ArtworkLoader(this,log);ui=new TvUi(this,artwork,log);
        executor.execute(()->PlaybackController.recordEnvironment(log));
        showMainMenu();
        if(store.exists())run("session_restore",op->auth.restore(op),account->{currentAccount=account;run("profiles",op->auth.profiles(op),profiles->{currentProfiles=profiles;if(profiles.active()!=null){showMainMenu();loadMenus(null);}else{showMainMenu();showProfiles(profiles);}});});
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
    private void displayScene(TvUi.Stage value){stopBackgroundTrailer("navigation",true);catalogGeneration++;landingVisible=false;mainVisible=false;scene=value;rootScroll=null;screenButtons.clear();primary=null;otherDevice=null;resend=null;restoreRetry=null;cancel=null;reports=null;accountHeading=null;status=value.status;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);setContentView(value);}
    private TvUi.Actions sceneActions(){return new TvUi.Actions(){
        public boolean signedIn(){return currentAccount!=null;}
        public void back(){handleBack();}
        public void account(){if(busy)return;if(currentAccount==null){showForm();prepare();}else signOutFromMain();}
        public void report(){showReport();}public void genres(){loadGenres();}public void home(){if(currentProfiles==null){pendingMainSelection="__home";showForm();prepare();}else loadHome(currentProfiles.activeId());}
        public void open(CatalogBrowser.Row row,int index){log.event("catalog_selection","catalog_navigation","started",null,Diagnostics.obj("label",row.label(),"index",index,"target_kind",row.target()==null?null:row.target().kind(),"target_fingerprint",CatalogBrowser.referenceFingerprint(row.target()),"screen",screenKind(),"busy",busy));if(mainVisible){if(currentProfiles==null){pendingMainSelection=row.label();showForm();prepare();}else if(row.target()==null)loadMenus(row.label());else openCatalog(row.target(),index);}else if(row.target()!=null)openCatalog(row.target(),index);else if(row.play()!=null)startPlayback(row.play(),index);else if(currentProfiles==null){pendingMainSelection="__category:"+row.label();showForm();prepare();}}
        public void destination(String label){openDestination(label);}
        public void profiles(){if(busy)return;if(currentAccount==null){showForm();prepare();}else loadProfiles();}
        public void details(CatalogBrowser.Row row,int index){if(busy)return;if(row.target()!=null){openCatalog(row.target(),index);return;}CatalogBrowser.Page scope=browserPage==null?null:browserPage.sections();pushPosition(position(index));showBrowser(new CatalogBrowser.Page(row.label(),row.description(),List.of(),null,"",Diagnostics.obj("details_from_returned_row",true),row.play(),Map.of(),row.info().withKind("movie"),null).withSections(scope),-1,0);}
        public void prefetch(int position){prefetchCatalog(position);}
        public void play(CatalogBrowser.PlayRef action,int index){startPlayback(action,index);}public void next(){if(browserPage!=null&&browserPage.next()!=null)openCatalog(browserPage.next(),browserPage.rows().size());}
        public void save(WatchlistAction action){if(busy||currentProfiles==null)return;AlertDialog dialog=new AlertDialog.Builder(MainActivity.this).setTitle("Watchlist").setItems(new String[]{"Add to Watchlist","Remove from Watchlist"},(choiceDialog,which)->{String profileId=currentProfiles.activeId();run("watchlist_update",op->{auth.save(profileId,action,which==0,op);return which==0;},added->status.setText(added?"Added to Watchlist":"Removed from Watchlist"));}).create();dialog.show();frameless(dialog);}
    };}
    private void showMainMenu(){
        clearBrowser();postLoginScreen=true;DisneyAuth.Profile profile=currentProfiles==null?null:currentProfiles.active();
        displayScene(ui.landing(profile==null?"":profile.name(),menus==null?"":menus.avatar(),profile!=null,sceneActions()));mainVisible=true;landingVisible=true;disneyRoot=false;
        log.event("main_menu_displayed","ui","success",null,Diagnostics.obj("screen","profile_landing","sign_in_button",currentAccount==null,"sign_out_button",currentAccount!=null,"account_screen",false,"on_screen_back",false,"frames",false,"content_cards",false,"profile_avatar_present",menus!=null&&!menus.avatar().isEmpty(),"profile_values_omitted",true));
    }
    private void showDisneyMenu(){showDisneyMenu(0);}
    private void showDisneyMenu(int focus){
        browserPage=null;selectedSeasonId=null;postLoginScreen=true;List<CatalogBrowser.Row> rows=menus==null?new ArrayList<>():menus.brands().rows();
        if(menus==null)for(String name:List.of("Disney","Pixar","Marvel","Star Wars","National Geographic","The Simpsons"))rows.add(new CatalogBrowser.Row(name,"",null));
        displayScene(ui.arc("Disney+",rows,Math.max(0,focus),true,sceneActions()));mainVisible=true;landingVisible=false;disneyRoot=true;
        log.event("disney_menu_displayed","ui","success",null,Diagnostics.obj("on_screen_back",false,"frames",false,"provider_menu_loaded",menus!=null));
    }
    private void openDestination(String label){
        if(busy)return;if(currentProfiles==null){pendingMainSelection="__landing:"+label;showForm();prepare();return;}
        if(menus==null){loadMenus("__landing:"+label);return;}
        BrowserPosition origin=position(-1,label);
        if(label.equals("Disney+")){pushPosition(origin);showDisneyMenu();return;}
        CatalogBrowser.Row row=menus.destinations().get(label);if(row==null||row.target()==null){status.setText(label+" is not available for this profile.");log.event("landing_destination_unavailable","catalog_navigation","failure",null,Diagnostics.obj("destination",label,"provider_action_present",false));return;}
        log.event("landing_destination_selected","catalog_navigation","started",null,Diagnostics.obj("destination",label,"provider_action_present",true));
        if(label.equals("Hulu")){run("catalog_hulu_studios",op->auth.huluStudios(currentProfiles.activeId(),row.target(),op),page->{pushPosition(origin);selectedSeasonId=null;showBrowser(page,0,0);});return;}
        run("catalog_browse",op->{CatalogBrowser.Page page=auth.browse(currentProfiles.activeId(),row.target(),op);if(label.equals("Watchlist")&&page.rows().size()==1&&page.rows().get(0).target()!=null&&page.rows().get(0).target().kind().equals("set"))return auth.catalog(currentProfiles.activeId(),page.rows().get(0).target(),op);return page;},page->{pushPosition(origin);selectedSeasonId=null;CatalogBrowser.Page result=label.equals("Continue Watching")?page.withKind("continue_watching"):page;showBrowser(result,-1,0);
        });
    }
    private void returnMain(){
        if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("user_requested",true));active=null;}busy=false;clearActivationDisplay();if(currentAccount==null)auth.invalidate();clearForms();showMainMenu();
    }
    private void clearForms(){if(email!=null)email.setText("");if(code!=null)code.setText("");pendingEmail=null;codeRequested=false;}
    private void loadMenus(String after){
        if(busy)return;if(currentProfiles==null){pendingMainSelection=after;showForm();prepare();return;}
        String profileId=currentProfiles.activeId();run("catalog_menus",op->auth.menus(profileId,op),loaded->{menus=loaded;if("__genres".equals(after)){pushPosition(position(-1));showBrowser(menus.categories(),0,0);return;}showMainMenu();if(after!=null){if(after.startsWith("__landing:")){openDestination(after.substring(10));return;}else if(after.equals("__home"))loadHome(profileId);else{String name=after.startsWith("__category:")?after.substring(11):after;List<CatalogBrowser.Row> choices=after.startsWith("__category:")?menus.categories().rows():menus.brands().rows();for(CatalogBrowser.Row row:choices)if(row.label().equalsIgnoreCase(name)){openCatalog(row.target(),0);return;}status.setText("This collection is not available for the current profile.");}}});
    }
    private int scrollValue(){return rootScroll!=null?rootScroll.getScrollY():scene!=null?scene.scrollValue():0;}
    private EditText field(String hint,int type){
        EditText view=new EditText(this);view.setHint(hint);view.setTextColor(Color.WHITE);view.setHintTextColor(Color.LTGRAY);view.setSingleLine(true);
        view.setInputType(type);view.setSaveEnabled(false);view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        view.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);view.setMinHeight(dp(48));return view;
    }
    private void showForm(){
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
    private void setBusy(boolean value){busy=value;if(scene!=null)scene.busy(value);for(Button button:screenButtons)if(button!=cancel&&button!=reports)button.setEnabled(!value);if(email!=null)email.setEnabled(!value&&!codeRequested);if(code!=null)code.setEnabled(!value);}
    private interface Job<T>{T call(Diagnostics.Operation operation)throws Exception;}
    private interface Done<T>{void accept(T value);}
    private <T> void run(String kind,Job<T> task,Done<T> done){
        if(busy)return;catalogGeneration++;Diagnostics.Operation op=new Diagnostics.Operation(kind);active=op;setBusy(true);
        status.setText("");
        log.event("operation_started",kind,"started",op,Diagnostics.obj("loading_text_visible",status.length()>0,"controls_disabled",busy));
        executor.execute(()->{
            try{T value=task.call(op);CatalogBrowser.Page loaded=value instanceof CatalogBrowser.Page page?page:value instanceof CatalogOpen opened?opened.page():null;if(loaded!=null&&railPage(loaded)){
                    artwork.prepare(loaded.rows(),0,Math.min(8,loaded.rows().size()),false).get(45,TimeUnit.SECONDS);
                    artwork.prepare(loaded.rows(),0,Math.min(3,loaded.rows().size()),true).get(45,TimeUnit.SECONDS);
                }op.check();op.finish(log,"success",Diagnostics.obj("account_verified",auth.verified()));
                runOnUiThread(()->{if(destroyed||active!=op){log.event("navigation_result_discarded",kind,"cancel",op,Diagnostics.obj("navigation_changed",true,"account_refresh_completed",true));return;}active=null;clearActivationDisplay();setBusy(false);status.setText("");done.accept(value);});
            }catch(Exception error){op.finish(log,op.cancelled?"cancel":"failure",Diagnostics.obj("exception",Diagnostics.exception(error)));
                runOnUiThread(()->{if(destroyed||active!=op)return;active=null;clearActivationDisplay();setBusy(false);if(accountHeading!=null&&!auth.verified())accountHeading.setText("Sign-in needs verification");status.setText(errorMessage(error,op));if(codeRequested)code.requestFocus();else if(primary!=null)primary.requestFocus();});}
        });
    }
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
        if(busy)return;run("sign_out",op->{auth.signOut(op);return null;},ignored->{currentAccount=null;currentProfiles=null;menus=null;clearForms();showMainMenu();});
    }
    private void enterAccount(DisneyAuth.Account account){
        currentAccount=account;clearForms();showMainMenu();run("profiles",op->auth.profiles(op),profiles->{currentProfiles=profiles;if(profiles.active()!=null)showProfileHome(profiles);else{showMainMenu();showProfiles(profiles);}});
    }
    private void loadProfiles(){if(!busy)run("profiles",op->auth.profiles(op),this::showProfiles);}
    private void showProfiles(DisneyAuth.Profiles profiles){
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
        dialog.show();frameless(dialog);if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);if(first!=null)first.requestFocus();
        log.event("profile_popup_displayed","profile_ui","success",null,Diagnostics.obj("other_profile_count",others,"main_screen_retained",landingVisible,"account_screen",false,"private_profile_values_omitted",true));
    }
    private void frameless(AlertDialog dialog){if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(TvUi.BLACK));TvUi.borderless(dialog.getWindow().getDecorView());}for(int which:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}){Button button=dialog.getButton(which);if(button!=null)TvUi.style(button);}}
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
        dialog.setOnDismissListener(d->pin.setText(""));dialog.show();frameless(dialog);
        if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=pin.getText().toString();if(!value.matches("[0-9]{4}")){pin.setError("Enter four digits");return;}
            pin.setText("");dialog.dismiss();hideKeyboard();selectProfile(profile,value);
        });pin.requestFocus();
    }
    private void selectProfile(DisneyAuth.Profile profile,String pin){
        run("profile_select",op->auth.selectProfile(profile.id(),pin,op),this::showProfileHome);
    }
    private void showProfileHome(DisneyAuth.Profiles profiles){
        currentProfiles=profiles;menus=null;String pending=pendingMainSelection;pendingMainSelection=null;showMainMenu();loadMenus(pending);
    }
    private void loadHome(String profileId){
        BrowserPosition origin=position(-1);run("catalog_home",op->auth.browse(profileId,new CatalogBrowser.Ref("deeplink","home",0),op),page->{pushPosition(origin);selectedSeasonId=null;showBrowser(page,-1,0);});
    }
    private String screenKind(){return landingVisible?"landing":mainVisible?"disney_studios":browserPage==null?"account":browserPage.info().kind();}
    private BrowserPosition position(int focus){View focused=scene==null?null:scene.findFocus();String label=focused==null||focused.getContentDescription()==null?"":focused.getContentDescription().toString();return position(focus,label);}
    private BrowserPosition position(int focus,String landingFocus){return new BrowserPosition(browserPage,focus>=0?focus:scene==null?-1:scene.selected,scrollValue(),selectedSeasonId,seriesPage,landingVisible?"landing":mainVisible?"disney_studios":"browse",landingFocus);}
    private void pushPosition(BrowserPosition position){if(browserHistory.size()>=32)browserHistory.removeFirst();browserHistory.addLast(position);log.event("navigation_parent_saved","navigation","success",null,Diagnostics.obj("screen",position.screen(),"page_kind",position.page()==null?null:position.page().info().kind(),"focus",position.focus(),"history_depth",browserHistory.size()));}
    private void restorePosition(BrowserPosition previous){
        selectedSeasonId=previous.seasonId();seriesPage=previous.series();
        if(previous.screen().equals("landing")){showMainMenu();TvUi.Stage target=scene;target.post(()->{if(scene!=target)return;for(View control:target.controls)if(previous.landingFocus().contentEquals(control.getContentDescription()==null?"":control.getContentDescription())){control.requestFocusFromTouch();break;}});}
        else if(previous.screen().equals("disney_studios"))showDisneyMenu(previous.focus());
        else if(previous.page()!=null)showBrowser(previous.page(),previous.focus(),previous.scroll());else showMainMenu();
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
        if(menus==null)loadMenus("__genres");else{pushPosition(position(-1));showBrowser(menus.categories(),0,0);}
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
            CatalogBrowser.Page page=auth.catalog(profileId,target,op);
            if(page.info().kind().equals("series")){
                log.event("series_seasons_opened","catalog_navigation","success",op,Diagnostics.obj("season_count",page.rows().stream().filter(r->r.target()!=null&&r.target().kind().equals("season")).count(),"returned_seasons",CatalogBrowser.rowStructure(page.rows()),"automatic_season_selection",false,"source_screen",previous.page()==null?previous.screen():previous.page().info().kind()));
                return new CatalogOpen(page,page,null);
            }
            if(target.kind().equals("season")){
                CatalogBrowser.Page series=previous.page()!=null&&previous.page().info().kind().equals("series")?previous.page():previous.series();
                List<CatalogBrowser.Row> episodes=new ArrayList<>(page.rows());java.util.Set<String> seen=new java.util.HashSet<>();for(CatalogBrowser.Row row:episodes)seen.add(CatalogBrowser.titleFingerprint(row));
                CatalogBrowser.Ref next=page.next();int pages=1;log.event("season_episode_page_loaded","catalog_navigation","success",op,Diagnostics.obj("season_reference",CatalogBrowser.referenceFingerprint(target),"offset",target.offset(),"returned_rows",page.rows().size(),"returned_episodes",CatalogBrowser.rowStructure(page.rows()),"has_next",next!=null));
                while(next!=null){
                    if(pages>=50||!next.kind().equals("season")||!next.id().equals(target.id())||next.offset()<=target.offset())throw new IllegalStateException("Season pagination did not stay within the selected season");
                    CatalogBrowser.Ref requested=next;CatalogBrowser.Page more=auth.browse(profileId,requested,op);pages++;
                    for(CatalogBrowser.Row row:more.rows())if(seen.add(CatalogBrowser.titleFingerprint(row)))episodes.add(row);
                    next=more.next();if(next!=null&&next.offset()<=requested.offset())throw new IllegalStateException("Season pagination did not advance");
                    log.event("season_episode_page_loaded","catalog_navigation","success",op,Diagnostics.obj("season_reference",CatalogBrowser.referenceFingerprint(target),"offset",requested.offset(),"returned_rows",more.rows().size(),"returned_episodes",CatalogBrowser.rowStructure(more.rows()),"has_next",next!=null));
                }
                page=new CatalogBrowser.Page(page.title(),page.description(),List.copyOf(episodes),null,page.pagination(),page.structure(),page.play(),page.genres(),page.info(),page.trailer(),page.save(),page.sections());
                log.event("season_episodes_opened","catalog_navigation","success",op,Diagnostics.obj("season_reference",CatalogBrowser.referenceFingerprint(target),"episode_count",episodes.size(),"provider_pages",pages,"selected_by_user",true,"series_parent_available",series!=null));
                return new CatalogOpen(page,series,target.id());
            }
            return new CatalogOpen(page,null,null);
        },opened->{
            CatalogBrowser.Page page=opened.page();seriesPage=opened.series();
            if(!(previous.page()!=null&&previous.page().info().kind().equals("season")&&target.kind().equals("season")))pushPosition(previous);
            if(previous.page()!=null&&previous.page().sections()!=null)page=page.withSections(previous.page().sections());
            selectedSeasonId=opened.seasonId();
            showBrowser(page,-1,0);
        });
    }
    private void showBrowser(CatalogBrowser.Page page,int restoreFocus,int restoreScroll){
        page=visibleGenreMenu(page);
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
        log.event("catalog_page_displayed","catalog_ui","success",null,Diagnostics.obj("screen_kind",kind,"row_count",page.rows().size(),"next_page",page.next()!=null,"history_depth",browserHistory.size(),"restored_position",restoreFocus>=0));
        if(java.util.Set.of("movie","series","season").contains(kind)){
            trailerScene=stage;trailerAction=preview;
            log.event("background_trailer_available","ui_description",preview==null?"cancel":"success",null,Diagnostics.obj("screen_kind",kind,"provider_trailer_action",preview!=null,"circle_art_visible",stage.circleArtwork!=null&&stage.circleArtwork.getVisibility()==View.VISIBLE,"reason",preview==null?"no_returned_trailer":"returned_trailer","feature_fallback",false));
            startBackgroundTrailer();
        }
    }
    private static boolean railPage(CatalogBrowser.Page page){return !java.util.Set.of("brands","categories","genres","hulu_studios","series","season","movie").contains(page.info().kind());}
    private void prefetchCatalog(int position){
        if(destroyed||busy||playbackController!=null||currentProfiles==null||browserPage==null||scene==null||scene.rail==null||browserPage.next()==null||catalogPrefetch!=null||position+80<browserPage.rows().size()||SystemClock.elapsedRealtime()<prefetchRetryAt)return;
        CatalogBrowser.Page base=browserPage;CatalogBrowser.Ref next=base.next();TvUi.Stage recipient=scene;int generation=catalogGeneration;
        String profileId=currentProfiles.activeId();Diagnostics.Operation op=new Diagnostics.Operation("catalog_prefetch");catalogPrefetch=op;
        log.event("catalog_prefetch_started","catalog_prefetch","started",op,Diagnostics.obj("selected_index",position,"loaded_rows",base.rows().size(),"rows_ahead",base.rows().size()-position-1,"request_offset",next.offset(),"request_kind",next.kind(),"foreground_blocked",false));
        // Share the serialized account executor: never discard a rotated session by cancelling a refresh on navigation.
        executor.execute(()->{
            try{CatalogBrowser.Page following=auth.browse(profileId,next,op);op.check();if(next.equals(following.next()))throw new IOException("Provider pagination did not advance");op.finish(log,"success",Diagnostics.obj("returned_rows",following.rows().size(),"next_page",following.next()!=null));
                runOnUiThread(()->{if(catalogPrefetch==op)catalogPrefetch=null;if(destroyed)return;
                    if(generation!=catalogGeneration||scene!=recipient||browserPage!=base){log.event("catalog_prefetch_discarded","catalog_prefetch","cancel",op,Diagnostics.obj("navigation_changed",true,"session_refresh_completed",true));if(scene!=null)prefetchCatalog(scene.selected);return;}
                    browserPage=base.append(following);recipient.updatePage(browserPage);prefetchRetryAt=0;
                    log.event("catalog_prefetch_applied","catalog_prefetch","success",op,Diagnostics.obj("previous_rows",base.rows().size(),"loaded_rows",browserPage.rows().size(),"appended_rows",browserPage.rows().size()-base.rows().size(),"selected_index",recipient.selected,"same_screen",true,"focus_preserved",true,"history_depth",browserHistory.size(),"next_page",browserPage.next()!=null));prefetchCatalog(recipient.selected);
                });
            }catch(Exception error){op.finish(log,op.cancelled?"cancel":"failure",Diagnostics.obj("exception",Diagnostics.exception(error),"filled_viewport_retained",true));runOnUiThread(()->{if(catalogPrefetch==op)catalogPrefetch=null;prefetchRetryAt=SystemClock.elapsedRealtime()+10000;if(!destroyed)pairingTimer.postDelayed(()->{if(scene!=null)prefetchCatalog(scene.selected);},10000);});}
        });
    }
    private void backFromBrowser(){
        if(busy){cancelContentOperation();return;}
        if(!browserHistory.isEmpty())restorePosition(browserHistory.removeLast());else showMainMenu();
    }
    private void startPlayback(CatalogBrowser.PlayRef selected,int focus){
        if(busy||currentProfiles==null)return;
        stopBackgroundTrailer("foreground_playback",false);
        String profileId=currentProfiles.activeId();BrowserPosition saved=position(focus);
        run("playback_prepare",op->auth.playback(profileId,selected,PlaybackController.secureDevice(log,op),op),plan->{
            try{
                playbackReturn=saved;
                playbackController=new PlaybackController(this,plan,log,()->stopPlayback("ended",true),this::showReport,()->{
                    stopPlayback("user_retry",true);startPlayback(selected,focus);
                });
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SECURE);setContentView(playbackController.view);
                PlaybackController opened=playbackController;opened.view.post(()->{if(playbackController==opened)opened.focusControls();});
            }catch(Exception error){
                log.event("player_initialization_failure","player","failure",null,Diagnostics.exception(error));
                stopPlayback("initialization_failure",true);status.setText("The player could not start. Save the diagnostic report for details.");
            }
        });
    }
    private void stopPlayback(String reason,boolean restore){
        PlaybackController current=playbackController;playbackController=null;
        if(current!=null)current.release(reason);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        BrowserPosition previous=playbackReturn;playbackReturn=null;
        if(restore&&!destroyed&&previous!=null&&previous.page()!=null){restorePosition(previous);log.event("playback_parent_restored","navigation","success",null,Diagnostics.obj("reason",reason,"page_kind",previous.page().info().kind(),"selected_index",previous.focus(),"scroll_position",previous.scroll(),"history_depth",browserHistory.size(),"player_active",playbackController!=null));}
    }
    private void startBackgroundTrailer(){
        if(destroyed||activityStopped||playbackController!=null||currentProfiles==null||trailerScene==null||trailerScene!=scene||trailerAction==null||backgroundTrailer!=null||trailerPreparation!=null)return;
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
        Diagnostics.Operation stopped=active;boolean finishRefresh=stopped.kind.startsWith("catalog_")||stopped.kind.equals("playback_prepare");if(!finishRefresh)stopped.cancel();stopped.finish(log,"cancel",Diagnostics.obj("user_requested",true,"stale_result_will_be_discarded",finishRefresh,"account_refresh_allowed_to_finish",finishRefresh));active=null;setBusy(false);
        status.setText("Operation canceled. Retry when ready.");
    }
    private void handleBack(){
        Diagnostics.Operation operation=new Diagnostics.Operation("remote_back");String before=playbackController==null?screenKind():"player";int depth=browserHistory.size();boolean dismissed=false;
        try{
            if(playbackController!=null){dismissed=playbackController.dismissControls();if(!dismissed)stopPlayback("user_back",true);}
            else if(busy)cancelContentOperation();
            else if(mainVisible&&landingVisible){/* Stay on the main screen; Home leaves the app. */}
            else if(postLoginScreen)backFromBrowser();else returnMain();
            operation.finish(log,"success",Diagnostics.obj("from_screen",before,"to_screen",playbackController==null?screenKind():"player","history_before",depth,"history_after",browserHistory.size(),"player_controls_dismissed",dismissed,"player_active",playbackController!=null,"exit_requested",false,"is_finishing",isFinishing()));
        }catch(Exception error){operation.finish(log,"failure",Diagnostics.exception(error));throw error;}
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(android.os.Build.VERSION.SDK_INT<33&&event.getKeyCode()==KeyEvent.KEYCODE_BACK){
            if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())handleBack();return true;
        }
        return super.dispatchKeyEvent(event);
    }
    private void showReport(){
        String complete=log.report();String preview=complete;
        if(complete.length()>64000){int start=complete.indexOf('\n',complete.length()-64000);preview="Showing the most recent entries. Save / share includes the complete report and earlier attempts.\n\n"+complete.substring(start<0?complete.length()-64000:start+1);}
        log.event("report_opened","diagnostics","success",null,Diagnostics.obj("complete_characters",complete.length(),"preview_characters",preview.length(),"complete_export_available",true));
        TextView view=text(preview,12);view.setTextIsSelectable(true);view.setPadding(dp(16),dp(12),dp(16),dp(12));
        ScrollView scroll=new ScrollView(this);scroll.addView(view);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Complete diagnostic report").setView(scroll).setPositiveButton("Save / share",(d,w)->shareReport()).create();dialog.show();frameless(dialog);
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
    @Override protected void onStart(){super.onStart();activityStopped=false;startBackgroundTrailer();}
    @Override protected void onStop(){activityStopped=true;stopBackgroundTrailer("background",false);if(playbackController!=null)stopPlayback("background",true);super.onStop();}
    @Override protected void onDestroy(){destroyed=true;stopBackgroundTrailer("activity_destroyed",true);stopPlayback("activity_destroyed",false);if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("activity_destroyed",true));}if(catalogPrefetch!=null){Diagnostics.Operation pending=catalogPrefetch;new Thread(()->{pending.cancel();pending.finish(log,"cancel",Diagnostics.obj("activity_destroyed",true));},"CatalogPrefetchCleanup").start();}clearActivationDisplay();auth.invalidate();if(email!=null)email.setText("");if(code!=null)code.setText("");pendingEmail=null;if(artwork!=null)artwork.close();executor.shutdownNow();super.onDestroy();}
}
