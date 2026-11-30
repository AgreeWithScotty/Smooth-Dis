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
    private record BrowserPosition(CatalogBrowser.Page page,int focus,int scroll){}
    private final Deque<BrowserPosition> browserHistory=new ArrayDeque<>();
    private final Map<String,CatalogBrowser.Page> genrePages=new HashMap<>();
    private PlaybackController playbackController;
    private BrowserPosition playbackReturn;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(android.os.Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::handleBack);
        log=new Diagnostics(this);store=new SessionStore(this);auth=new DisneyAuth(log,store);
        executor.execute(()->PlaybackController.recordEnvironment(log));
        showForm();
        if(store.exists())run("session_restore",op->auth.restore(op),this::enterAccount);
        else prepare();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size){TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(Color.rgb(235,242,244));view.setPadding(0,dp(6),0,dp(8));return view;}
    private void root(){
        screenButtons.clear();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(16,24,32));
        LinearLayout outer=new LinearLayout(this);outer.setOrientation(LinearLayout.VERTICAL);outer.setGravity(Gravity.CENTER);
        outer.setPadding(dp(36),dp(24),dp(36),dp(24));
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        outer.addView(panel,new LinearLayout.LayoutParams(Math.min(dp(640),getResources().getDisplayMetrics().widthPixels-dp(72)),LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.addView(outer);setContentView(scroll);rootScroll=scroll;
        panel.addView(text("Disney+ / Hulu",28));
    }
    private Button button(String value,Runnable action){Button button=new Button(this);button.setText(value);button.setAllCaps(false);button.setSaveEnabled(false);button.setMinHeight(dp(46));button.setOnClickListener(v->action.run());screenButtons.add(button);return button;}
    private EditText field(String hint,int type){
        EditText view=new EditText(this);view.setHint(hint);view.setTextColor(Color.WHITE);view.setHintTextColor(Color.LTGRAY);view.setSingleLine(true);
        view.setInputType(type);view.setSaveEnabled(false);view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        view.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);view.setMinHeight(dp(48));return view;
    }
    private void showForm(){
        clearBrowser();
        postLoginScreen=false;currentAccount=null;currentProfiles=null;
        accountHeading=null;restoreRetry=null;clearActivationDisplay();
        root();panel.addView(text("Sign in with MyDisney",21));
        panel.addView(text("Use the email associated with your Disney+ and Hulu subscriptions. Disney will send your sign-in code by email.",16));
        email=field("MyDisney email",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        code=field("Email verification code",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);code.setVisibility(View.GONE);
        panel.addView(email);panel.addView(code);status=text("Connecting to Disney…",15);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);panel.addView(status);
        primary=button("Send sign-in code",this::submit);panel.addView(primary);
        resend=button("Send another code",this::send);resend.setVisibility(View.GONE);panel.addView(resend);
        otherDevice=button("Sign in using another device",this::pair);panel.addView(otherDevice);
        if(store.exists()){restoreRetry=button("Retry saved sign-in",()->run("session_restore",op->auth.restore(op),this::showAccount));panel.addView(restoreRetry);}
        cancel=button("Cancel",this::cancelAttempt);panel.addView(cancel);
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);
        email.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE){submit();return true;}return false;});
        code.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE){submit();return true;}return false;});
        primary.requestFocus();
    }
    private void prepare(){run("login_prepare",op->{auth.prepare(op);return null;},ignored->{
        status.setText("Ready. Enter your MyDisney email.");boolean requested=primary.requestFocus();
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
        status=text("Waiting for Disney sign-in…",16);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);panel.addView(status);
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
    private void hideKeyboard(){InputMethodManager manager=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(manager!=null)manager.hideSoftInputFromWindow(panel.getWindowToken(),0);}
    private void setBusy(boolean value){busy=value;for(Button button:screenButtons)if(button!=cancel&&button!=reports)button.setEnabled(!value);if(email!=null)email.setEnabled(!value&&!codeRequested);if(code!=null)code.setEnabled(!value);}
    private interface Job<T>{T call(Diagnostics.Operation operation)throws Exception;}
    private interface Done<T>{void accept(T value);}
    private <T> void run(String kind,Job<T> task,Done<T> done){
        if(busy)return;Diagnostics.Operation op=new Diagnostics.Operation(kind);active=op;setBusy(true);
        if(accountHeading!=null&&kind.equals("session_restore"))accountHeading.setText("Checking saved sign-in…");
        status.setText(switch(kind){case "request_code"->"Requesting a sign-in code…";case "verify_login"->"Verifying with Disney…";case "session_restore"->"Checking saved sign-in with Disney…";case "catalog_genres"->"Loading genres…";case "playback_prepare"->"Starting playback…";case "catalog_home","catalog_browse"->"Loading titles…";default->"Connecting to Disney…";});
        log.event("operation_started",kind,"started",op,Diagnostics.obj());
        executor.execute(()->{
            try{T value=task.call(op);op.check();op.finish(log,"success",Diagnostics.obj("account_verified",auth.verified()));
                runOnUiThread(()->{if(destroyed||active!=op)return;active=null;clearActivationDisplay();setBusy(false);done.accept(value);});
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
            if(f.stage.startsWith("profile")||f.stage.startsWith("catalog"))return "Disney could not complete "+f.stage.replace('_',' ')+". Retry or save the diagnostic report.";
            if(f.stage.equals("verify_code"))return "Disney could not verify that code. Try again or request another code. The diagnostic report has the details.";
            if(f.stage.equals("session_refresh")||f.stage.equals("session_verify"))return "Saved sign-in could not be verified. Retry, or cancel to sign in again. The diagnostic report has the details.";
            return "Disney sign-in stopped at "+f.stage.replace('_',' ')+" (HTTP "+f.status+"). Retry or save the diagnostic report.";
        }
        return "Sign-in could not complete. Check your connection and retry. The diagnostic report has the failure details.";
    }
    private void cancelAttempt(){
        if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("user_requested",true));active=null;}
        auth.invalidate();pendingEmail=null;codeRequested=false;busy=false;
        clearActivationDisplay();
        log.event("login_cancelled","login","cancel",null,Diagnostics.obj("user_requested",true));
        email.setText("");code.setText("");showForm();status.setText("Sign-in canceled. Enter your email to start again.");setBusy(false);
    }
    private void showAccount(DisneyAuth.Account account){
        clearBrowser();
        postLoginScreen=true;currentAccount=account;currentProfiles=null;
        email.setText("");code.setText("");root();otherDevice=null;resend=null;restoreRetry=null;accountHeading=text("MyDisney sign-in verified",23);panel.addView(accountHeading);
        cancel=null;reports=null;status=text("Disney confirmed the account. Choose a profile to check its home data.",17);panel.addView(status);
        if(!account.supportedLocation())panel.addView(text("Disney reported that this session is outside a supported location.",16));
        primary=button("Choose profile",this::loadProfiles);panel.addView(primary);
        panel.addView(button("Check sign-in again",()->run("session_restore",op->auth.restore(op),this::enterAccount)));
        panel.addView(button("Sign out on this TV",()->{
            if(busy)return;
            run("sign_out",op->{auth.signOut(op);return null;},ignored->{pendingEmail=null;codeRequested=false;showForm();prepare();});
        }));
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);primary.requestFocus();
    }
    private void enterAccount(DisneyAuth.Account account){showAccount(account);loadProfiles();}
    private void loadProfiles(){if(!busy)run("profiles",op->auth.profiles(op),this::showProfiles);}
    private void showProfiles(DisneyAuth.Profiles profiles){
        clearBrowser();
        postLoginScreen=true;currentProfiles=profiles;root();otherDevice=null;resend=null;restoreRetry=null;cancel=null;reports=null;
        accountHeading=text("Choose a profile",23);panel.addView(accountHeading);
        status=text(profiles.items().isEmpty()?"Disney returned no profiles. Manage profiles in Disney+ and retry.":"Choose the profile to use on this TV.",16);panel.addView(status);
        Button first=null;DisneyAuth.Profile activeProfile=profiles.active();
        for(DisneyAuth.Profile profile:profiles.items()){
            String label=profile.name()+(profile.kidsMode()?" · Junior Mode":"")+(profile.pinProtected()?" · PIN required":"");
            Button choice=button(label,()->chooseProfile(profile));panel.addView(choice);if(first==null)first=choice;
        }
        if(activeProfile!=null&&activeProfile.kidsMode()&&activeProfile.exitProtected())panel.addView(text("Disney requires an exit challenge to leave this Junior Mode profile. This build cannot complete that challenge.",15));
        Button retry=button("Reload profiles",this::loadProfiles);panel.addView(retry);primary=first==null?retry:first;
        panel.addView(button("Account",()->showAccount(currentAccount)));
        cancel=button("Cancel current operation",this::cancelContentOperation);panel.addView(cancel);
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);primary.requestFocus();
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
        dialog.setOnDismissListener(d->pin.setText(""));dialog.show();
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
        clearBrowser();
        postLoginScreen=true;currentProfiles=profiles;root();otherDevice=null;resend=null;restoreRetry=null;cancel=null;reports=null;
        DisneyAuth.Profile selected=profiles.active();
        accountHeading=text(selected==null?"Choose a profile":selected.name(),23);panel.addView(accountHeading);
        status=text("Profile confirmed by Disney. Load its home collections and titles.",16);panel.addView(status);
        primary=button("Load home titles",()->loadHome(profiles.activeId()));panel.addView(primary);
        panel.addView(button("Genres",this::loadGenres));
        panel.addView(button("Choose another profile",this::loadProfiles));
        panel.addView(button("Account",()->showAccount(currentAccount)));
        cancel=button("Cancel current operation",this::cancelContentOperation);panel.addView(cancel);
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);primary.requestFocus();
    }
    private void loadHome(String profileId){
        run("catalog_home",op->auth.browse(profileId,new CatalogBrowser.Ref("deeplink","home",0),op),page->{clearBrowser();showBrowser(page,-1,0);});
    }
    private void clearBrowser(){browserPage=null;browserHistory.clear();genrePages.clear();}
    private void loadGenres(){
        if(busy||currentProfiles==null)return;String profileId=currentProfiles.activeId();
        run("catalog_genres",op->auth.genres(profileId,op),genres->{clearBrowser();genrePages.putAll(genres.pages());showBrowser(genres.menu(),-1,0);});
    }
    private void openCatalog(CatalogBrowser.Ref target,int focus){
        if(busy||currentProfiles==null)return;
        String profileId=currentProfiles.activeId();
        BrowserPosition previous=new BrowserPosition(browserPage,focus,rootScroll.getScrollY());
        if(target.kind().equals("genre")){
            CatalogBrowser.Page page=genrePages.get(target.id());
            if(page==null){status.setText("Reload Genres to browse this category.");return;}
            if(previous.page()!=null){if(browserHistory.size()>=12)browserHistory.removeFirst();browserHistory.addLast(previous);}showBrowser(page,-1,0);return;
        }
        run("catalog_browse",op->auth.browse(profileId,target,op),page->{
            if(previous.page()!=null){if(browserHistory.size()>=12)browserHistory.removeFirst();browserHistory.addLast(previous);}
            showBrowser(page,-1,0);
        });
    }
    private void showBrowser(CatalogBrowser.Page page,int restoreFocus,int restoreScroll){
        browserPage=page;postLoginScreen=true;root();otherDevice=null;resend=null;restoreRetry=null;cancel=null;reports=null;
        accountHeading=text(page.title(),23);panel.addView(accountHeading);
        status=text("Choose a title to play, or browse a collection or season.",15);panel.addView(status);
        Button play=null;
        if(page.play()!=null){play=button("Play",()->startPlayback(page.play(),-1));panel.addView(play);}
        TextView details=null;
        if(!page.description().isEmpty()){details=text(page.description(),16);details.setSaveEnabled(false);details.setFocusable(true);panel.addView(details);}
        List<Button> choices=new ArrayList<>();
        for(int i=0;i<page.rows().size();i++){
            CatalogBrowser.Row row=page.rows().get(i);final int index=i;
            if(row.target()!=null){Button choice=button(row.label(),()->openCatalog(row.target(),index));panel.addView(choice);choices.add(choice);}
            else if(row.play()!=null){Button choice=button("Play · "+row.label(),()->startPlayback(row.play(),index));panel.addView(choice);choices.add(choice);}
            else{panel.addView(text(row.label()+" — details action unavailable",17));choices.add(null);}
            if(row.target()!=null&&row.play()!=null)panel.addView(button("Play · "+row.label(),()->startPlayback(row.play(),index)));
            if(!row.description().isEmpty())panel.addView(text(row.description(),14));
        }
        if(page.rows().isEmpty()&&page.play()==null&&page.description().isEmpty())panel.addView(text("No titles were returned on this page.",15));
        if(page.structure().optInt("bounded_rows_or_depth")>0)panel.addView(text("This response is larger than the current display limit; some rows were omitted.",15));
        if(!page.pagination().isEmpty())panel.addView(text(page.pagination(),15));
        if(page.next()!=null){final int index=choices.size();Button next=button("Next page",()->openCatalog(page.next(),index));panel.addView(next);choices.add(next);}
        Button back=button("Back",this::backFromBrowser);panel.addView(back);
        panel.addView(button("Genres",this::loadGenres));
        panel.addView(button("Choose profile",this::loadProfiles));
        cancel=button("Cancel current operation",this::cancelContentOperation);panel.addView(cancel);
        reports=button("Diagnostic report",this::showReport);panel.addView(reports);
        primary=back;for(Button candidate:choices)if(candidate!=null){primary=candidate;break;}if(play!=null)primary=play;
        View focus=restoreFocus>=0&&restoreFocus<choices.size()?choices.get(restoreFocus):null;
        if(focus==null)focus=play==null&&page.rows().isEmpty()&&details!=null?details:primary;
        final View target=focus;final ScrollView scroll=rootScroll;
        target.requestFocus();
        if(restoreFocus>=0)scroll.post(()->{if(rootScroll==scroll){target.requestFocus();scroll.scrollTo(0,restoreScroll);}});
        log.event("catalog_page_displayed","catalog_ui","success",null,Diagnostics.obj("row_count",page.rows().size(),"next_page",page.next()!=null,"history_depth",browserHistory.size(),"restored_position",restoreFocus>=0));
    }
    private void backFromBrowser(){
        if(busy){cancelContentOperation();return;}
        if(!browserHistory.isEmpty()){BrowserPosition previous=browserHistory.removeLast();showBrowser(previous.page(),previous.focus(),previous.scroll());}
        else if(currentProfiles!=null)showProfileHome(currentProfiles);else showAccount(currentAccount);
    }
    private void startPlayback(CatalogBrowser.PlayRef selected,int focus){
        if(busy||currentProfiles==null)return;
        String profileId=currentProfiles.activeId();BrowserPosition saved=new BrowserPosition(browserPage,focus,rootScroll.getScrollY());
        run("playback_prepare",op->auth.playback(profileId,selected,PlaybackController.secureDevice(log,op),op),plan->{
            try{
                playbackReturn=saved;
                playbackController=new PlaybackController(this,plan,log,()->stopPlayback("user_back",true),this::showReport,()->{
                    stopPlayback("user_retry",true);startPlayback(selected,focus);
                });
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setContentView(playbackController.view);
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
        if(restore&&!destroyed&&previous!=null&&previous.page()!=null)showBrowser(previous.page(),previous.focus(),previous.scroll());
    }
    private void cancelContentOperation(){
        if(active==null){status.setText("No operation is running.");return;}
        Diagnostics.Operation stopped=active;stopped.cancel();stopped.finish(log,"cancel",Diagnostics.obj("user_requested",true));active=null;setBusy(false);
        status.setText("Operation canceled. Retry when ready.");
    }
    private void handleBack(){
        if(playbackController!=null){stopPlayback("user_back",true);return;}
        if(postLoginScreen){if(busy)cancelContentOperation();else if(browserPage!=null)backFromBrowser();else if(currentProfiles!=null)showAccount(currentAccount);else finish();}
        else if(busy||activationCode!=null)cancelAttempt();else finish();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(android.os.Build.VERSION.SDK_INT<33&&event.getKeyCode()==KeyEvent.KEYCODE_BACK){
            if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())handleBack();return true;
        }
        return super.dispatchKeyEvent(event);
    }
    private void showReport(){
        log.event("report_opened","diagnostics","success",null,Diagnostics.obj());
        TextView view=text(log.report(),12);view.setTextIsSelectable(true);view.setPadding(dp(16),dp(12),dp(16),dp(12));
        ScrollView scroll=new ScrollView(this);scroll.addView(view);
        new AlertDialog.Builder(this).setTitle("Complete diagnostic report").setView(scroll).setPositiveButton("Save / share",(d,w)->shareReport()).setNegativeButton("Close",null).show();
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
    @Override protected void onStop(){if(playbackController!=null)stopPlayback("background",true);super.onStop();}
    @Override protected void onDestroy(){destroyed=true;stopPlayback("activity_destroyed",false);if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("activity_destroyed",true));}clearActivationDisplay();auth.invalidate();if(email!=null)email.setText("");if(code!=null)code.setText("");pendingEmail=null;executor.shutdownNow();super.onDestroy();}
}
