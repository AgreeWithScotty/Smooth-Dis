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

/** Deliberately plain login milestone. The user is designing the final app UI. */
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
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        log=new Diagnostics(this);store=new SessionStore(this);auth=new DisneyAuth(log,store);
        showForm();
        if(store.exists())run("session_restore",op->auth.restore(op),this::showAccount);
        else prepare();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size){TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(Color.rgb(235,242,244));view.setPadding(0,dp(6),0,dp(8));return view;}
    private void root(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(16,24,32));
        LinearLayout outer=new LinearLayout(this);outer.setOrientation(LinearLayout.VERTICAL);outer.setGravity(Gravity.CENTER);
        outer.setPadding(dp(36),dp(24),dp(36),dp(24));
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        outer.addView(panel,new LinearLayout.LayoutParams(Math.min(dp(640),getResources().getDisplayMetrics().widthPixels-dp(72)),LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.addView(outer);setContentView(scroll);
        panel.addView(text("Disney+ / Hulu",28));
    }
    private Button button(String value,Runnable action){Button button=new Button(this);button.setText(value);button.setAllCaps(false);button.setMinHeight(dp(46));button.setOnClickListener(v->action.run());return button;}
    private EditText field(String hint,int type){
        EditText view=new EditText(this);view.setHint(hint);view.setTextColor(Color.WHITE);view.setHintTextColor(Color.LTGRAY);view.setSingleLine(true);
        view.setInputType(type);view.setSaveEnabled(false);view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        view.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);view.setMinHeight(dp(48));return view;
    }
    private void showForm(){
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
        code.setText("");hideKeyboard();run("verify_login",op->auth.confirmCode(passcode,op),account->{pendingEmail=null;showAccount(account);});
    }
    private void pair(){
        if(busy)return;hideKeyboard();auth.invalidate();pendingEmail=null;codeRequested=false;email.setText("");code.setText("");
        run("device_pairing",op->auth.pairDevice(op,(value,expires)->runOnUiThread(()->{
            if(!destroyed&&active==op&&!op.cancelled)showActivation(value,expires,op);
        })),this::showAccount);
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
    private void setBusy(boolean value){busy=value;if(primary!=null)primary.setEnabled(!value);if(resend!=null)resend.setEnabled(!value);if(otherDevice!=null)otherDevice.setEnabled(!value);if(restoreRetry!=null)restoreRetry.setEnabled(!value);if(email!=null)email.setEnabled(!value&&!codeRequested);if(code!=null)code.setEnabled(!value);}
    private interface Job<T>{T call(Diagnostics.Operation operation)throws Exception;}
    private interface Done<T>{void accept(T value);}
    private <T> void run(String kind,Job<T> task,Done<T> done){
        if(busy)return;Diagnostics.Operation op=new Diagnostics.Operation(kind);active=op;setBusy(true);
        if(accountHeading!=null&&kind.equals("session_restore"))accountHeading.setText("Checking saved sign-in…");
        status.setText(switch(kind){case "request_code"->"Requesting a sign-in code…";case "verify_login"->"Verifying with Disney…";case "session_restore"->"Checking saved sign-in with Disney…";default->"Connecting to Disney…";});
        log.event("operation_started",kind,"started",op,Diagnostics.obj());
        executor.execute(()->{
            try{T value=task.call(op);op.check();op.finish(log,"success",Diagnostics.obj("account_verified",auth.verified()));
                runOnUiThread(()->{if(destroyed||active!=op)return;active=null;clearActivationDisplay();setBusy(false);done.accept(value);});
            }catch(Exception error){op.finish(log,op.cancelled?"cancel":"failure",Diagnostics.obj("exception",Diagnostics.exception(error)));
                runOnUiThread(()->{if(destroyed||active!=op)return;active=null;clearActivationDisplay();setBusy(false);if(accountHeading!=null)accountHeading.setText("Sign-in needs verification");status.setText(errorMessage(error,op));if(codeRequested)code.requestFocus();else primary.requestFocus();});}
        });
    }
    private String errorMessage(Exception error,Diagnostics.Operation op){
        if(op.cancelled)return "Sign-in canceled.";
        if(op.kind.equals("sign_out"))return "Saved sign-in could not be removed from this TV. Save the diagnostic report before retrying.";
        if(error instanceof DisneyAuth.Failure f){
            log.event("login_failure",f.stage,"failure",op,Diagnostics.obj("reason",f.reason,"http_status",f.status));
            if(f.status==429)return "Disney is limiting requests. Wait before trying again. The diagnostic report has the details.";
            if(f.reason.equals("resend_cooldown"))return "Please wait one minute before requesting another code.";
            if(f.reason.equals("additional_security_action"))return "Disney requires another account security step. Complete it on Disney+ before retrying.";
            if(f.reason.equals("activation_code_expired"))return "This TV code expired. Select Get a new TV code and try again.";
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
        email.setText("");code.setText("");root();otherDevice=null;resend=null;restoreRetry=null;accountHeading=text("MyDisney sign-in verified",23);panel.addView(accountHeading);
        status=text("Disney confirmed the account. Content access will be checked when browsing is implemented.",17);panel.addView(status);
        if(!account.supportedLocation())panel.addView(text("Disney reported that this session is outside a supported location.",16));
        panel.addView(text("Login test complete. Catalog browsing and playback are not part of this build.",15));
        primary=button("Check sign-in again",()->run("session_restore",op->auth.restore(op),this::showAccount));panel.addView(primary);
        panel.addView(button("Sign out on this TV",()->{
            if(busy)return;
            run("sign_out",op->{auth.signOut(op);return null;},ignored->{pendingEmail=null;codeRequested=false;showForm();prepare();});
        }));
        panel.addView(button("Diagnostic report",this::showReport));primary.requestFocus();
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
    @Override protected void onDestroy(){destroyed=true;if(active!=null){active.cancel();active.finish(log,"cancel",Diagnostics.obj("activity_destroyed",true));}clearActivationDisplay();auth.invalidate();if(email!=null)email.setText("");if(code!=null)code.setText("");pendingEmail=null;executor.shutdownNow();super.onDestroy();}
}
