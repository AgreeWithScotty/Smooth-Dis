package com.scotty.disneyhulutv;

import org.json.*;
import java.util.*;

/** Presentation data from the provider; no credentials or opaque personalization payloads. */
final class UiData {
    record Art(String hero,String poster,String thumb,String logo){static final Art EMPTY=new Art("","","","");}
    record Info(Art art,String summary,String metadata,List<String> genres,String badge,String service,String credits,int episode,long duration,double progress,long remaining,String kind,WatchTime watch){
        Info(Art art,String summary,String metadata,List<String> genres,String badge,String service,String credits,int episode,long duration,double progress,long remaining,String kind){this(art,summary,metadata,genres,badge,service,credits,episode,duration,progress,remaining,kind,WatchTime.provider(duration,progress,remaining));}
        static final Info EMPTY=new Info(Art.EMPTY,"","",List.of(),"","","",0,0,-1,-1,"");
        Info withKind(String value){return new Info(art,summary,metadata,genres,badge,service,credits,episode,duration,progress,remaining,value,watch);}
        Info withArt(Art value){return new Info(value,summary,metadata,genres,badge,service,credits,episode,duration,progress,remaining,kind,watch);}
        Info withPlayback(PlaybackProgress.State state){return new Info(art,summary,metadata,genres,badge,service,credits,episode,duration>0?duration:state.duration(),state.completed()?100:Math.min(99,100.0*state.position()/state.duration()),state.completed()?0:Math.max(0,(state.duration()-state.position())/1000),kind,WatchTime.local(state));}
    }
    static Info read(JSONObject node,String kind){
        if(text(object(node,"style"),"name").contains("continue_watching"))kind="continue_watching";
        JSONObject v=node.optJSONObject("visuals");if(v==null)return Info.EMPTY.withKind(kind);
        JSONObject meta=v.optJSONObject("metastringParts"),description=v.optJSONObject("description");
        List<String> genres=list(object(meta,"genres").optJSONArray("values")),parts=new ArrayList<>();
        String rating=text(object(object(meta,"ratingInfo"),"rating"),"text");if(!rating.isEmpty())parts.add(rating);
        JSONObject years=object(meta,"releaseYearRange");String start=scalar(years,"startYear"),end=scalar(years,"endYear");if(!start.isEmpty())parts.add(start+(!end.isEmpty()&&!end.equals(start)?"–"+end:""));
        long duration=object(meta,"runtime").optLong("runtimeMs",v.optLong("durationMs",0));if(duration>0)parts.add(duration>=3600000?(duration/3600000)+"h "+(duration/60000%60)+"m":(duration/60000)+"m");
        JSONArray flags=object(meta,"audioVisual").optJSONArray("flags");if(flags!=null)for(int i=0;i<Math.min(8,flags.length());i++){
            Object value=flags.opt(i);String flag=value instanceof String s?s:value instanceof JSONObject o?first(o,"displayText","value"):"";if(!flag.isEmpty())parts.add(formatFlag(flag));
        }
        String summary=first(description,"full","medium","brief"),badge="";JSONObject badges=v.optJSONObject("badges");
        if(badges!=null)for(String slot:List.of("slot2","slot1","slot3")){badge=first(badges.optJSONObject(slot),"brief","full","displayTextTts");if(!badge.isEmpty())break;}
        String service=display(v.opt("serviceAttribution"));if(service.isEmpty())service=text(object(v,"networkAttribution"),"ttsText");
        List<String> credits=new ArrayList<>();for(String key:List.of("creator","director","cast")){String credit=display(v.opt(key));if(!credit.isEmpty())credits.add((key.equals("cast")?"With ":key.equals("creator")?"Created by ":"Directed by ")+credit);}
        JSONObject progress=node.optJSONObject("progress");double percentage=progress==null?-1:progress.optDouble("progressPercentage",-1);if(!Double.isFinite(percentage)||percentage<0||percentage>100)percentage=-1;
        long remaining=progress==null?-1:progress.optLong("secondsRemaining",-1);
        return new Info(kind.equals("studio")?studioArt(v):art(v),summary,String.join("  ·  ",parts),List.copyOf(genres),badge,service,String.join("\n",credits),v.optInt("episodeNumber",0),duration,percentage,remaining,kind);
    }
    static Info prefer(Info first,Info fallback){
        Art a=first.art(),b=fallback.art();return new Info(new Art(pick(a.hero(),b.hero()),pick(a.poster(),b.poster()),pick(a.thumb(),b.thumb()),pick(a.logo(),b.logo())),pick(first.summary(),fallback.summary()),pick(first.metadata(),fallback.metadata()),first.genres().isEmpty()?fallback.genres():first.genres(),pick(first.badge(),fallback.badge()),pick(first.service(),fallback.service()),pick(first.credits(),fallback.credits()),first.episode()>0?first.episode():fallback.episode(),first.duration()>0?first.duration():fallback.duration(),first.progress()>=0?first.progress():fallback.progress(),first.remaining()>=0?first.remaining():fallback.remaining(),pick(first.kind(),fallback.kind()),first.watch().known()?first.watch():fallback.watch());
    }
    private static Art art(JSONObject v){return art(v,false);}
    private static Art art(JSONObject v,boolean studio){
        JSONObject artwork=object(v,"artwork"),standard=object(artwork,"standard");
        String hero=image(standard,List.of("background_details","background","hero_collection","thumbnail","tile"),List.of("1.00","1.33","1.78"),900,!studio);
        String thumb=image(standard,List.of("thumbnail","tile","watermark"),List.of("1.78","1.33","1.00"),480,!studio);
        String poster=image(standard,List.of("tile","thumbnail","watermark"),List.of("0.71","0.75","0.80","1.00","1.78"),400,!studio);
        String logo=image(standard,List.of("logo","title_treatment"),List.of("2.00","1.78","3.32","3.00","1.00"),500);
        for(String name:List.of("hero","brand","up_next"))if(hero.isEmpty())hero=image(object(artwork,name),List.of("background","tile"),List.of("1.78","1.00"),900,!studio);
        return new Art(pick(hero,thumb),pick(poster,thumb),pick(thumb,hero),logo);
    }
    private static Art studioArt(JSONObject visuals){
        Art base=art(visuals,true);JSONObject artwork=object(visuals,"artwork");
        String logo=base.logo(),hero=base.hero(),thumb=base.thumb();
        for(String group:List.of("brand","network","hero")){
            JSONObject art=object(artwork,group);
            if(logo.isEmpty())logo=image(art,List.of("logo","title_treatment"),List.of("2.00","1.78","3.32","3.00","1.00"),500);
            if(hero.isEmpty())hero=image(art,List.of("background","tile"),List.of("1.00","1.33","1.78"),900);
            if(thumb.isEmpty())thumb=image(art,List.of("tile","thumbnail"),List.of("1.78","1.00","1.33"),480);
        }
        if(logo.isEmpty())logo=image(object(object(visuals,"networkAttribution"),"artwork"),List.of("logo"),List.of("2.00","1.78","1.00"),500);
        if(logo.isEmpty())logo=image(object(object(object(visuals,"networkAttribution"),"artwork"),"brand"),List.of("logo"),List.of("2.00","1.78","1.00"),500);
        return new Art(pick(hero,thumb),pick(base.poster(),thumb),thumb,logo);
    }
    private static String image(JSONObject standard,List<String> types,List<String> ratios,int width){
        return image(standard,types,ratios,width,false);
    }
    private static String image(JSONObject standard,List<String> types,List<String> ratios,int width,boolean opaque){
        for(String type:types)for(String ratio:ratios){JSONObject image=object(object(standard,type),ratio);String url=first(image,"url","href");if(PlaybackPlan.https(url))return sizedImage(url,width,opaque);
            String id=text(image,"imageId");if(id.matches("[A-Za-z0-9_-]{1,250}"))return sizedImage("https://disney.images.edge.bamgrid.com/ripcut-delivery/v2/variant/disney/"+id+"/scale?width="+width,width,opaque);
            JSONObject nested=object(object(image,"default"),"image");url=text(nested,"url");if(PlaybackPlan.https(url))return sizedImage(url,width,opaque);
        }return "";
    }
    /** Only transform the existing unsigned Disney scale route; preserve all other URLs. */
    private static String sizedImage(String address,int width,boolean opaque){
        try{
            java.net.URI uri=new java.net.URI(address);String path=uri.getRawPath(),query=uri.getRawQuery();
            if(!"disney.images.edge.bamgrid.com".equals(uri.getHost())||path==null||!path.matches("/ripcut-delivery/v[12]/variant/[A-Za-z0-9_-]+/[A-Za-z0-9_-]+/scale")||uri.getRawFragment()!=null)return address;
            List<String> retained=new ArrayList<>();int target=width;
            if(query!=null)for(String parameter:query.split("&")){
                String[] pair=parameter.split("=",2);String key=java.net.URLDecoder.decode(pair[0],java.nio.charset.StandardCharsets.UTF_8.name()).toLowerCase(Locale.ROOT);
                if(key.contains("sign")||key.contains("token")||key.equals("policy")||key.contains("expires")||key.equals("key-pair-id"))return address;
                if(key.equals("height"))return address;
                if(key.equals("width")){if(pair.length==2&&pair[1].matches("[0-9]{1,5}"))target=width;continue;}
                if((opaque||width==500)&&key.equals("format"))continue;retained.add(parameter);
            }
            retained.add("width="+Math.max(1,target));if(opaque)retained.add("format=jpeg");else if(width==500)retained.add("format=png");
            return uri.getScheme()+"://"+uri.getRawAuthority()+path+"?"+String.join("&",retained);
        }catch(Exception ignored){return address;}
    }
    static JSONObject object(JSONObject parent,String key){JSONObject result=parent==null?null:parent.optJSONObject(key);return result==null?new JSONObject():result;}
    static String text(JSONObject parent,String key){Object value=parent==null?null:parent.opt(key);return value instanceof String s?s:"";}
    private static String first(JSONObject object,String... keys){for(String key:keys){String s=text(object,key);if(!s.isEmpty())return s;}return "";}
    private static String scalar(JSONObject o,String key){Object value=o.opt(key);return value instanceof String||value instanceof Number?String.valueOf(value):"";}
    private static String display(Object value){if(value instanceof String s)return s;if(value instanceof JSONObject o)return first(o,"displayText","text","ttsText","name");if(value instanceof JSONArray a)return String.join(", ",list(a));return "";}
    private static List<String> list(JSONArray array){List<String> values=new ArrayList<>();if(array!=null)for(int i=0;i<Math.min(30,array.length());i++){String value=display(array.opt(i));if(!value.isEmpty())values.add(value);}return values;}
    private static String pick(String a,String b){return a.isEmpty()?b:a;}
    private static String formatFlag(String flag){return switch(flag.toLowerCase(Locale.ROOT).replace("_","").replace("-","").replace(" ","")){case "threedimensional"->"3D";case "uhd"->"4K";case "hd"->"HD";case "dolbyvision"->"Dolby Vision";case "hdr10plus"->"HDR10+";case "hdr10"->"HDR10";case "dolby51"->"5.1";case "closedcaptions"->"CC";case "audiodescription"->"AD";default->flag.replace('_',' ');};}
}
