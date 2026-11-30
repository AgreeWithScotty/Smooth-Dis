package com.scotty.disneyhulutv;

import org.json.*;
import java.util.*;

/** Provider actions and metadata mapped to a plain, read-only TV browser. */
final class CatalogBrowser {
    static final int LIMIT=40;
    record Ref(String kind,String id,int offset){
        Ref{if(!Set.of("page","set","season","deeplink","genre").contains(kind)||id==null||!id.matches("[A-Za-z0-9_-]{1,200}")||offset<0||offset>1000000)throw new IllegalArgumentException("Invalid catalog reference");}
    }
    record PlayRef(String resourceId,String deeplinkId,boolean linear){}
    record Row(String label,String description,Ref target,PlayRef play){Row(String label,String description,Ref target){this(label,description,target,null);}}
    record Page(String title,String description,List<Row> rows,Ref next,String pagination,JSONObject structure,PlayRef play,Map<String,List<Row>> genres){}
    record Genres(Page menu,Map<String,Page> pages){}
    private final List<Row> rows=new ArrayList<>();
    private int collections,seasons,unavailable,truncated;

    static Page parse(JSONObject root,Ref ref)throws JSONException{
        CatalogBrowser parser=new CatalogBrowser();
        JSONObject visuals=root.optJSONObject("visuals");
        String title=label(visuals,"Browse");String description=metadata(visuals);
        JSONArray containers=root.optJSONArray("containers");
        if(containers!=null)for(int i=0;i<containers.length();i++){
            JSONObject container=containers.optJSONObject(i);if(container==null)continue;
            if("details".equals(text(container,"type"))){
                JSONObject details=container.optJSONObject("visuals");
                title=label(details,title);String extra=metadata(details);if(!extra.isEmpty()&&!description.contains(extra))description+="\n\n"+extra;
            }else parser.visit(container,0);
        }
        JSONArray items=root.optJSONArray("items");
        if(items!=null)for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item!=null)parser.visit(item,0);}
        boolean paged=ref.kind().equals("set")||ref.kind().equals("season");Ref next=null;String pagination="";
        JSONObject paging=root.optJSONObject("pagination");
        boolean known=paging!=null&&paging.opt("hasMore") instanceof Boolean;
        if(paged){
            if(!known)pagination="Disney did not supply pagination information; this response may be incomplete.";
            else if(paging.getBoolean("hasMore")){
                if(items==null||items.length()==0)throw new JSONException("More pages declared without items");
                next=new Ref(ref.kind(),ref.id(),ref.offset()+items.length());pagination="More items are available.";
            }else pagination="End of the returned collection.";
        }
        JSONObject facts=Diagnostics.obj("response_has_visuals",visuals!=null,"response_has_containers",containers!=null,
            "response_has_items",items!=null,"returned_items",items==null?0:items.length(),"display_rows",parser.rows.size(),
            "collection_rows",parser.collections,"season_rows",parser.seasons,"rows_without_browse_action",parser.unavailable,
            "bounded_rows_or_depth",parser.truncated,"pagination_known",known,"next_page_available",next!=null,
            "request_offset",ref.offset(),"request_limit",paged?LIMIT:20,"raw_catalog_and_private_values_omitted",true);
        Map<String,List<Row>> genres=new TreeMap<>();indexGenres(root,genres,0);
        facts.put("genre_count",genres.size());
        return new Page(title,description,List.copyOf(parser.rows),next,pagination,facts,playAction(root),immutableGenres(genres));
    }
    private void visit(JSONObject node,int depth)throws JSONException{
        if(depth>6||rows.size()>=100){truncated++;return;}
        String type=text(node,"type");JSONObject visuals=node.optJSONObject("visuals");
        if(type.equals("episodes")){
            JSONArray values=node.optJSONArray("seasons");
            if(values!=null)for(int i=0;i<values.length();i++){
                JSONObject season=values.optJSONObject(i);if(season==null)continue;
                Ref target=reference("season",text(season,"id"));JSONObject v=season.optJSONObject("visuals");
                add(new Row(label(v,"Season"),text(v,"episodeCountDisplayText"),target));seasons++;
            }
            return;
        }
        if(type.equals("set")){
            Ref target=reference("set",text(node,"id"));
            add(new Row(label(visuals,"Collection"),"Open collection",target));collections++;
            // The complete set is fetched only when explicitly selected.
            return;
        }
        JSONArray children=node.optJSONArray("items");if(children==null)children=node.optJSONArray("containers");
        if(children!=null){for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)visit(child,depth+1);}return;}
        if(visuals!=null)add(new Row(label(visuals,"Untitled item"),brief(visuals),target(node),playAction(node)));
    }
    private void add(Row row){if(rows.size()>=100){truncated++;return;}rows.add(row);if(row.target()==null)unavailable++;}
    private static Ref target(JSONObject node){
        Ref browse=findAction(node.optJSONArray("actions"),"browse","pageId","page",0);if(browse!=null)return browse;
        Ref deep=reference("deeplink",text(node,"deeplinkId"));if(deep!=null)return deep;
        return findAction(node.optJSONArray("actions"),"playback","deeplinkId","deeplink",0);
    }
    private static Ref findAction(JSONArray actions,String type,String field,String kind,int depth){
        if(actions==null||depth>4)return null;
        for(int i=0;i<actions.length();i++){
            JSONObject action=actions.optJSONObject(i);if(action==null)continue;
            if(type.equals(text(action,"type"))){Ref result=reference(kind,text(action,field));if(result!=null)return result;}
            Ref nested=findAction(action.optJSONArray("actions"),type,field,kind,depth+1);if(nested!=null)return nested;
        }return null;
    }
    private static Ref reference(String kind,String id){return id.matches("[A-Za-z0-9_-]{1,200}")?new Ref(kind,id,0):null;}
    static PlayRef playAction(JSONObject node){return playAction(node.optJSONArray("actions"),0);}
    private static PlayRef playAction(JSONArray actions,int depth){
        if(actions==null||depth>4)return null;
        for(int i=0;i<actions.length();i++){
            JSONObject a=actions.optJSONObject(i);if(a==null)continue;
            if("playback".equals(text(a,"type"))){
                String resource=text(a,"resourceId"),deep=text(a,"deeplinkId");
                if(!resource.isEmpty()||deep.matches("[A-Za-z0-9_-]{1,200}"))return new PlayRef(resource,deep,"linear".equals(text(a,"contentType")));
            }
            // Upsell/modal actions are not authorization to start playback.
        }return null;
    }
    private static void indexGenres(JSONObject node,Map<String,List<Row>> groups,int depth){
        if(depth>8||groups.size()>100)return;
        JSONObject v=node.optJSONObject("visuals"),meta=v==null?null:v.optJSONObject("metastringParts");
        JSONObject g=meta==null?null:meta.optJSONObject("genres");JSONArray values=g==null?null:g.optJSONArray("values");
        if(values!=null){
            Ref target=target(node);PlayRef play=playAction(node);
            if(target!=null||play!=null)for(int i=0;i<values.length();i++){
                Object value=values.opt(i);if(!(value instanceof String name)||name.isBlank()||name.length()>150)continue;
                List<Row> rows=groups.computeIfAbsent(name,k->new ArrayList<>());
                Row row=new Row(label(v,"Untitled item"),brief(v),target,play);
                if(rows.size()<200&&!rows.contains(row))rows.add(row);
            }
        }
        for(String key:List.of("containers","items")){JSONArray children=node.optJSONArray(key);if(children!=null)for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)indexGenres(child,groups,depth+1);}}
    }
    private static Map<String,List<Row>> immutableGenres(Map<String,List<Row>> input){Map<String,List<Row>> result=new TreeMap<>();input.forEach((k,v)->result.put(k,List.copyOf(v)));return Collections.unmodifiableMap(result);}
    static Genres genres(List<Page> sources){
        Map<String,List<Row>> merged=new TreeMap<>();
        for(Page p:sources)p.genres().forEach((name,values)->{List<Row> rows=merged.computeIfAbsent(name,k->new ArrayList<>());for(Row row:values)if(rows.size()<200&&!rows.contains(row))rows.add(row);});
        Map<String,Page> pages=new HashMap<>();List<Row> menu=new ArrayList<>();int index=0;
        for(Map.Entry<String,List<Row>> entry:merged.entrySet()){
            String key="genre_"+index++;List<Row> rows=List.copyOf(entry.getValue());
            pages.put(key,new Page(entry.getKey(),"Titles returned for this profile",rows,null,"",Diagnostics.obj("genre_title_count",rows.size()),null,Map.of()));
            menu.add(new Row(entry.getKey()+" ("+rows.size()+")","",new Ref("genre",key,0)));
        }
        Page root=new Page("Genres","Choose a genre",List.copyOf(menu),null,"",Diagnostics.obj("genre_count",menu.size()),null,Map.of());
        return new Genres(root,Map.copyOf(pages));
    }
    static String label(JSONObject v,String fallback){for(String key:List.of("episodeTitle","title","name")){String value=text(v,key);if(!value.isEmpty())return value;}return fallback;}
    private static String brief(JSONObject v){JSONObject d=v==null?null:v.optJSONObject("description");String value=text(d,"brief");return value.length()>500?value.substring(0,500)+"…":value;}
    private static String metadata(JSONObject v){
        if(v==null)return "";List<String> lines=new ArrayList<>();JSONObject d=v.optJSONObject("description");
        for(String key:List.of("full","medium","brief")){String s=text(d,key);if(!s.isEmpty()){lines.add(s.length()>8000?s.substring(0,8000)+"…":s);break;}}
        JSONObject meta=v.optJSONObject("metastringParts");
        if(meta!=null){
            JSONObject genres=meta.optJSONObject("genres");String g=strings(genres==null?null:genres.optJSONArray("values"));if(!g.isEmpty())lines.add("Genres: "+g);
            JSONObject years=meta.optJSONObject("releaseYearRange");if(years!=null){String start=scalar(years,"startYear"),end=scalar(years,"endYear");if(!start.isEmpty())lines.add("Year: "+start+(!end.isEmpty()&&!end.equals(start)?"–"+end:""));}
            JSONObject rating=meta.optJSONObject("ratingInfo");String r=text(rating==null?null:rating.optJSONObject("rating"),"text");if(!r.isEmpty())lines.add("Content rating: "+r);
            JSONObject runtime=meta.optJSONObject("runtime");long ms=runtime==null?0:runtime.optLong("runtimeMs",0);if(ms==0)ms=v.optLong("durationMs",0);if(ms>0)lines.add("Runtime: "+(ms/60000)+" min");
            JSONObject av=meta.optJSONObject("audioVisual");String flags=strings(av==null?null:av.optJSONArray("flags"));if(!flags.isEmpty())lines.add("Title formats reported: "+flags);
        }
        String network=text(v.optJSONObject("networkAttribution"),"ttsText");if(!network.isEmpty())lines.add("Network: "+network);
        if(v.has("serviceAttribution")&&!v.isNull("serviceAttribution")){Object s=v.opt("serviceAttribution");lines.add(s instanceof String?"Service: "+s:"Service attribution available from Disney");}
        if(v.optJSONObject("artwork")!=null)lines.add("Artwork variants supplied");
        return String.join("\n\n",lines);
    }
    private static String scalar(JSONObject o,String key){Object value=o.opt(key);return value instanceof String||value instanceof Number?value.toString():"";}
    private static String strings(JSONArray a){List<String> values=new ArrayList<>();if(a!=null)for(int i=0;i<Math.min(a.length(),30);i++){Object v=a.opt(i);if(v instanceof String s)values.add(s);}return String.join(", ",values);}
    private static String text(JSONObject o,String key){Object value=o==null?null:o.opt(key);return value instanceof String s?s:"";}
}
