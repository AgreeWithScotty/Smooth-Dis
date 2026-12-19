package com.scotty.disneyhulutv;

import android.os.Build;
import android.os.SystemClock;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import okhttp3.Call;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.MediaType;
import okhttp3.Response;

/** Original Android implementation of the inspected TV authentication wire contract. */
final class DisneyAuth {
    // Published client configuration identifiers, not account credentials.
    private static final String CONFIG="https://client-sdk-configs.bamgrid.com/bam-sdk/v7.0/disney-svod-3d9324fc/android/v19.0.0/google/tv/prod.json";
    private static final String CLIENT="disney-svod-3d9324fc";
    private static final String CLIENT_KEY="ZGlzbmV5JmFuZHJvaWQmMS4wLjA.bkeb0m230uUhv8qrAXuNu39tbE_mD5EEhM_NAcohjyA";
    private static final String REGISTER="mutation ($registerDevice: RegisterDeviceInput!) { registerDevice(registerDevice: $registerDevice) { __typename } }";
    private static final String REQUEST_OTP="mutation requestOtp($input: RequestOtpInput!) { requestOtp(requestOtp: $input) { accepted } }";
    private static final String AUTHENTICATE="mutation authenticateWithOtp($input: AuthenticateWithOtpInput!) { authenticateWithOtp(authenticateWithOtp: $input) { actionGrant securityAction } }";
    private static final String ACTION_GRANT="mutation loginWithActionGrant($input: LoginWithActionGrantInput!) { loginWithActionGrant(login: $input) { account { id } activeSession { isSubscriber inSupportedLocation entitlements } } }";
    private static final String REFRESH="mutation refreshToken($input: RefreshTokenInput!) { refreshToken(refreshToken: $input) { activeSession { sessionId } } }";
    private static final String VERIFY="query LoginSessionCheck { me { account { id } activeSession { isSubscriber inSupportedLocation entitlements } } }";
    private static final String LICENSE_PLATE="mutation requestLicensePlate { requestLicensePlate { __typename licensePlate expirationTime expiresInSeconds } }";
    private static final String PROFILE_FIELDS="account { id activeProfile { id } profiles { id name attributes { avatar { id } languagePreferences { appLanguage } kidsModeEnabled parentalControls { isPinProtected kidProofExitEnabled } } } } activeSession { sessionId isSubscriber inSupportedLocation entitlements location { countryCode } preferredMaturityRating { impliedMaturityRating } }";
    private static final String PROFILES="query AppProfiles { me { "+PROFILE_FIELDS+" } }";
    private static final String SWITCH_PROFILE="mutation switchProfile($input: SwitchProfileInput!) { switchProfile(switchProfile: $input) { account { activeProfile { id } } } }";
    final Diagnostics log;
    final SessionStore store;
    private JSONObject config;
    private String deviceToken;
    private String deviceRefresh,deviceSession,deviceRegion;
    private volatile String registrationRegion;
    private long deviceExpires;
    private long requestedAt;
    private String pendingEmail;
    private long epoch;
    private boolean verified;
    private long verifiedAt;
    private long progressRetryAt;
    private String verifiedSessionId;
    private final CatalogMemoryCache catalogCache;
    private DisneyAuth readOnlySource;private long readOnlyEpoch,readOnlyUntil;private String readOnlyAccess;private Profiles readOnlyProfiles;
    private static final class NavigationState {String scope="";boolean loaded;final LinkedHashMap<String,String> pages=new LinkedHashMap<>(16,.75f,true);}
    private NavigationState navigation=new NavigationState();
    private final LinkedHashMap<String,String> progressReferences=new LinkedHashMap<>();
    private final Map<String,JSONObject> cloudProgress=new HashMap<>();
    private final Map<String,Long> cloudProgressUntil=new HashMap<>();
    private final LinkedHashMap<String,List<CatalogBrowser.Row>> inlinePreviews=new LinkedHashMap<>();
    private volatile String catalogScope="";
    private long profileCheckpointUntil;
    record Account(boolean subscriber,boolean supportedLocation,int entitlements){}
    record Profile(String id,String name,boolean pinProtected,boolean kidsMode,boolean exitProtected,String avatarId){}
    private String avatarRegion="",avatarLanguage="",avatarMaturity="";
    record Profiles(List<Profile> items,String activeId){
        Profile active(){for(Profile p:items)if(p.id().equals(activeId))return p;return null;}
    }
    static final class Failure extends IOException {
        final String stage,reason;final int status;
        Failure(String stage,String reason,int status){super("Disney sign-in could not complete "+stage);this.stage=stage;this.reason=reason;this.status=status;}
    }
    DisneyAuth(Diagnostics log,SessionStore store,android.content.Context context){this(log,store,new CatalogMemoryCache(context,log));}
    private DisneyAuth(Diagnostics log,SessionStore store,CatalogMemoryCache cache){this.log=log;this.store=store;catalogCache=cache;}
    DisneyAuth catalogSnapshot(String selectedId,Diagnostics.Operation op)throws Exception{
        op.checkNavigation();if(readOnlySource!=null)throw new IllegalStateException("Nested catalog snapshot");scopeCatalog(selectedId,op);configuration(op);
        DisneyAuth copy=new DisneyAuth(log,store,catalogCache);copy.readOnlySource=this;copy.readOnlyEpoch=generation();copy.readOnlyUntil=SystemClock.elapsedRealtime()+30000;copy.readOnlyProfiles=profileCheckpoint;copy.readOnlyAccess=requiredText(store.read(),"accessToken","catalog_snapshot");copy.config=config;copy.avatarRegion=avatarRegion;copy.avatarLanguage=avatarLanguage;copy.avatarMaturity=avatarMaturity;copy.catalogScope=catalogScope;copy.navigation=navigation;
        log.event("catalog_read_snapshot","catalog_warm","success",op,Diagnostics.obj("server_verified",true,"read_only",true,"valid_ms",30000,"token_rotation_allowed",false,"private_values_omitted",true));return copy;
    }
    void revalidating(boolean value){catalogCache.revalidating(value);}
    synchronized boolean snapshotCurrent(DisneyAuth copy){return copy.readOnlySource==this&&copy.readOnlyEpoch==epoch&&copy.catalogScope.equals(catalogScope)&&SystemClock.elapsedRealtime()<copy.readOnlyUntil;}
    void progressSaved(){catalogCache.edited("continue");}
    private String catalogAccess(Diagnostics.Operation op)throws Exception{if(readOnlySource==null)return requiredText(store.read(),"accessToken","catalog_access");profiles(op);return readOnlyAccess;}
    void acceptCatalogMetadata(DisneyAuth copy,Diagnostics.Operation op)throws Exception{op.checkNavigation();if(copy.readOnlySource!=this||copy.readOnlyEpoch!=generation()||!copy.catalogScope.equals(catalogScope))throw new InterruptedIOException("Replaced catalog snapshot");progressReferences.putAll(copy.progressReferences);inlinePreviews.putAll(copy.inlinePreviews);while(progressReferences.size()>3000)progressReferences.remove(progressReferences.keySet().iterator().next());while(inlinePreviews.size()>32||inlinePreviews.values().stream().mapToInt(List::size).sum()>5000)inlinePreviews.remove(inlinePreviews.keySet().iterator().next());}
    synchronized boolean verified(){return verified;}
    synchronized void invalidate(){epoch++;deviceToken=null;deviceRefresh=null;deviceSession=null;deviceRegion=null;pendingEmail=null;verified=false;verifiedSessionId=null;profileCheckpoint=null;catalogCache.clear();progressReferences.clear();cloudProgress.clear();cloudProgressUntil.clear();inlinePreviews.clear();catalogScope="";}
    synchronized long generation(){return epoch;}
    synchronized void check(long expected,Diagnostics.Operation op)throws IOException{op.check();if(expected!=epoch)throw new InterruptedIOException("Replaced attempt");if(readOnlySource!=null){readOnlySource.check(readOnlyEpoch,op);if(!catalogScope.equals(readOnlySource.catalogScope))throw new InterruptedIOException("Replaced catalog context");}}
    private static boolean catalogReadPath(URI uri){
        String path=uri.getPath();
        if(path.matches("/explore/v1\\.10/(?:deeplink|globalNav|search|(?:page|season)/[A-Za-z0-9_-]{1,200})"))return true;
        if(!uri.getRawPath().matches("/explore/v1\\.10/(?:set|searchSet)/(?:[A-Za-z0-9_.~!()*'-]|%[A-Fa-f0-9]{2}){1,12288}"))return false;
        String prefix=uri.getRawPath().startsWith("/explore/v1.10/set/")?"/explore/v1.10/set/":"/explore/v1.10/searchSet/";
        String segment=path.substring(prefix.length());
        return !segment.equals(".")&&!segment.equals("..")&&segment.length()<=4096&&!segment.contains("/")&&!segment.contains("\\")&&segment.chars().allMatch(c->c>=33&&c<=126);
    }
    private static boolean validRoute(String address,boolean configOnly){
        try{URI u=new URI(address);if(!"https".equals(u.getScheme())||u.getRawUserInfo()!=null||u.getRawFragment()!=null||(u.getPort()!=-1&&u.getPort()!=443))return false;
            if(configOnly)return CONFIG.equals(address)||("disney.api.edge.bamgrid.com".equals(u.getHost())&&u.getPath().equals("/avatar/v1.9/batch"))||("disney.api.edge.bamgrid.com".equals(u.getHost())&&catalogReadPath(u));
            if(u.getRawQuery()!=null)return false;
            if("disney.playback.edge.bamgrid.com".equals(u.getHost()))return u.getPath().matches("/v7/playback/ctr-(?:high|regular)");
            if("disney.api.edge.bamgrid.com".equals(u.getHost()))return Set.of("/graph/v1/device/graphql","/v1/public/graphql","/token","/explore/v1.10/userState","/telemetry").contains(u.getPath());
            return "disney.connections.edge.bamgrid.com".equals(u.getHost())&&u.getPath().matches("/[a-f0-9]{6}/connection-pairing");
        }catch(Exception error){return false;}
    }
    private JSONObject request(String address,JSONObject payload,String authorization,String stage,Diagnostics.Operation op)throws Exception{
        return requestBytes(address,payload==null?null:payload.toString().getBytes(StandardCharsets.UTF_8),"application/json",authorization,stage,op);
    }
    static String userAgent(){return "BAMSDK/v19.0.0 ("+CLIENT+" "+BuildConfig.VERSION_NAME+"; v7.0/v19.0.0; android; tv)";}
    private JSONObject requestBytes(String address,byte[] payload,String contentType,String authorization,String stage,Diagnostics.Operation op)throws Exception{
        if(!validRoute(address,payload==null)){log.event("http_route_rejected",stage,"failure",op,Diagnostics.obj("attempt_id",UUID.randomUUID().toString(),"route",Diagnostics.route(address),"method",payload==null?"GET":"POST","http_status",0,"request_sent",false,"reason","outside_declared_endpoint_path"));throw new Failure(stage,"untrusted_endpoint",0);}
        op.check();String attempt=UUID.randomUUID().toString();long started=SystemClock.elapsedRealtime();int status=0;
        Request.Builder c=new Request.Builder().url(address);Response response=null;Runnable cancellation=null;
        try{
            c.header("User-Agent",userAgent());
            c.header("X-Application-Version",BuildConfig.VERSION_NAME);
            c.header("Accept",stage.equals("playback_media")?"application/vnd.media-service+json":"application/json");
            if(stage.equals("playback_media")){c.header("X-DSS-Feature-Filtering","true");String edge=configuration(op).getJSONObject("commonHeaders").getString("X-DSS-Edge-Accept");if(!"vnd.dss.edge+json; version=2".equals(edge))throw new Failure(stage,"unexpected_edge_protocol",0);c.header("X-DSS-Edge-Accept",edge);}
            c.header("X-BAMSDK-Platform-Id","android-tv");c.header("X-BAMSDK-Platform","android/google/tv");
            c.header("X-BAMSDK-Client-Id",CLIENT);c.header("X-BAMSDK-Version","19.0.0");
            c.header("X-BAMSDK-Transaction-Id",attempt);
            if(stage.equals("playback_progress")){
                c.header("x-bamtech-event-transport-timestamp",String.valueOf(System.currentTimeMillis()));
                // Published 0.20.33 client contract; telemetry does not return media.
                String providerVersion="26.6.0+rc5-2026.04.21.0";
                c.header("X-Application-Version",providerVersion);c.header("User-Agent","BAMSDK/v19.0.0 ("+CLIENT+" "+providerVersion+"; v7.0/v19.0.0; android; tv)");c.header("Accept","*/*");
            }
            if(authorization!=null)c.header("Authorization",authorization);
            if(payload!=null){c.post(RequestBody.create(payload,MediaType.get(contentType)));
                if(stage.endsWith("refresh"))c.header("X-Disney-Identity-Operation","refreshToken");}
            Call call=ProviderHttp.API.newCall(ProviderHttp.traced(c.build(),log,op,stage,attempt));cancellation=call::cancel;op.onCancel(cancellation);
            boolean safeRead=payload==null&&stage.startsWith("catalog_")||stage.equals("catalog_user_state")||stage.equals("playback_media")||stage.equals("profiles")&&(op.kind.startsWith("catalog_")||op.kind.equals("playback_prepare"));
            if(safeRead){op.onNavigationCancel(cancellation);op.checkNavigation();}op.check();response=call.execute();status=response.code();
            if(status==401)synchronized(this){verified=false;}
            if(stage.equals("device_registration"))registrationRegion=response.header("x-bamtech-region");
            if(status>=300&&status<400){log.event("redirect_rejected",stage,"failure",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"route",Diagnostics.route(address),"redirect",Diagnostics.route(response.header("Location"))));throw new Failure(stage,"unexpected_redirect",status);}
            ByteArrayOutputStream output=new ByteArrayOutputStream();InputStream stream=response.body()==null?null:response.body().byteStream();
            int limit=stage.startsWith("catalog_")?8*1024*1024:2*1024*1024;
            if(stream!=null)try(InputStream input=stream){byte[] buffer=new byte[8192];int read;while((read=input.read(buffer))!=-1){op.check();if(output.size()+read>limit)throw new Failure(stage,"response_too_large",status);output.write(buffer,0,read);}}
            String responseType=response.header("Content-Type","").split(";",2)[0];
            if(stage.equals("playback_progress")&&status>=200&&status<300){
                boolean rejected=false;String shape="empty";
                if(output.size()>0)try{Object ack=new JSONTokener(output.toString(StandardCharsets.UTF_8.name())).nextValue();shape=ack instanceof JSONObject?"object":ack instanceof JSONArray?"array":"scalar";if(ack instanceof JSONObject obj)rejected=(obj.has("error")&&!obj.isNull("error"))||(obj.optJSONArray("errors")!=null&&obj.optJSONArray("errors").length()>0);if(ack instanceof JSONArray array)for(int i=0;i<array.length();i++){JSONObject obj=array.optJSONObject(i);if(obj!=null&&obj.has("error")&&!obj.isNull("error"))rejected=true;}}catch(JSONException ignored){shape="non_json_success";}
                log.event("playback_progress_http",stage,rejected?"failure":"success",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"route",Diagnostics.route(address),"elapsed_ms",SystemClock.elapsedRealtime()-started,"ack_shape",shape,"response_bytes",output.size(),"accepted",!rejected,"private_payload_omitted",true));
                if(rejected)throw new Failure(stage,"provider_rejected_progress",status);return Diagnostics.obj("accepted",true);
            }
            JSONObject data;
            try{data=new JSONObject(output.toString(StandardCharsets.UTF_8.name()));}
            catch(JSONException error){log.event("response_structure",stage,"failure",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"content_type",responseType,"bytes",output.size(),"json_object",false));throw new Failure(stage,"non_json_response",status);}
            JSONArray errors=data.optJSONArray("errors");boolean apiFailure=(errors!=null&&errors.length()>0)||(data.has("error")&&!data.isNull("error"))||data.optInt("status",0)>=400;
            JSONArray codes=new JSONArray(),summaries=new JSONArray();
            if(errors!=null)for(int i=0;i<Math.min(errors.length(),8);i++){
                JSONObject error=errors.optJSONObject(i);if(error==null)continue;
                JSONObject extension=error.optJSONObject("extensions");String code=extension==null?error.optString("code"):extension.optString("code");
                codes.put(safeCode(code));
                JSONArray positions=new JSONArray();JSONArray locations=error.optJSONArray("locations");
                if(locations!=null)for(int j=0;j<Math.min(4,locations.length());j++){
                    JSONObject at=locations.optJSONObject(j);if(at!=null)positions.put(Diagnostics.obj("line",at.optInt("line"),"column",at.optInt("column")));
                }
                String message=error.optString("message",error.optString("description"));
                String category="unclassified";String lower=message.toLowerCase(Locale.ROOT);
                if(lower.contains("expired"))category="expired";
                else if(lower.contains("otp")||lower.contains("passcode"))category="verification_code";
                else if(lower.contains("too many")||lower.contains("throttl"))category="rate_limited";
                else if(lower.contains("query")||lower.contains("variable")||lower.contains("field"))category=stage.equals("playback_media")?"request_validation":"graphql_validation";
                else if(lower.contains("location")||lower.contains("country")||lower.contains("region"))category="region";
                else if(lower.contains("unauthoriz")||lower.contains("forbidden"))category="authorization";
                List<String> protocolTerms=new ArrayList<>();if(stage.equals("playback_media"))for(String term:List.of("playbackId","attributes","codecs","video","supportsMultiCodecMaster","protocol","frameRates","assetInsertionStrategy","playbackInitializationContext","resolution","required","missing","invalid","unknown","unsupported","deserialize","unrecognized","SGAI","ONLINE","h264","header","query","Accept","Authorization","Content-Type","Bearer","X-BAMSDK-Platform","X-BAMSDK-Version","X-BAMSDK-Client","parameter","token","version","platform","client","configuration","field","operation"))if(lower.contains(term.toLowerCase(Locale.ROOT)))protocolTerms.add(term);
                boolean publicHeaderMessage=stage.equals("playback_media")&&lower.contains("header")&&lower.contains("version")&&!lower.contains("authorization")&&!lower.contains("cookie")&&!lower.contains("token")&&message.matches("[A-Za-z '\".,:;()_-]{1,180}")&&!message.matches(".*[A-Za-z]{24,}.*");
                if(stage.startsWith("catalog_"))for(String term:List.of("setId","contentSetId","pageId","containerId","collectionId","refId","refIdType","UUID","cursor","pagination","limit","offset","required","missing","invalid","format","filter","parameter","supported","type","pipe","string","identifier","context"))if(lower.contains(term.toLowerCase(Locale.ROOT)))protocolTerms.add(term);
                summaries.put(Diagnostics.obj("code",safeCode(code),"category",category,"message_length",message.length(),"protocol_terms",new JSONArray(protocolTerms),"public_header_validation",publicHeaderMessage?message:null,"source_locations",positions,"raw_message_omitted",!publicHeaderMessage));
            }
            if(data.has("error"))codes.put(safeCode(data.optString("error_code",data.optString("error"))));
            JSONObject facts=Diagnostics.obj("attempt_id",attempt,"route",Diagnostics.route(address),"http_status",status,"content_type",responseType,
                "elapsed_ms",SystemClock.elapsedRealtime()-started,"bytes",output.size(),"json_object",true,
                "has_data",data.has("data"),"has_sdk_extension",data.optJSONObject("extensions")!=null&&data.optJSONObject("extensions").has("sdk"),
                "server_error_count",errors==null?0:errors.length(),"server_error_codes",codes,"server_error_structure",summaries,
                "provider_sdk_config","7.0/android/19.0.0/google/tv","protocol_client",CLIENT);
            log.event("http_response",stage,status>=200&&status<300&&!apiFailure?"success":"failure",op,facts);
            if(status<200||status>=300||apiFailure)throw new Failure(stage,codes.length()>0?codes.optString(0):"http_error",status);
            return data;
        }catch(Exception error){log.event("request_exception",stage,op.cancelled||op.navigationAbandoned?"cancel":"failure",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"route",Diagnostics.route(address),"elapsed_ms",SystemClock.elapsedRealtime()-started,"exception",Diagnostics.exception(error)));throw error;}
        finally{if(response!=null)response.close();if(cancellation!=null){op.removeCancel(cancellation);op.removeNavigationCancel(cancellation);}}
    }
    static String safeCode(String code){
        if(code==null||code.isEmpty())return "unspecified";
        // Structured provider error identifiers contain no token values or IDs.
        if(code.matches("[A-Za-z][A-Za-z_.-]{2,90}"))return code;
        if(code.matches("(?:idp\\.error\\.|account\\.|identity\\.|otp\\.|token\\.|device\\.|auth\\.|graphql\\.)[a-zA-Z.-]{1,90}")||Set.of("invalid_grant","invalid_token","unauthorized","forbidden","not-entitled","InvalidRequest","invalid-request","invalid-input","invalid-argument","invalid-playback-id","invalid-otp","invalid-passcode","bad-credentials","throttled","TOO_MANY_REQUESTS").contains(code))return code;
        return "unrecognized_server_code";
    }
    private JSONObject configuration(Diagnostics.Operation op)throws Exception{
        if(config==null)config=request(CONFIG,null,null,"configuration",op);
        return config;
    }
    private String endpoint(String name,Diagnostics.Operation op)throws Exception{
        JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("orchestration").getJSONObject("client").getJSONObject("endpoints").getJSONObject(name);
        String address=spec.getString("href");if(!"POST".equals(spec.getString("method"))||!validRoute(address,false))throw new Failure("configuration","unsupported_endpoint_structure",0);return address;
    }
    private JSONObject graph(String endpointName,String name,String query,JSONObject variables,String token,String stage,Diagnostics.Operation op)throws Exception{
        return request(endpoint(endpointName,op),Diagnostics.obj("operationName",name,"query",query,"variables",variables),token,stage,op);
    }
    void prepare(Diagnostics.Operation op)throws Exception{
        op.check();long expected=generation();
        synchronized(this){if(deviceToken!=null&&SystemClock.elapsedRealtime()<deviceExpires)return;}
        JSONObject attributes=Diagnostics.obj("osDeviceIds",new JSONArray(),"manufacturer",Build.MANUFACTURER,"model",Build.MODEL,
            "operatingSystem","Android","operatingSystemVersion",Build.VERSION.RELEASE,"brand",Build.BRAND);
        JSONObject registration=Diagnostics.obj("applicationRuntime","android","attributes",attributes,"deviceFamily","android","deviceLanguage",Locale.getDefault().getLanguage(),"deviceProfile","tv","devicePlatformId","android-tv");
        JSONObject data=request(endpoint("registerDevice",op),Diagnostics.obj("query",REGISTER,"variables",Diagnostics.obj("registerDevice",registration)),"Bearer "+CLIENT_KEY,"device_registration",op);
        JSONObject sdk=data.getJSONObject("extensions").getJSONObject("sdk"),token=sdk.getJSONObject("token");String access=requiredText(token,"accessToken","device_registration");
        long duration=token.getLong("expiresIn");if(access.isEmpty()||duration<=0)throw new Failure("device_registration","missing_device_token",0);
        synchronized(this){check(expected,op);deviceToken=access;deviceRefresh=requiredText(token,"refreshToken","device_registration");deviceSession=requiredText(sdk.getJSONObject("session"),"sessionId","device_registration");deviceRegion=registrationRegion;deviceExpires=SystemClock.elapsedRealtime()+Math.max(0,duration-30)*1000;}
        log.event("device_ready","device_registration","success",op,Diagnostics.obj("anonymous_device_only",true,"account_verified",false,"token_lifetime_seconds",duration));
    }
    interface ActivationReady {void ready(String code,long expiresAt);}
    Account pairDevice(Diagnostics.Operation op,ActivationReady ready)throws Exception{
        long expected=generation();prepare(op);
        String access,actor,sessionId,region;
        synchronized(this){check(expected,op);access=deviceToken;actor=deviceRefresh;sessionId=deviceSession;region=deviceRegion;}
        JSONObject plate=graph("query","requestLicensePlate",LICENSE_PLATE,new JSONObject(),"Bearer "+access,"activation_code",op)
            .getJSONObject("data").getJSONObject("requestLicensePlate");
        String code=requiredText(plate,"licensePlate","activation_code");long seconds=plate.getLong("expiresInSeconds");
        if(code.isEmpty()||code.length()>32||seconds<1||seconds>86400)throw new Failure("activation_code","unexpected_activation_structure",0);
        long expires=SystemClock.elapsedRealtime()+seconds*1000;
        log.event("activation_code_issued","activation_code","success",op,Diagnostics.obj("code_present",true,"code_length",code.length(),"expires_in_seconds",seconds,"code_value_omitted",true,"account_verified",false));
        String pairingUrl=regionalEndpoint("connectionPairing","regionalEndpointMapping",region,false,op);
        JSONObject device=Diagnostics.obj("manufacturer",Build.MANUFACTURER,"model",Build.MODEL,"operatingSystem","Android v"+Build.VERSION.RELEASE,"operatingSystemVersion",Build.VERSION.RELEASE);
        JSONObject pairing=request(pairingUrl,Diagnostics.obj("algorithm","Felix","application",Diagnostics.obj("id",BuildConfig.APPLICATION_ID,"name","Disney Hulu Private TV","version",BuildConfig.VERSION_NAME),"device",device),"Bearer "+access,"pairing_setup",op);
        String socketUrl=regionalEndpoint("socket","pairedConnectionEndpointMapping",region,true,op);
        JSONObject received;
        try(PairingSocket socket=new PairingSocket(socketUrl,pairing,log,op)){
            socket.connect(pairing,sessionId);check(expected,op);
            if(SystemClock.elapsedRealtime()>=expires)throw new Failure("pairing_wait","activation_code_expired",0);
            ready.ready(code,expires);
            received=socket.awaitAccount(expires);
            check(expected,op);
        }
        String subject=requiredText(received,"refreshToken","pairing_exchange");
        if(subject.isEmpty())throw new Failure("pairing_exchange","missing_pairing_token",0);
        JSONObject tokenSpec=configuration(op).getJSONObject("services").getJSONObject("token").getJSONObject("client").getJSONObject("endpoints").getJSONObject("exchange");
        String exchangeUrl=tokenSpec.getString("href");
        if(!"POST".equals(tokenSpec.getString("method"))||!validRoute(exchangeUrl,false)||!"/token".equals(URI.create(exchangeUrl).getPath()))throw new Failure("configuration","unsupported_token_exchange",0);
        Map<String,String> form=new LinkedHashMap<>();form.put("grant_type","urn:ietf:params:oauth:grant-type:token-exchange");
        form.put("subject_token",subject);form.put("subject_token_type","urn:ietf:params:oauth:token-type:refresh_token");
        form.put("actor_token",actor);form.put("actor_token_type","urn:ietf:params:oauth:token-type:refresh_token");form.put("platform","android-tv");
        StringJoiner encoded=new StringJoiner("&");for(Map.Entry<String,String> entry:form.entrySet())encoded.add(URLEncoder.encode(entry.getKey(),"UTF-8")+"="+URLEncoder.encode(entry.getValue(),"UTF-8"));
        byte[] body=encoded.toString().getBytes(StandardCharsets.UTF_8);
        JSONObject exchanged;
        try{exchanged=requestBytes(exchangeUrl,body,"application/x-www-form-urlencoded","Bearer "+CLIENT_KEY,"pairing_exchange",op);}finally{Arrays.fill(body,(byte)0);form.clear();}
        JSONObject refreshed=graph("refreshToken","refreshToken",REFRESH,Diagnostics.obj("input",Diagnostics.obj("refreshToken",requiredText(exchanged,"refresh_token","pairing_exchange"))),"Bearer "+CLIENT_KEY,"pairing_account_refresh",op);
        JSONObject accountSession=session(refreshed);Account account=verify(accountSession.getString("accessToken"),op);
        synchronized(this){check(expected,op);store.write(accountSession);verified=true;pendingEmail=null;deviceToken=null;deviceRefresh=null;deviceSession=null;}
        log.event("verified_pairing_session_saved","session_storage","success",op,Diagnostics.obj("encrypted",true,"account_verified",true));return account;
    }
    private String regionalEndpoint(String service,String mapping,String region,boolean websocket,Diagnostics.Operation op)throws Exception{
        JSONObject client=configuration(op).getJSONObject("services").getJSONObject(service).getJSONObject("client");
        String name=client.getJSONObject("extras").getJSONObject(mapping).optString(region==null?"":region);
        if(name.isEmpty())throw new Failure("configuration","unrecognized_pairing_region",0);
        JSONObject spec=client.getJSONObject("endpoints").getJSONObject(name);String address=spec.getString("href");URI uri=new URI(address);
        boolean valid=websocket?"wss".equals(uri.getScheme())&&"disney.connections.edge.bamgrid.com".equals(uri.getHost())
            &&uri.getRawUserInfo()==null&&uri.getRawQuery()==null&&uri.getRawFragment()==null&&(uri.getPort()==-1||uri.getPort()==443)
            &&uri.getPath().matches("/[a-f0-9]{6}/paired-connection")&&"GET".equals(spec.getString("method"))
            :validRoute(address,false)&&"POST".equals(spec.getString("method"));
        if(!valid)throw new Failure("configuration","untrusted_pairing_endpoint",0);
        log.event("pairing_route_selected","configuration","success",op,Diagnostics.obj("service",service,"route",Diagnostics.route(address),"from_provider_region_mapping",true));return address;
    }
    void sendCode(String email,Diagnostics.Operation op)throws Exception{
        long expected=generation();
        synchronized(this){if(SystemClock.elapsedRealtime()-requestedAt<60000&&requestedAt!=0)throw new Failure("request_code","resend_cooldown",0);}
        prepare(op);String token; synchronized(this){token=deviceToken;}
        JSONObject data=graph("query","requestOtp",REQUEST_OTP,Diagnostics.obj("input",Diagnostics.obj("email",email,"reason","Login")),"Bearer "+token,"request_code",op);
        if(!data.getJSONObject("data").getJSONObject("requestOtp").getBoolean("accepted"))throw new Failure("request_code","code_request_not_accepted",0);
        synchronized(this){check(expected,op);pendingEmail=email;requestedAt=SystemClock.elapsedRealtime();}
        log.event("code_requested","request_code","success",op,Diagnostics.obj("accepted",true,"email_omitted",true));
    }
    Account confirmCode(String code,Diagnostics.Operation op)throws Exception{
        long expected=generation();String email,token;
        synchronized(this){email=pendingEmail;token=deviceToken;}
        if(email==null||token==null)throw new Failure("verify_code","request_new_code",0);
        JSONObject authenticated=graph("query","authenticateWithOtp",AUTHENTICATE,Diagnostics.obj("input",Diagnostics.obj("email",email,"passcode",code)),"Bearer "+token,"verify_code",op);
        JSONObject action=authenticated.getJSONObject("data").getJSONObject("authenticateWithOtp");
        String grant=action.isNull("actionGrant")?"":action.optString("actionGrant");
        if(grant.isEmpty())throw new Failure("verify_code",action.isNull("securityAction")?"missing_action_grant":"additional_security_action",0);
        JSONObject login=graph("query","loginWithActionGrant",ACTION_GRANT,Diagnostics.obj("input",Diagnostics.obj("actionGrant",grant)),"Bearer "+token,"account_login",op);
        JSONObject session=session(login);Account account=verify(session.getString("accessToken"),op);
        synchronized(this){check(expected,op);store.write(session);verified=true;pendingEmail=null;deviceToken=null;}
        log.event("verified_session_saved","session_storage","success",op,Diagnostics.obj("encrypted",true,"account_verified",true));return account;
    }
    Account restore(Diagnostics.Operation op)throws Exception{
        long expected=generation();synchronized(this){verified=false;profileCheckpointOperation=null;profileCheckpoint=null;}JSONObject saved=store.read();if(saved==null)throw new Failure("session_restore","no_saved_session",0);
        JSONObject refreshed=graph("refreshToken","refreshToken",REFRESH,Diagnostics.obj("input",Diagnostics.obj("refreshToken",saved.getString("refreshToken"))),"Bearer "+CLIENT_KEY,"session_refresh",op);
        JSONObject session=session(refreshed);
        // Preserve server rotation for the previously verified account even if the next request loses connectivity.
        synchronized(this){check(expected,op);store.write(session);}
        log.event("rotated_session_saved","session_storage","success",op,Diagnostics.obj("encrypted",true,"account_reverification_pending",true));
        Account account=verify(session.getString("accessToken"),op);
        synchronized(this){check(expected,op);verified=true;verifiedAt=SystemClock.elapsedRealtime();}
        log.event("verified_session_restored","session_restore","success",op,Diagnostics.obj("account_verified",true));return account;
    }
    private JSONObject session(JSONObject response)throws Exception{
        JSONObject token=response.getJSONObject("extensions").getJSONObject("sdk").getJSONObject("token");
        String access=requiredText(token,"accessToken","account_login"),refresh=requiredText(token,"refreshToken","account_login");
        if(access.isEmpty()||refresh.isEmpty())throw new Failure("account_login","missing_session_token",0);
        return Diagnostics.obj("accessToken",access,"refreshToken",refresh);
    }
    private static String requiredText(JSONObject object,String key,String stage)throws Failure{
        Object value=object.opt(key);
        if(!(value instanceof String text)||text.trim().isEmpty()||text.equals("null"))throw new Failure(stage,"missing_or_invalid_"+key,0);
        return (String)value;
    }
    private Account verify(String access,Diagnostics.Operation op)throws Exception{
        JSONObject data=graph("query","LoginSessionCheck",VERIFY,new JSONObject(),"Bearer "+access,"session_verify",op);
        JSONObject me=data.getJSONObject("data").getJSONObject("me");
        JSONObject account=me.optJSONObject("account"),session=me.optJSONObject("activeSession");
        if(account==null||account.isNull("id")||!(account.opt("id") instanceof String)||account.optString("id").isEmpty()||session==null)throw new Failure("session_verify","account_not_verified",0);
        JSONArray entitlements=session.optJSONArray("entitlements");
        Account result=new Account(session.getBoolean("isSubscriber"),session.getBoolean("inSupportedLocation"),entitlements==null?0:entitlements.length());
        log.event("account_verified","session_verify","success",op,Diagnostics.obj("account_present",true,"subscriber",result.subscriber(),"supported_location",result.supportedLocation(),"entitlement_count",result.entitlements(),"account_identifiers_omitted",true));return result;
    }
    private Diagnostics.Operation profileCheckpointOperation;
    private Profiles profileCheckpoint;
    private long profileCheckpointEpoch;
    Profiles profiles(Diagnostics.Operation op)throws Exception{
        if(readOnlySource!=null){op.checkNavigation();check(generation(),op);if(SystemClock.elapsedRealtime()>=readOnlyUntil)throw new InterruptedIOException("Catalog snapshot expired");return readOnlyProfiles;}
        // Refresh and verify the saved account before accessing profile-specific data.
        ensureVerified(op);long expected=generation();
        boolean same=profileCheckpointOperation==op;
        boolean readReuse=op.kind.startsWith("catalog_")&&SystemClock.elapsedRealtime()<profileCheckpointUntil;
        if((same||readReuse)&&profileCheckpointEpoch==expected&&profileCheckpoint!=null){op.check();log.event("profile_checkpoint_reused","profiles","success",op,Diagnostics.obj("same_operation",same,"server_verified",true,"private_values_omitted",true,"ttl_ms",30000));return profileCheckpoint;}
        Profiles result=readProfiles(requiredText(store.read(),"accessToken","profiles"),expected,op);
        profileCheckpointOperation=op;profileCheckpointEpoch=expected;profileCheckpoint=result;profileCheckpointUntil=SystemClock.elapsedRealtime()+30000;return result;
    }
    private void ensureVerified(Diagnostics.Operation op)throws Exception{
        boolean fresh; synchronized(this){fresh=verified&&SystemClock.elapsedRealtime()-verifiedAt<15*60*1000;}
        if(fresh)try{String access=requiredText(store.read(),"accessToken","session_restore");String[] parts=access.split("\\.");if(parts.length==3){long expiry=new JSONObject(new String(java.util.Base64.getUrlDecoder().decode(parts[1]),StandardCharsets.UTF_8)).optLong("exp",0);fresh=expiry*1000-System.currentTimeMillis()>120000;}else fresh=SystemClock.elapsedRealtime()-verifiedAt<60000;}catch(Exception ignored){fresh=false;}
        if(!fresh)restore(op);else log.event("verified_session_reused","session_restore","success",op,Diagnostics.obj("server_verified_session",true,"refresh_not_due",true,"private_values_omitted",true));
    }
    private Profiles readProfiles(String access,long expected,Diagnostics.Operation op)throws Exception{
        JSONObject response=graph("query","AppProfiles",PROFILES,new JSONObject(),"Bearer "+access,"profiles",op);
        JSONObject me=response.getJSONObject("data").getJSONObject("me");
        JSONObject account=me.getJSONObject("account");requiredText(account,"id","profiles");
        JSONArray rows=account.getJSONArray("profiles");List<Profile> items=new ArrayList<>();Set<String> seen=new HashSet<>();
        log.event("profile_response_structure","profiles","success",op,Diagnostics.obj("me_present",true,"account_present",true,"profile_array_present",true,"profile_count",rows.length(),"active_profile_object",account.optJSONObject("activeProfile")!=null,"active_session_object",me.optJSONObject("activeSession")!=null));
        if(rows.length()>30)throw new Failure("profiles","unexpected_profile_count",0);
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i),attrs=row.getJSONObject("attributes"),controls=attrs.getJSONObject("parentalControls");
            log.event("profile_controls_structure","profiles","success",op,Diagnostics.obj("row_index",i,"name_string",row.opt("name") instanceof String,"kids_mode_boolean",attrs.opt("kidsModeEnabled") instanceof Boolean,"pin_protected_boolean",controls.opt("isPinProtected") instanceof Boolean,"exit_protected_boolean",controls.opt("kidProofExitEnabled") instanceof Boolean));
            String id=requiredText(row,"id","profiles"),name=requiredText(row,"name","profiles");
            if(!seen.add(id))throw new Failure("profiles","duplicate_profile",0);
            items.add(new Profile(id,name,controls.getBoolean("isPinProtected"),attrs.getBoolean("kidsModeEnabled"),controls.getBoolean("kidProofExitEnabled"),UiData.text(UiData.object(attrs,"avatar"),"id")));
        }
        JSONObject active=account.optJSONObject("activeProfile");String activeId=active==null?null:requiredText(active,"id","profiles");
        if(activeId!=null&&!seen.contains(activeId))throw new Failure("profiles","active_profile_not_in_list",0);
        JSONObject session=me.getJSONObject("activeSession");session.getBoolean("isSubscriber");session.getBoolean("inSupportedLocation");
        synchronized(this){check(expected,op);verified=true;verifiedSessionId=requiredText(session,"sessionId","profiles");}
        avatarRegion=UiData.text(UiData.object(session,"location"),"countryCode");Object maturity=UiData.object(session,"preferredMaturityRating").opt("impliedMaturityRating");avatarMaturity=maturity instanceof String||maturity instanceof Number?String.valueOf(maturity):"";
        for(int i=0;i<rows.length();i++)if(rows.getJSONObject(i).optString("id").equals(activeId))avatarLanguage=UiData.text(UiData.object(UiData.object(rows.getJSONObject(i),"attributes"),"languagePreferences"),"appLanguage");
        log.event("profiles_loaded","profiles","success",op,Diagnostics.obj("profile_count",items.size(),"active_profile_present",activeId!=null,"private_profile_values_omitted",true));
        return new Profiles(Collections.unmodifiableList(items),activeId);
    }
    Profiles selectProfile(String id,String pin,Diagnostics.Operation op)throws Exception{
        Profiles current=profiles(op);Profile selected=null;
        for(Profile p:current.items())if(p.id().equals(id)){selected=p;break;}
        if(selected==null)throw new Failure("profile_select","profile_not_in_account",0);
        Profile active=current.active();
        if(active!=null&&active.kidsMode()&&active.exitProtected()&&!active.id().equals(id))throw new Failure("profile_select","junior_exit_required",0);
        if(selected.pinProtected()&&(pin==null||!pin.matches("[0-9]{4}")))throw new Failure("profile_select","profile_pin_required",0);
        synchronized(this){epoch++;}catalogCache.clear();long expected=generation();JSONObject input=Diagnostics.obj("profileId",id);
        if(selected.pinProtected())input.put("entryPin",pin);
        String access=requiredText(store.read(),"accessToken","profile_select");
        JSONObject response=graph("query","switchProfile",SWITCH_PROFILE,Diagnostics.obj("input",input),"Bearer "+access,"profile_select",op);
        // Persist the server's rotated tokens before making the independent profile check.
        JSONObject rotated=session(response);
        synchronized(this){check(expected,op);verified=false;store.write(rotated);}
        log.event("profile_session_rotated","session_storage","success",op,Diagnostics.obj("encrypted",true,"profile_verification_pending",true));
        Profiles confirmed=readProfiles(requiredText(rotated,"accessToken","profile_select"),expected,op);
        if(!id.equals(confirmed.activeId()))throw new Failure("profile_select","selected_profile_not_confirmed",0);
        profileCheckpoint=null;catalogCache.clear();progressReferences.clear();cloudProgress.clear();cloudProgressUntil.clear();inlinePreviews.clear();catalogScope="";
        log.event("profile_selection_verified","profile_select","success",op,Diagnostics.obj("fresh_server_check",true,"pin_submitted",selected.pinProtected(),"kids_mode",selected.kidsMode(),"private_profile_values_omitted",true));
        return confirmed;
    }
    CatalogBrowser.Page browse(String selectedId,CatalogBrowser.Ref target,Diagnostics.Operation op)throws Exception{return target.kind().equals("feed")?browseFeed(selectedId,target,op):browse(selectedId,target,op,false);}
    private void scopeCatalog(String selectedId,Diagnostics.Operation op)throws Exception{
        Profiles current=profiles(op);Profile profile=current.active();
        if(profile==null||!profile.id().equals(selectedId))throw new Failure("catalog_browse","profile_changed_choose_again",0);
        String scope=profile.id()+"|"+profile.avatarId()+"|"+profile.pinProtected()+"|"+profile.kidsMode()+"|"+profile.exitProtected()+"|"+menuContext();
        if(!scope.equals(catalogScope)){catalogScope=scope;progressReferences.clear();cloudProgress.clear();cloudProgressUntil.clear();inlinePreviews.clear();}
        if(readOnlySource==null)catalogCache.scope(scope,log,op);else catalogCache.lease(scope,op);
        synchronized(navigation){if(!scope.equals(navigation.scope)){if(readOnlySource!=null)throw new InterruptedIOException("Replaced navigation scope");navigation.scope=scope;navigation.pages.clear();navigation.loaded=false;}
            if(!navigation.loaded){CatalogBrowser.Page saved=catalogCache.get("navigation:deeplinks",log,op);if(saved!=null)for(CatalogBrowser.Row row:saved.rows())if(row.target()!=null&&row.target().kind().equals("page"))navigation.pages.put(row.label(),row.target().id());navigation.loaded=true;}}
    }
    private String resolvePage(CatalogBrowser.Ref target,String access,boolean refresh,Diagnostics.Operation op)throws Exception{
        synchronized(navigation){if(!refresh){String page=navigation.pages.get(target.id());if(page!=null){log.event("catalog_deeplink_cache_hit","catalog_deeplink","success",op,Diagnostics.obj("source_fingerprint",CatalogBrowser.referenceFingerprint(target),"actual_returned_page_id",true,"deeplink_request_skipped",true));return page;}}}
        String link=exploreEndpoint("getDeeplink",null,op)+"?refId="+target.id()+"&refIdType=deeplinkId&action=browse";JSONObject data=request(link,null,"Bearer "+access,"catalog_deeplink",op).getJSONObject("data").getJSONObject("deeplink");String page=null;JSONArray actions=data.getJSONArray("actions");for(int i=0;i<actions.length();i++){JSONObject action=actions.optJSONObject(i);if(action!=null&&"browse".equals(action.optString("type"))){page=requiredText(action,"pageId","catalog_deeplink");break;}}if(page==null||!page.matches("[A-Za-z0-9_-]{1,200}"))throw new Failure("catalog_deeplink","missing_or_invalid_browse_action",0);
        check(generation(),op);synchronized(navigation){if(!navigation.scope.equals(catalogScope))throw new InterruptedIOException("Replaced navigation map");navigation.pages.put(target.id(),page);while(navigation.pages.size()>128)navigation.pages.remove(navigation.pages.keySet().iterator().next());List<CatalogBrowser.Row> rows=new ArrayList<>();for(var entry:navigation.pages.entrySet())rows.add(new CatalogBrowser.Row(entry.getKey(),"",new CatalogBrowser.Ref("page",entry.getValue(),0)));catalogCache.put("navigation:deeplinks",new CatalogBrowser.Page("Navigation","",List.copyOf(rows),null,"",new JSONObject(),null,Map.of()));}return page;
    }
    void warmRoot(String selectedId,CatalogBrowser.Ref target,Diagnostics.Operation op)throws Exception{if(target!=null&&!target.kind().equals("feed"))browse(selectedId,target,op);}
    private CatalogBrowser.Page applyCloudProgress(CatalogBrowser.Page page){
        List<CatalogBrowser.Row> rows=new ArrayList<>();
        for(CatalogBrowser.Row row:page.rows()){
            JSONObject state=cloudProgress.get(CatalogBrowser.titleFingerprint(row));UiData.Info info=row.info();
            if(state!=null){double percent=state.optDouble("progressPercentage",-1);long remaining=state.optLong("secondsRemaining",-1);
                boolean valid=Double.isFinite(percent)&&percent>=0&&percent<=100;if(valid||remaining>=0)info=new UiData.Info(info.art(),info.summary(),info.metadata(),info.genres(),info.badge(),info.service(),info.credits(),info.episode(),info.duration(),valid?percent:-1,remaining,info.kind());}
            rows.add(new CatalogBrowser.Row(row.label(),row.description(),row.target(),row.play(),info));
        }
        return new CatalogBrowser.Page(page.title(),page.description(),List.copyOf(rows),page.next(),page.pagination(),page.structure(),page.play(),page.genres(),page.info(),page.trailer(),page.save(),page.sections(),page.selection());
    }
    CatalogBrowser.Page refreshProgress(String selectedId,CatalogBrowser.Page page,Diagnostics.Operation op)throws Exception{
        op.checkNavigation();scopeCatalog(selectedId,op);Map<String,String> requested=new LinkedHashMap<>();long now=SystemClock.elapsedRealtime();
        for(CatalogBrowser.Row row:page.rows()){String key=CatalogBrowser.titleFingerprint(row),pid=progressReferences.get(key);if(pid!=null&&cloudProgressUntil.getOrDefault(key,0L)<=now)requested.put(key,pid);if(requested.size()>=100)break;}
        if(!requested.isEmpty()){
            JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("explore").getJSONObject("client").getJSONObject("endpoints").getJSONObject("getUserState");String href="https://disney.api.edge.bamgrid.com/explore/{version}/userState";
            if(!href.equals(spec.getString("href"))||!"POST".equals(spec.getString("method")))throw new Failure("catalog_user_state","unexpected_endpoint",0);
            JSONObject states=request(href.replace("{version}","v1.10"),Diagnostics.obj("pids",new JSONArray(new ArrayList<>(new LinkedHashSet<>(requested.values())))),"Bearer "+catalogAccess(op),"catalog_user_state",op).getJSONObject("data").getJSONObject("entityStates");op.checkNavigation();int matched=0;
            for(Map.Entry<String,String> entry:requested.entrySet()){JSONObject state=states.optJSONObject(entry.getValue()),progress=state==null?null:state.optJSONObject("progress");if(progress!=null){cloudProgress.put(entry.getKey(),progress);matched++;}cloudProgressUntil.put(entry.getKey(),now+120000);}
            log.event("watch_progress_loaded","catalog_user_state","success",op,Diagnostics.obj("requested_count",requested.size(),"matched_count",matched,"private_keys_omitted",true,"after_first_display",true));
        }
        return applyCloudProgress(page);
    }
    CatalogBrowser.Page catalog(String selectedId,CatalogBrowser.Ref target,Diagnostics.Operation op)throws Exception{
        return catalog(selectedId,target,target.feed()==null?CatalogBrowser.Format.ALL:target.feed().format(),op);
    }
    CatalogBrowser.Page catalog(String selectedId,CatalogBrowser.Ref target,CatalogBrowser.Format format,Diagnostics.Operation op)throws Exception{
        op.checkNavigation();
        scopeCatalog(selectedId,op);String cacheKey="catalog:"+CatalogBrowser.referenceFingerprint(target)+":"+format;
        CatalogBrowser.Page cached=catalogCache.get(cacheKey,log,op);if(cached!=null)return applyCloudProgress(cached);
        if(target.feed()!=null){
            CatalogBrowser.FeedCursor seed=target.feed();CatalogBrowser.FeedCursor filtered=new CatalogBrowser.FeedCursor(seed.title(),seed.info(),seed.remaining(),seed.visited(),seed.sections(),format,Set.of());
            CatalogBrowser.Page result=browseFeed(selectedId,new CatalogBrowser.Ref("feed",target.id(),target.offset(),filtered),op);
            return catalogCache.put(cacheKey,result.withSelection(new CatalogBrowser.BrowseSelection(target,format,result.selection().observed(),result.next()==null)));
        }
        CatalogBrowser.Page root=browse(selectedId,target,op);op.checkNavigation();
        if(!root.info().kind().equals("collection"))return catalogCache.put(cacheKey,root);
        List<CatalogBrowser.Row> collections=CatalogBrowser.collections(root);
        List<CatalogBrowser.Row> titles=new ArrayList<>();Set<String> inlineSeen=new HashSet<>();
        for(CatalogBrowser.Row row:root.rows())if(CatalogBrowser.titleRow(row)&&format.accepts(row)&&inlineSeen.add(CatalogBrowser.titleFingerprint(row)))titles.add(row);
        for(CatalogBrowser.Row row:inlinePreviews.getOrDefault(CatalogBrowser.referenceFingerprint(target),List.of()))if(format.accepts(row)&&inlineSeen.add(CatalogBrowser.titleFingerprint(row)))titles.add(row);
        long unresolved=root.rows().stream().filter(r->r.info().kind().equals("collection")&&r.target()==null).count();
        if(unresolved>0){log.event("catalog_unresolved_collections","catalog_feed","failure",op,Diagnostics.obj("source_reference",CatalogBrowser.referenceFingerprint(target),"unresolved_count",unresolved,"structure",root.structure()));if(titles.isEmpty()&&collections.isEmpty())throw new Failure("catalog_feed","unsupported_returned_collection_reference",0);}
        Set<CatalogBrowser.Format> observed=new HashSet<>();for(CatalogBrowser.Row row:root.rows())CatalogBrowser.observe(row,observed);
        List<CatalogBrowser.Ref> sources=collections.stream().map(CatalogBrowser.Row::target).distinct().collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        if(root.next()!=null&&!sources.contains(root.next()))sources.add(root.next());
        log.event("catalog_feed_discovered","catalog_feed","success",op,Diagnostics.obj("source_reference",CatalogBrowser.referenceFingerprint(target),"returned_collections",collections.size(),"provider_collection_actions",CatalogBrowser.rowStructure(collections),"format",format.name(),"source_scope","selected_provider_hub","guessed_references",false));
        CatalogBrowser.Page sections=collections.isEmpty()?root.sections():root;
        CatalogBrowser.Ref continuation=sources.isEmpty()?null:new CatalogBrowser.Ref("feed","feed_"+UUID.randomUUID(),0,new CatalogBrowser.FeedCursor(root.title(),root.info(),sources,Set.of(),sections,format,observed));
        if(!titles.isEmpty()){
            log.event("catalog_inline_first_batch","catalog_feed","success",op,Diagnostics.obj("returned_titles",titles.size(),"remaining_sources",sources.size(),"blocking_set_fetches",0,"provider_references_preserved",true));
            return catalogCache.put(cacheKey,new CatalogBrowser.Page(root.title(),root.description(),List.copyOf(titles),continuation,"",root.structure(),null,Map.of(),root.info().withKind("catalog"),null,null,sections,new CatalogBrowser.BrowseSelection(target,format,observed,continuation==null)));
        }
        CatalogBrowser.Page first=continuation==null?root:browseFeed(selectedId,continuation,op);
        List<CatalogBrowser.Row> rows=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(CatalogBrowser.Row row:titles)if(seen.add(CatalogBrowser.titleFingerprint(row)))rows.add(row);
        for(CatalogBrowser.Row row:first.rows())if(seen.add(CatalogBrowser.titleFingerprint(row)))rows.add(row);
        return catalogCache.put(cacheKey,new CatalogBrowser.Page(root.title(),root.description(),List.copyOf(rows),first.next(),first.pagination(),first.structure(),null,Map.of(),root.info().withKind("catalog"),null,null,sections,new CatalogBrowser.BrowseSelection(target,format,first.selection()==null?observed:first.selection().observed(),first.next()==null)));
    }
    private CatalogBrowser.Page browseFeed(String selectedId,CatalogBrowser.Ref target,Diagnostics.Operation op)throws Exception{
        CatalogBrowser.FeedCursor cursor=target.feed();if(cursor==null)throw new Failure("catalog_feed","missing_feed_cursor",0);
        Deque<CatalogBrowser.Ref> pending=new ArrayDeque<>(cursor.remaining());Set<String> visited=new HashSet<>(cursor.visited()),seen=new HashSet<>();List<CatalogBrowser.Row> rows=new ArrayList<>();JSONArray sources=new JSONArray();int step=target.offset(),duplicates=0,structural=0,formatExcluded=0;
        Set<CatalogBrowser.Format> observed=new HashSet<>(cursor.observed());
        while(!pending.isEmpty()&&rows.isEmpty()){
            op.checkNavigation();CatalogBrowser.Ref source=pending.removeFirst();String fingerprint=CatalogBrowser.referenceFingerprint(source);if(!visited.add(fingerprint))continue;
            if(visited.size()>2000||pending.size()>1000)throw new Failure("catalog_feed","provider_collection_graph_bound",0);
            CatalogBrowser.Page page=browse(selectedId,source,op);op.checkNavigation();step++;int before=rows.size();
            boolean entity=Set.of("movie","series").contains(page.info().kind());
            if(entity){CatalogBrowser.Row row=new CatalogBrowser.Row(page.title(),page.description(),source,page.play(),page.info());CatalogBrowser.observe(row,observed);if(!cursor.format().accepts(row))formatExcluded++;else if(seen.add(CatalogBrowser.titleFingerprint(row)))rows.add(row);else duplicates++;}
            for(CatalogBrowser.Row row:entity?List.<CatalogBrowser.Row>of():page.rows()){
                if(CatalogBrowser.titleRow(row)){CatalogBrowser.observe(row,observed);if(!cursor.format().accepts(row))formatExcluded++;else if(seen.add(CatalogBrowser.titleFingerprint(row)))rows.add(row);else duplicates++;}
                else if(row.info().kind().equals("collection")&&row.target()!=null&&!row.label().equalsIgnoreCase("hero")&&!CatalogBrowser.hidden(row))pending.addLast(row.target());else structural++;
            }
            if(page.next()!=null){if(page.next().equals(source))throw new Failure("catalog_feed","non_advancing_provider_page",0);pending.addLast(page.next());}
            sources.put(fingerprint);
            log.event("catalog_feed_source","catalog_feed","success",op,Diagnostics.obj("feed_id",target.id(),"source_fingerprint",fingerprint,"source_kind",source.kind(),"source_offset",source.offset(),"root_kind",page.info().kind(),"direct_entity_preserved",entity,"returned_rows",page.rows().size(),"appended_titles",rows.size()-before,"remaining_sources",pending.size(),"provider_next_page",page.next()!=null,"source_step",step));
        }
        CatalogBrowser.Ref next=pending.isEmpty()?null:new CatalogBrowser.Ref("feed",target.id(),step,new CatalogBrowser.FeedCursor(cursor.title(),cursor.info(),List.copyOf(pending),visited,cursor.sections(),cursor.format(),observed));
        JSONObject facts=Diagnostics.obj("feed_id",target.id(),"source_steps",step-target.offset(),"source_fingerprints",sources,"returned_titles",rows.size(),"duplicates_in_batch",duplicates,"structural_rows_filtered",structural,"format_excluded",formatExcluded,"format",cursor.format().name(),"observed_formats",new JSONArray(observed.stream().map(Enum::name).collect(java.util.stream.Collectors.toList())),"remaining_sources",pending.size(),"next_page_available",next!=null,"provider_membership",CatalogBrowser.rowStructure(rows),"source_scope","selected_provider_collections");
        log.event("catalog_feed_page","catalog_feed","success",op,facts);
        return new CatalogBrowser.Page(cursor.title(),"",List.copyOf(rows),next,next==null?"End of the returned collections.":"",facts,null,Map.of(),cursor.info().withKind("catalog"),null,null,cursor.sections(),new CatalogBrowser.BrowseSelection(null,cursor.format(),observed,next==null));
    }
    private CatalogBrowser.Page browse(String selectedId,CatalogBrowser.Ref target,Diagnostics.Operation op,boolean studioItems)throws Exception{
        op.checkNavigation();
        if(!Set.of("page","set","season","deeplink","search_set").contains(target.kind()))throw new Failure("catalog_browse","non_network_reference",0);
        Profiles current=profiles(op);op.checkNavigation();
        if(selectedId==null||!selectedId.equals(current.activeId()))throw new Failure("catalog_browse","profile_changed_choose_again",0);
        scopeCatalog(selectedId,op);String cacheKey="raw:"+studioItems+":"+CatalogBrowser.referenceFingerprint(target);
        CatalogBrowser.Page cached=catalogCache.get(cacheKey,log,op);if(cached!=null)return applyCloudProgress(cached);
        long expected=generation();String access=catalogAccess(op);
        CatalogBrowser.Ref resolved=target;
        if(target.kind().equals("deeplink"))resolved=new CatalogBrowser.Ref("page",resolvePage(target,access,false,op),0);
        String name=switch(resolved.kind()){case "set"->"getSet";case "search_set"->"getSearchSet";case "season"->"getSeason";default->"getPage";};
        String query=resolved.kind().equals("page")?"?disableSmartFocus=true&limit=20&enhancedContainersLimit=20":"?limit="+CatalogBrowser.LIMIT+"&offset="+resolved.offset();
        if(!resolved.params().isEmpty()){
            for(Map.Entry<String,String> parameter:new TreeMap<>(resolved.params()).entrySet())if(!Set.of("limit","offset").contains(parameter.getKey()))query+="&"+URLEncoder.encode(parameter.getKey(),StandardCharsets.UTF_8.name())+"="+URLEncoder.encode(parameter.getValue(),StandardCharsets.UTF_8.name());
            log.event("catalog_returned_parameters","catalog_"+resolved.kind(),"success",op,Diagnostics.obj("source_fingerprint",CatalogBrowser.referenceFingerprint(resolved),"parameter_names",new JSONArray(new TreeSet<>(resolved.params().keySet())),"parameter_count",resolved.params().size(),"scope_values_retained",true,"private_parameter_values_omitted",true,"request_offset",resolved.offset()));
        }
        String stage="catalog_"+resolved.kind();
        String url=exploreEndpoint(name,resolved.id(),op)+query;
        JSONObject data;try{data=request(url,null,"Bearer "+access,stage,op).getJSONObject("data");}catch(Failure error){if(error.status!=404||!target.kind().equals("deeplink"))throw error;log.event("catalog_deeplink_mapping_revalidated",stage,"progress",op,Diagnostics.obj("http_status",404,"same_original_deeplink",true,"alternate_source",false));resolved=new CatalogBrowser.Ref("page",resolvePage(target,access,true,op),0);data=request(exploreEndpoint(name,resolved.id(),op)+query,null,"Bearer "+access,stage,op).getJSONObject("data");}JSONObject page=data.optJSONObject(resolved.kind());
        if(resolved.kind().equals("search_set")){JSONObject camel=data.optJSONObject("searchSet"),set=data.optJSONObject("set");if(camel!=null&&set!=null)throw new Failure(stage,"ambiguous_search_set_root",0);page=camel==null?set:camel;}
        log.event("catalog_response_structure",stage,page==null?"failure":"success",op,Diagnostics.obj("expected_root",resolved.kind(),"root_object_present",page!=null,"containers_array",page!=null&&page.optJSONArray("containers")!=null,"items_array",page!=null&&page.optJSONArray("items")!=null,"visuals_object",page!=null&&page.optJSONObject("visuals")!=null,"pagination_object",page!=null&&page.optJSONObject("pagination")!=null));
        if(page==null)throw new Failure(stage,"missing_catalog_root",0);
        boolean progressUnavailable=false;JSONArray items=page.optJSONArray("items");
        if(items!=null&&resolved.kind().equals("season")){
            JSONArray pids=new JSONArray();for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);String pid=UiData.text(UiData.object(item,"personalization"),"pid");if(!pid.isEmpty())pids.put(pid);}
            if(pids.length()>0)try{
                JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("explore").getJSONObject("client").getJSONObject("endpoints").getJSONObject("getUserState");String href="https://disney.api.edge.bamgrid.com/explore/{version}/userState";
                if(!href.equals(spec.getString("href"))||!"POST".equals(spec.getString("method")))throw new Failure("catalog_user_state","unexpected_endpoint",0);
                JSONObject states=request(href.replace("{version}","v1.10"),Diagnostics.obj("pids",pids),"Bearer "+access,"catalog_user_state",op).getJSONObject("data").getJSONObject("entityStates");int matched=0;
                for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item==null)continue;String pid=UiData.text(UiData.object(item,"personalization"),"pid");JSONObject state=states.optJSONObject(pid);if(state!=null&&state.optJSONObject("progress")!=null){item.put("progress",state.getJSONObject("progress"));matched++;}}
                log.event("watch_progress_loaded","catalog_user_state","success",op,Diagnostics.obj("requested_count",pids.length(),"matched_count",matched,"private_keys_omitted",true));
            }catch(Exception error){op.check();progressUnavailable=true;log.event("optional_watch_progress_unavailable","catalog_user_state","failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"content_source_unchanged",true));}
        }
        try{
            CatalogBrowser.Page result=CatalogBrowser.parse(page,resolved,studioItems);result.structure().put("progress_unavailable",progressUnavailable);check(expected,op);
            boolean navigationOnly=op.kind.equals("catalog_menus")||op.kind.equals("catalog_idle_warm");
            if(!navigationOnly){progressReferences.putAll(CatalogBrowser.progressReferences(page));while(progressReferences.size()>3000){String oldest=progressReferences.keySet().iterator().next();progressReferences.remove(oldest);cloudProgress.remove(oldest);cloudProgressUntil.remove(oldest);}}
            if(!navigationOnly&&!studioItems&&result.info().kind().equals("collection")&&resolved.kind().equals("page")){
                List<CatalogBrowser.Row> previews=CatalogBrowser.inlineTitles(page);inlinePreviews.put(CatalogBrowser.referenceFingerprint(target),previews);
                while(inlinePreviews.size()>32||inlinePreviews.values().stream().mapToInt(List::size).sum()>5000)inlinePreviews.remove(inlinePreviews.keySet().iterator().next());
                log.event("catalog_inline_previews","catalog_feed","success",op,Diagnostics.obj("returned_titles",previews.size(),"source_reference",CatalogBrowser.referenceFingerprint(target),"only_returned_actions",true));
            }
            log.event("catalog_browse_loaded",stage,"success",op,result.structure());return catalogCache.put(cacheKey,applyCloudProgress(result));
        }catch(JSONException|IllegalArgumentException error){log.event("catalog_parser_failure",stage,"failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"response_keys_omitted",true));throw new Failure(stage,"unsupported_catalog_structure",0);}
    }
    CatalogBrowser.Page huluStudios(String selectedId,CatalogBrowser.Ref hulu,Diagnostics.Operation op)throws Exception{
        scopeCatalog(selectedId,op);String cacheKey="studios:"+CatalogBrowser.referenceFingerprint(hulu);CatalogBrowser.Page cached=catalogCache.get(cacheKey,log,op);if(cached!=null)return cached;
        CatalogBrowser.Page home=browse(selectedId,hulu,op);List<CatalogBrowser.Row> collections=new ArrayList<>();
        for(CatalogBrowser.Row row:home.rows()){String label=row.label().toLowerCase(Locale.ROOT).replace("&","and").replaceAll("\\s+"," ").trim();if(row.target()!=null&&label.equals("studios and networks"))collections.add(row);}
        log.event("hulu_studios_collection_discovered","catalog_hulu_studios",collections.size()==1?"success":"failure",op,Diagnostics.obj("returned_hub_rows",home.rows().size(),"matching_collection_count",collections.size(),"from_returned_hulu_hub",true,"guessed_reference",false));
        if(collections.size()!=1)throw new Failure("catalog_hulu_studios",collections.isEmpty()?"studios_collection_not_returned":"ambiguous_studios_collection",0);
        CatalogBrowser.Page studios=browse(selectedId,collections.get(0).target(),op,true);int pages=1;
        while(studios.next()!=null){if(pages>=25)throw new Failure("catalog_hulu_studios","studio_pagination_bound",0);CatalogBrowser.Ref next=studios.next();CatalogBrowser.Page following=browse(selectedId,next,op,true);if(next.equals(following.next()))throw new Failure("catalog_hulu_studios","non_advancing_pagination",0);studios=studios.append(following);pages++;}
        List<CatalogBrowser.Row> rows=new ArrayList<>();Set<String> seen=new HashSet<>();org.json.JSONArray names=new org.json.JSONArray();int logoCount=0;
        for(CatalogBrowser.Row row:studios.rows()){
            if(row.target()==null)throw new Failure("catalog_hulu_studios","studio_without_browse_action",0);
            String key=row.target().kind()+":"+row.target().id();if(!seen.add(key))continue;
            rows.add(new CatalogBrowser.Row(row.label(),row.description(),row.target(),null,row.info().withKind("studio")));names.put(row.label());if(!row.info().art().logo().isEmpty())logoCount++;
        }
        if(rows.isEmpty())throw new Failure("catalog_hulu_studios","no_studios_returned",0);
        JSONObject facts=Diagnostics.obj("studio_count",rows.size(),"provider_logo_field_count",logoCount,"pages",pages,"studio_names",names,"provider_order_preserved",true,"provider_browse_actions_preserved",true,"guessed_references",false,"raw_personalized_values_omitted",true);
        log.event("hulu_studios_loaded","catalog_hulu_studios","success",op,facts);
        return catalogCache.put(cacheKey,new CatalogBrowser.Page("Hulu","",List.copyOf(rows),null,"",facts,null,Map.of(),studios.info().withKind("hulu_studios"),null));
    }
    private String exploreEndpoint(String name,String pageId,Diagnostics.Operation op)throws Exception{
        JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("explore").getJSONObject("client").getJSONObject("endpoints").getJSONObject(name);
        String path=switch(name){case "getPage"->"page/{id}";case "getSet"->"set/{id}";case "getSearchSet"->"searchSet/{id}";case "getSeason"->"season/{id}";case "getDeeplink"->"deeplink";case "search"->"search";default->throw new Failure("configuration","unknown_explore_operation",0);};
        String template="https://disney.api.edge.bamgrid.com/explore/{version}/"+path;
        String configured=template.replace("{id}",switch(name){case "getSet","getSearchSet"->"{setId}";case "getSeason"->"{seasonId}";default->"{pageId}";});
        if(!"GET".equals(spec.getString("method"))||!configured.equals(spec.getString("href")))throw new Failure("configuration","unexpected_explore_endpoint",0);
        // v1.10 is the inspected maintained client's contract, not an invented app release.
        String url=template.replace("{version}","v1.10");return pageId==null?url:url.replace("{id}",android.net.Uri.encode(pageId));
    }
    CatalogBrowser.Genres genres(String selectedId,Diagnostics.Operation op)throws Exception{
        List<CatalogBrowser.Page> pages=new ArrayList<>();
        pages.add(browse(selectedId,new CatalogBrowser.Ref("deeplink","movies",0),op));
        pages.add(browse(selectedId,new CatalogBrowser.Ref("deeplink","series",0),op));
        if(pages.stream().allMatch(p->p.genres().isEmpty())){
            List<CatalogBrowser.Row> collections=new ArrayList<>();for(CatalogBrowser.Page p:pages)collections.addAll(p.rows());int loaded=0;
            for(CatalogBrowser.Row row:collections){
                if(row.target()!=null&&row.target().kind().equals("set")){pages.add(browse(selectedId,row.target(),op));if(++loaded==4)break;}
            }
        }
        CatalogBrowser.Genres result=CatalogBrowser.genres(pages);op.check();
        log.event("genres_populated","catalog_genres","success",op,Diagnostics.obj("genre_count",result.pages().size(),"source_pages",pages.size(),"from_provider_metadata",true));
        if(result.pages().isEmpty())throw new Failure("catalog_genres","provider_returned_no_genre_metadata",0);
        return result;
    }
    record Menus(CatalogBrowser.Page brands,CatalogBrowser.Page categories,Map<String,CatalogBrowser.Row> destinations,String avatar){}
    private static String categoryKey(String label){String key=label.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);return Set.of("action/adventure","action & adventure","action and adventure").contains(key)?"action/adventure":key;}
    Menus menus(String selectedId,String avatar,Diagnostics.Operation op)throws Exception{
        // The current maintained provider client uses this published Brands set.
        // Each selectable brand keeps the actual returned browse action.
        CatalogBrowser.Page brandSource=browse(selectedId,new CatalogBrowser.Ref("set","552e2219-3eba-4bbd-94df-e99fca24553a",0),op,true);
        List<CatalogBrowser.Page> categorySources=new ArrayList<>();
        try{categorySources.add(browse(selectedId,new CatalogBrowser.Ref("page","page-bceb41c9-cfa9-41e3-b6d7-d547362ea1cd",0),op));}
        catch(Exception error){op.check();log.event("optional_collections_page_unavailable","catalog_menus","failure",op,Diagnostics.obj("exception",Diagnostics.exception(error),"remaining_menu_sources","returned_movies_collections"));}
        CatalogBrowser.Page movies=browse(selectedId,new CatalogBrowser.Ref("deeplink","movies",0),op);
        categorySources.add(movies);
        CatalogBrowser.Page series=browse(selectedId,new CatalogBrowser.Ref("deeplink","series",0),op);categorySources.add(series);
        // Genres is a provider collection of category actions, not itself a movie genre.
        Set<String> discoveredGenreSets=new HashSet<>();
        for(CatalogBrowser.Page source:List.copyOf(categorySources))for(CatalogBrowser.Row row:source.rows())if(row.target()!=null&&row.label().equalsIgnoreCase("Genres")&&discoveredGenreSets.add(CatalogBrowser.referenceFingerprint(row.target()))){
            CatalogBrowser.Page choices=browse(selectedId,row.target(),op);int pages=1;
            while(choices.next()!=null){if(pages++>=25)throw new Failure("catalog_menus","genre_choices_pagination_bound",0);CatalogBrowser.Ref next=choices.next();CatalogBrowser.Page following=browse(selectedId,next,op);if(next.equals(following.next()))throw new Failure("catalog_menus","genre_choices_non_advancing",0);choices=choices.append(following);}
            categorySources.add(choices);
        }
        List<CatalogBrowser.Row> brands=new ArrayList<>(),categories=new ArrayList<>();
        List<String> names=List.of("Disney","Pixar","Marvel","Star Wars","National Geographic","The Simpsons");
        for(String name:names)for(CatalogBrowser.Row row:brandSource.rows())if(row.label().equalsIgnoreCase(name)||name.equals("Disney")&&row.label().equalsIgnoreCase("Disney+")){brands.add(new CatalogBrowser.Row(name,row.description(),row.target(),row.play(),row.info()));break;}
        for(CatalogBrowser.Row row:brandSource.rows())if(row.target()!=null&&brands.stream().noneMatch(r->r.target()!=null&&r.target().equals(row.target())))brands.add(row);
        for(String name:List.of("Featured","Seasonal","Stories Matter","Animation","Action/Adventure","Comedy")){
            for(CatalogBrowser.Page page:categorySources)for(CatalogBrowser.Row row:page.rows())if(row.target()!=null&&row.label().equalsIgnoreCase(name)&&categories.stream().noneMatch(r->r.label().equalsIgnoreCase(name))){categories.add(row);}
        }
        for(CatalogBrowser.Page page:categorySources)for(CatalogBrowser.Row row:page.rows())if(row.target()!=null&&names.stream().noneMatch(name->row.label().equalsIgnoreCase(name))&&categories.stream().noneMatch(r->categoryKey(r.label()).equals(categoryKey(row.label()))))categories.add(row);
        List<CatalogBrowser.Row> combined=new ArrayList<>();JSONArray bindings=new JSONArray();
        for(CatalogBrowser.Row category:categories){
            List<CatalogBrowser.Ref> sources=new ArrayList<>();
            for(CatalogBrowser.Page page:categorySources)for(CatalogBrowser.Row row:page.rows())if(row.target()!=null&&categoryKey(row.label()).equals(categoryKey(category.label()))&&!sources.contains(row.target()))sources.add(row.target());
            CatalogBrowser.Ref action=sources.size()==1?sources.get(0):CatalogBrowser.feed(category.label(),category.info(),sources,null);
            combined.add(new CatalogBrowser.Row(category.label(),category.description(),action,category.play(),category.info()));
            JSONArray identities=new JSONArray();for(CatalogBrowser.Ref source:sources)identities.put(CatalogBrowser.referenceFingerprint(source));bindings.put(Diagnostics.obj("label",category.label(),"source_count",sources.size(),"source_fingerprints",identities));
        }
        categories=combined;log.event("genre_collection_bindings","catalog_menus","success",op,Diagnostics.obj("source_pages",categorySources.size(),"bindings",bindings,"movie_and_series_collections_preserved",true,"metadata_inferred_genres",false));
        if(brands.isEmpty())throw new Failure("catalog_menus","no_brand_collections_returned",0);
        if(categories.isEmpty())throw new Failure("catalog_menus","no_categories_returned",0);
        CatalogBrowser.Page brandPage=new CatalogBrowser.Page("Disney+","",List.copyOf(brands),null,"",Diagnostics.obj("brand_count",brands.size()),null,Map.of(),UiData.Info.EMPTY.withKind("brands"),null);
        CatalogBrowser.Page categoryPage=new CatalogBrowser.Page("Disney+","",List.copyOf(categories),null,"",Diagnostics.obj("category_count",categories.size()),null,Map.of(),UiData.Info.EMPTY.withKind("categories"),null);
        Map<String,CatalogBrowser.Row> destinations=menuNavigation(brands,op);
        log.event("provider_menus_loaded","catalog_menus","success",op,Diagnostics.obj("brand_count",brands.size(),"category_count",categories.size(),"category_art_count",categories.stream().filter(row->!row.info().art().hero().isEmpty()).count(),"featured_art_present",categories.stream().anyMatch(row->row.label().equals("Featured")&&!row.info().art().hero().isEmpty()),"destination_count",destinations.size(),"profile_avatar_returned",!avatar.isEmpty(),"provider_targets_preserved",true));return new Menus(brandPage,categoryPage,Map.copyOf(destinations),avatar);
    }
    Menus navigationMenus(String selectedId,String avatar,Diagnostics.Operation op)throws Exception{
        CatalogBrowser.Page source=browse(selectedId,new CatalogBrowser.Ref("set","552e2219-3eba-4bbd-94df-e99fca24553a",0),op,true);
        List<CatalogBrowser.Row> brands=new ArrayList<>();for(String name:List.of("Disney","Pixar","Marvel","Star Wars","National Geographic","The Simpsons"))for(CatalogBrowser.Row row:source.rows())if(row.label().equalsIgnoreCase(name)||name.equals("Disney")&&row.label().equalsIgnoreCase("Disney+")){brands.add(new CatalogBrowser.Row(name,row.description(),row.target(),row.play(),row.info()));break;}
        for(CatalogBrowser.Row row:source.rows())if(row.target()!=null&&brands.stream().noneMatch(r->r.target()!=null&&r.target().equals(row.target())))brands.add(row);
        if(brands.isEmpty())throw new Failure("catalog_menus","no_brand_collections_returned",0);
        CatalogBrowser.Page brandPage=new CatalogBrowser.Page("Disney+","",List.copyOf(brands),null,"",Diagnostics.obj("brand_count",brands.size()),null,Map.of(),UiData.Info.EMPTY.withKind("brands"),null);
        CatalogBrowser.Page deferred=new CatalogBrowser.Page("Disney+","",List.of(),null,"",Diagnostics.obj("deferred_genre_metadata",true),null,Map.of(),UiData.Info.EMPTY.withKind("categories"),null);
        Map<String,CatalogBrowser.Row> destinations=menuNavigation(brands,op);
        log.event("navigation_bootstrap","startup_menus","success",op,Diagnostics.obj("brand_count",brands.size(),"destination_count",destinations.size(),"genre_pages_deferred",true,"provider_targets_preserved",true));
        return new Menus(brandPage,deferred,destinations,avatar);
    }
    private Map<String,CatalogBrowser.Row> menuNavigation(List<CatalogBrowser.Row> brands,Diagnostics.Operation op)throws Exception{
        Map<String,CatalogBrowser.Row> destinations=new LinkedHashMap<>();CatalogBrowser.Page cachedNav=catalogCache.get("navigation:globalNav",log,op);if(cachedNav!=null)for(CatalogBrowser.Row row:cachedNav.rows())destinations.put(row.label(),row);
        if(cachedNav==null)try{JSONObject navSpec=configuration(op).getJSONObject("services").getJSONObject("explore").getJSONObject("client").getJSONObject("endpoints").getJSONObject("getGlobalNav");if(!"GET".equals(navSpec.getString("method"))||!"https://disney.api.edge.bamgrid.com/explore/{version}/globalNav".equals(navSpec.getString("href")))throw new Failure("catalog_navigation","unexpected_endpoint",0);
            JSONObject nav=request(navSpec.getString("href").replace("{version}","v1.10"),null,"Bearer "+catalogAccess(op),"catalog_navigation",op);destinations.putAll(CatalogBrowser.navigation(nav));catalogCache.put("navigation:globalNav",new CatalogBrowser.Page("Navigation","",List.copyOf(destinations.values()),null,"",new JSONObject(),null,Map.of()));
            log.event("provider_navigation_loaded","catalog_navigation","success",op,Diagnostics.obj("destination_labels",new JSONArray(destinations.keySet()),"structure",CatalogBrowser.navigationStructure(nav),"private_values_omitted",true));
        }catch(Exception error){op.check();log.event("optional_navigation_unavailable","catalog_navigation","failure",op,Diagnostics.exception(error));}
        destinations.putIfAbsent("For You",new CatalogBrowser.Row("For You","",new CatalogBrowser.Ref("deeplink","home",0)));
        destinations.putIfAbsent("Watchlist",new CatalogBrowser.Row("Watchlist","",new CatalogBrowser.Ref("deeplink","watchlist",0)));
        for(CatalogBrowser.Row row:brands)if(row.label().equalsIgnoreCase("Hulu")||row.label().equalsIgnoreCase("ESPN"))destinations.putIfAbsent(row.label().equalsIgnoreCase("Hulu")?"Hulu":"ESPN",row);
        return Map.copyOf(destinations);
    }
    String menuContext(){return avatarRegion+"|"+avatarLanguage+"|"+avatarMaturity;}
    String profileAvatar(Profile profile,Diagnostics.Operation op)throws Exception{
        if(!profile.avatarId().matches("[A-Za-z0-9_-]{1,200}")||!avatarRegion.matches("[A-Za-z]{2}")||!avatarLanguage.matches("[A-Za-z-]{2,20}")||!avatarMaturity.matches("[0-9]{1,6}"))throw new Failure("profile_avatar","missing_avatar_context",0);
        JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("content").getJSONObject("client").getJSONObject("endpoints").getJSONObject("getAvatars");
        String expected="https://disney.api.edge.bamgrid.com/avatar/v1.9/batch?language={appLanguage}&country_code={region}&audience=k-{kidsModeEnabled},l-true&maturity={impliedMaturityRating}&avatarIds={avatarIds}";
        if(!"GET".equals(spec.getString("method"))||!expected.equals(spec.getString("href")))throw new Failure("profile_avatar","unexpected_endpoint",0);
        String url=expected.replace("{appLanguage}",avatarLanguage).replace("{region}",avatarRegion).replace("{kidsModeEnabled}",String.valueOf(profile.kidsMode())).replace("{impliedMaturityRating}",avatarMaturity).replace("{avatarIds}",profile.avatarId());
        JSONObject avatars=request(url,null,"Bearer "+requiredText(store.read(),"accessToken","profile_avatar"),"profile_avatar",op).getJSONObject("data").getJSONObject("Avatars");JSONArray items=avatars.optJSONArray("avatars");String image="";
        if(items!=null)for(int i=0;i<items.length();i++){JSONObject row=items.optJSONObject(i);if(row!=null&&profile.avatarId().equals(row.optString("avatarId"))){image=UiData.text(UiData.object(UiData.object(UiData.object(UiData.object(UiData.object(row,"image"),"tile"),"1.00"),"avatar"),"default"),"url");if(PlaybackPlan.https(image))image+="/scale?width=900";else image="";break;}}
        log.event("profile_avatar_resolved","profile_avatar",image.isEmpty()?"failure":"success",op,Diagnostics.obj("avatar_array",items!=null,"returned_count",items==null?0:items.length(),"matched_profile_avatar",!image.isEmpty(),"private_profile_values_omitted",true));return image;
    }
    PlaybackPlan playback(String selectedId,CatalogBrowser.PlayRef selected,boolean secure,Diagnostics.Operation op)throws Exception{
        op.checkNavigation();Profiles current=profiles(op);op.checkNavigation();if(selectedId==null||!selectedId.equals(current.activeId()))throw new Failure("playback_prepare","profile_changed_choose_again",0);
        long expected=generation();String access=requiredText(store.read(),"accessToken","playback_prepare");
        CatalogBrowser.PlayRef action=selected;
        if(selected==null)throw new Failure("playback_prepare","missing_playback_action",0);
        if(selected.deeplinkId()!=null&&!selected.deeplinkId().isEmpty()){
            String id=selected.deeplinkId();if(id.startsWith("entity-"))id=id.substring(7);
            if(!id.matches("[A-Za-z0-9_-]{1,200}"))throw new Failure("playback_prepare","invalid_deeplink_id",0);
            String url=exploreEndpoint("getDeeplink",null,op)+"?refId="+id+"&refIdType=deeplinkId&action=playback";
            JSONObject link=request(url,null,"Bearer "+access,"playback_deeplink",op).getJSONObject("data").getJSONObject("deeplink");
            action=CatalogBrowser.playAction(link);
        }
        if(action==null||action.resourceId()==null||action.resourceId().isEmpty())throw new Failure("playback_prepare","missing_resource_id",0);
        JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("media").getJSONObject("client").getJSONObject("endpoints").getJSONObject("mediaPayload");
        String template="https://disney.playback.edge.bamgrid.com/v7/playback/{scenario}";
        if(!template.equals(spec.getString("href"))||!"POST".equals(spec.getString("method"))||!"Bearer {accessToken}".equals(spec.getJSONObject("headers").getString("Authorization")))throw new Failure("playback_prepare","unexpected_media_endpoint",0);
        JSONObject attributes=Diagnostics.obj("codecs",Diagnostics.obj("supportsMultiCodecMaster",false),"protocol","HTTPS","frameRates",new JSONArray(List.of(60)),"assetInsertionStrategy","SGAI","playbackInitializationContext","ONLINE");
        if(!secure)attributes.put("resolution",Diagnostics.obj("max",new JSONArray(List.of("1280x720"))));
        JSONObject payload=Diagnostics.obj("playbackId",action.resourceId(),"playback",Diagnostics.obj("attributes",attributes));
        log.event("playback_request_structure","playback_media","started",op,Diagnostics.obj("application_version_header_present",true,"configured_bearer_authorization",true,"configured_edge_protocol_version",2,"sdk_user_agent_format",true,"playback_id_present",true,"secure_device",secure,"multi_codec_master",false,"codec_list_omitted",true,"private_request_values_omitted",true));
        JSONObject data=request(template.replace("{scenario}",secure?"ctr-high":"ctr-regular"),payload,"Bearer "+access,"playback_media",op);
        JSONObject streamShape=data.optJSONObject("stream");JSONArray sourceShape=streamShape==null?null:streamShape.optJSONArray("sources");
        log.event("playback_response_structure","playback_media","success",op,Diagnostics.obj("stream_object",streamShape!=null,"sources_array",sourceShape!=null,"source_count",sourceShape==null?0:sourceShape.length(),"authorization_format","configured_bearer","raw_payload_omitted",true));
        JSONObject stream=data.getJSONObject("stream");JSONArray sources=stream.getJSONArray("sources");
        JSONObject first=sources.getJSONObject(0),source=first.getJSONObject(action.linear()?"slide":"complete");String manifest=requiredText(source,"url","playback_media");
        if(!PlaybackPlan.https(manifest))throw new Failure("playback_media","invalid_manifest_url",0);
        String licenseName=action.linear()?"widevineLinearLicense":"widevineLicense";
        JSONObject license=configuration(op).getJSONObject("services").getJSONObject("drm").getJSONObject("client").getJSONObject("endpoints").getJSONObject(licenseName);
        String licenseUrl="https://disney.playback.edge.bamgrid.com/widevine/v1/"+(action.linear()?"channel/":"")+"obtain-license";
        if(!licenseUrl.equals(license.getString("href"))||!"POST".equals(license.getString("method")))throw new Failure("playback_prepare","unexpected_license_endpoint",0);
        JSONObject head=data.optJSONObject("playhead");long position=0;
        if(!action.linear()&&head!=null&&"PlayheadFound".equals(head.optString("status"))){double seconds=head.optDouble("position",0);if(Double.isFinite(seconds)&&seconds>0&&seconds<604800)position=(long)(seconds*1000);}
        check(expected,op);log.event("playback_plan_ready","playback_prepare","success",op,Diagnostics.obj("source_count",sources.length(),"selected_source_index",0,"linear",action.linear(),"secure_device",secure,"resume_available",position>0,"stream_structure",source.has("url"),"urls_and_credentials_omitted",true));
        JSONObject telemetry=UiData.object(UiData.object(data,"tracking"),"telemetry");String mediaId=UiData.text(telemetry,"mediaId"),fguid=UiData.text(telemetry,"fguid");
        log.event("playback_tracking_context","playback_prepare","success",op,Diagnostics.obj("media_id_returned",!mediaId.isEmpty(),"fguid_returned",!fguid.isEmpty(),"linear",action.linear(),"private_context_omitted",true));
        return new PlaybackPlan(manifest,licenseUrl,access,position,op.id,mediaId,fguid,action);
    }
    CatalogBrowser.Page search(String selectedId,String query,Diagnostics.Operation op)throws Exception{
        op.checkNavigation();
        String value=query.trim();if(value.isEmpty()||value.length()>200)throw new Failure("catalog_search","invalid_query_length",0);
        Profiles current=profiles(op);op.checkNavigation();if(!selectedId.equals(current.activeId()))throw new Failure("catalog_search","profile_changed_choose_again",0);long expected=generation();
        scopeCatalog(selectedId,op);String cacheKey="search:"+PlaybackProgress.hash(value);CatalogBrowser.Page cached=catalogCache.get(cacheKey,log,op);if(cached!=null)return cached;
        String url=exploreEndpoint("search",null,op)+"?query="+URLEncoder.encode(value,StandardCharsets.UTF_8.name());
        JSONObject root=request(url,null,"Bearer "+catalogAccess(op),"catalog_search",op).getJSONObject("data").getJSONObject("page");
        CatalogBrowser.Page page=CatalogBrowser.search(root);check(expected,op);
        log.event("search_results_loaded","catalog_search","success",op,Diagnostics.obj("query_length",value.length(),"query_fingerprint",PlaybackProgress.hash(value),"row_count",page.rows().size(),"next_page",page.next()!=null,"provider_structure",page.structure(),"actual_provider_results",true));return catalogCache.put(cacheKey,page);
    }
    CatalogBrowser.Page continueWatching(String selectedId,Diagnostics.Operation op)throws Exception{
        CatalogBrowser.Page home=browse(selectedId,new CatalogBrowser.Ref("deeplink","home",0),op);List<CatalogBrowser.Ref> sources=new ArrayList<>();
        for(CatalogBrowser.Row row:home.rows())if(row.target()!=null&&(row.info().kind().equals("continue_watching")||row.label().equalsIgnoreCase("Continue Watching")))sources.add(row.target());
        log.event("continue_watching_discovered","catalog_navigation","success",op,Diagnostics.obj("returned_collection_count",sources.size(),"hardcoded_collection",false));
        if(sources.isEmpty())return new CatalogBrowser.Page("Continue watching","",List.of(),null,"",Diagnostics.obj("provider_returned_empty_continue_watching",true),null,Map.of(),UiData.Info.EMPTY.withKind("continue_watching"),null);
        CatalogBrowser.Page page=sources.size()==1?browse(selectedId,sources.get(0),op):browseFeed(selectedId,CatalogBrowser.feed("Continue watching",UiData.Info.EMPTY,sources,null),op);return page.withKind("continue_watching");
    }
    boolean updateProgress(String selectedId,PlaybackPlan plan,long position,Diagnostics.Operation op)throws Exception{
        if(SystemClock.elapsedRealtime()<progressRetryAt){log.event("provider_progress_deferred","playback_progress","cancel",op,Diagnostics.obj("endpoint_backoff",true,"local_progress_retained",true));return false;}
        if(plan.resolved.linear()||plan.mediaId.isEmpty()||plan.fguid.isEmpty())throw new Failure("playback_progress","provider_tracking_context_missing",0);
        Profiles current=profiles(op);if(!selectedId.equals(current.activeId()))throw new Failure("playback_progress","profile_changed_choose_again",0);long expected=generation();
        JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("telemetry").getJSONObject("client").getJSONObject("endpoints").getJSONObject("postEvent");String url="https://disney.api.edge.bamgrid.com/telemetry";JSONObject headers=spec.getJSONObject("headers");String contentType=headers.getString("Content-Type");
        if(!url.equals(spec.getString("href"))||!"POST".equals(spec.getString("method"))||!"application/json; event=\"urn:bamtech:api:batch\"; version=1".equals(contentType)||!"{time}".equals(headers.getString("x-bamtech-event-transport-timestamp"))||!"Bearer {accessToken}".equals(headers.getString("Authorization")))throw new Failure("playback_progress","unexpected_progress_endpoint",0);
        JSONObject sample=Diagnostics.obj("server",Diagnostics.obj("fguid",plan.fguid,"mediaId",plan.mediaId),"client",Diagnostics.obj("event","urn:bamtech:api:stream-sample","timestamp",String.valueOf(System.currentTimeMillis()),"play_head",Math.max(0,position/1000)));
        try{requestBytes(url,new JSONArray(List.of(sample)).toString().getBytes(StandardCharsets.UTF_8),contentType,"Bearer "+requiredText(store.read(),"accessToken","playback_progress"),"playback_progress",op);check(expected,op);}
        catch(Failure failure){if(failure.status!=404&&failure.status!=410)throw failure;progressRetryAt=SystemClock.elapsedRealtime()+15*60*1000;log.event("provider_progress_unavailable","playback_progress","failure",op,Diagnostics.obj("http_status",failure.status,"backoff_ms",15*60*1000,"local_progress_retained",true,"no_alternate_endpoint_guessed",true));return false;}
        log.event("provider_progress_saved","playback_progress","success",op,Diagnostics.obj("position_ms",position,"private_tracking_values_omitted",true));
        return true;
    }
    void save(String selectedId,WatchlistAction action,boolean add,Diagnostics.Operation op)throws Exception{
        Profiles current=profiles(op);if(selectedId==null||!selectedId.equals(current.activeId()))throw new Failure("watchlist_update","profile_changed_choose_again",0);
        long expected=generation();String sessionId; synchronized(this){sessionId=verifiedSessionId;}
        if(sessionId==null||action==null)throw new Failure("watchlist_update","missing_provider_context",0);
        JSONObject spec=configuration(op).getJSONObject("services").getJSONObject("telemetry").getJSONObject("client").getJSONObject("endpoints").getJSONObject("envelopeEvent");
        String url="https://disney.api.edge.bamgrid.com/envelope";if(!url.equals(spec.getString("href"))||!"POST".equals(spec.getString("method")))throw new Failure("watchlist_update","unexpected_watchlist_endpoint",0);
        String time=java.time.Instant.now().toString();JSONObject event=Diagnostics.obj("data",Diagnostics.obj("action_info_block",action.actionInfo,"page_info_block",action.pageInfo,"event_type",add?"add":"remove","event_occurred_timestamp",time),"datacontenttype","application/json;charset=utf-8","subject","sessionId="+sessionId+",profileId="+selectedId,"source","urn:dss:source:sdk:android:google:tv","type","urn:dss:event:cs:user-content-actions:preference:v1:watchlist","schemaurl","https://github.bamtech.co/schema-registry/schema-registry-client-signals/blob/series/0.X.X/smithy/dss/cs/event/user-content-actions/preference/v1/watchlist.smithy","id",UUID.randomUUID().toString(),"time",time);
        byte[] body=new JSONArray(List.of(event)).toString().getBytes(StandardCharsets.UTF_8);String attempt=UUID.randomUUID().toString();long began=SystemClock.elapsedRealtime();int status=0;
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        try{
            op.add(c);c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Authorization","Bearer "+requiredText(store.read(),"accessToken","watchlist_update"));c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("User-Agent",userAgent());c.setFixedLengthStreamingMode(body.length);
            op.check();try(OutputStream output=c.getOutputStream()){output.write(body);}status=c.getResponseCode();
            log.event("watchlist_http","watchlist_update",status>=200&&status<300?"success":"failure",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"route",Diagnostics.route(url),"redirect_rejected",status>=300&&status<400,"redirect",status>=300&&status<400?Diagnostics.route(c.getHeaderField("Location")):null,"elapsed_ms",SystemClock.elapsedRealtime()-began));
            if(status<200||status>=300)throw new Failure("watchlist_update","provider_http_error",status);
            ByteArrayOutputStream response=new ByteArrayOutputStream();try(InputStream input=c.getInputStream()){byte[] buffer=new byte[4096];int n;while((n=input.read(buffer))!=-1){op.check();if(response.size()+n>128*1024)throw new Failure("watchlist_update","response_too_large",status);response.write(buffer,0,n);}}
            JSONArray ack=new JSONArray(response.toString(StandardCharsets.UTF_8.name()));boolean accepted=ack.length()>0;
            for(int i=0;i<ack.length();i++){JSONObject row=ack.optJSONObject(i);if(row==null||!row.has("error")||!row.isNull("error"))accepted=false;}
            log.event("watchlist_acknowledgement","watchlist_update",accepted?"success":"failure",op,Diagnostics.obj("ack_count",ack.length(),"accepted",accepted,"action",add?"add":"remove","opaque_context_omitted",true));
            if(!accepted)throw new Failure("watchlist_update","provider_did_not_acknowledge",status);check(expected,op);
        }catch(Exception error){log.event("watchlist_exception","watchlist_update",op.cancelled?"cancel":"failure",op,Diagnostics.obj("attempt_id",attempt,"http_status",status,"exception",Diagnostics.exception(error)));throw error;}finally{op.remove(c);c.disconnect();catalogCache.edited("watchlist");log.event("catalog_cache_invalidated","watchlist_update","success",op,Diagnostics.obj("reason","mutation_attempt_finished","request_status",status,"next_read_fresh",true));}
    }
    void signOut(Diagnostics.Operation op)throws Exception{op.check();invalidate();store.clear();log.event("local_session_removed","sign_out","success",op,Diagnostics.obj("remote_sessions_revoked",false));}
}
