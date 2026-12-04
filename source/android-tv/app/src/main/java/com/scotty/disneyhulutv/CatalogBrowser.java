package com.scotty.disneyhulutv;

import org.json.*;
import java.util.*;

/** Provider actions and metadata mapped to a plain, read-only TV browser. */
final class CatalogBrowser {
    static final int LIMIT=40;
    record FeedCursor(String title,UiData.Info info,List<Ref> remaining,Set<String> visited,Page sections){
        FeedCursor{remaining=List.copyOf(remaining);visited=Set.copyOf(visited);}
    }
    record Ref(String kind,String id,int offset,FeedCursor feed){
        Ref(String kind,String id,int offset){this(kind,id,offset,null);}
        Ref{if(!Set.of("page","set","search_set","season","deeplink","genre","feed").contains(kind)||id==null||!id.matches("[A-Za-z0-9_-]{1,200}")||offset<0||offset>1000000||kind.equals("feed")!=(feed!=null))throw new IllegalArgumentException("Invalid catalog reference");}
        @Override public String toString(){return "[catalog reference: "+kind+", offset="+offset+"]";}
    }
    record PlayRef(String resourceId,String deeplinkId,boolean linear){}
    record Row(String label,String description,Ref target,PlayRef play,UiData.Info info){Row(String label,String description,Ref target){this(label,description,target,null,UiData.Info.EMPTY);}Row(String label,String description,Ref target,PlayRef play){this(label,description,target,play,UiData.Info.EMPTY);}}
    record Page(String title,String description,List<Row> rows,Ref next,String pagination,JSONObject structure,PlayRef play,Map<String,List<Row>> genres,UiData.Info info,PlayRef trailer,WatchlistAction save,Page sections){
        Page(String title,String description,List<Row> rows,Ref next,String pagination,JSONObject structure,PlayRef play,Map<String,List<Row>> genres,UiData.Info info,PlayRef trailer,WatchlistAction save){this(title,description,rows,next,pagination,structure,play,genres,info,trailer,save,null);}
        Page(String title,String description,List<Row> rows,Ref next,String pagination,JSONObject structure,PlayRef play,Map<String,List<Row>> genres){this(title,description,rows,next,pagination,structure,play,genres,UiData.Info.EMPTY,null,null);}
        Page(String title,String description,List<Row> rows,Ref next,String pagination,JSONObject structure,PlayRef play,Map<String,List<Row>> genres,UiData.Info info,PlayRef trailer){this(title,description,rows,next,pagination,structure,play,genres,info,trailer,null);}
        Page withKind(String kind){return new Page(title,description,rows,next,pagination,structure,play,genres,info.withKind(kind),trailer,save,sections);}
        Page withSections(Page value){return new Page(title,description,rows,next,pagination,structure,play,genres,info,trailer,save,value);}
        Page append(Page following){
            List<Row> joined=new ArrayList<>(rows);Set<String> seen=new HashSet<>();for(Row row:rows)seen.add(rowKey(row));
            for(Row row:following.rows())if(row.target()==null&&row.play()==null||seen.add(rowKey(row)))joined.add(row);
            JSONObject facts=Diagnostics.obj("display_rows",joined.size(),"appended_rows",joined.size()-rows.size(),"next_page_available",following.next()!=null,"continuous_append",true,"raw_catalog_and_private_values_omitted",true);
            return new Page(title,description,List.copyOf(joined),following.next(),following.pagination(),facts,play,genres,info,trailer,save,sections);
        }
    }
    record Genres(Page menu,Map<String,Page> pages){}
    static Map<String,Row> navigation(JSONObject root){Map<String,Row> result=new LinkedHashMap<>();scanNavigation(root,result,0);return result;}
    private static String navigationLabel(JSONObject node,int depth){if(depth>2)return "";for(String key:List.of("title","label","text","name","displayText","visuals")){Object value=node.opt(key);if(value instanceof String s){for(String name:List.of("For You","Hulu","ESPN","Watchlist","Continue Watching","Disney+"))if(name.equalsIgnoreCase(s)||name.equals("For You")&&s.equalsIgnoreCase("Home"))return name;}else if(value instanceof JSONObject child){String label=navigationLabel(child,depth+1);if(!label.isEmpty())return label;}}return "";}
    private static Ref navigationTarget(JSONObject node,int depth){if(depth>4)return null;Ref target=target(node);if(target!=null)return target;if(Set.of("browse","navigate").contains(text(node,"type"))){target=reference("page",text(node,"pageId"));if(target!=null)return target;}
        for(Iterator<String> it=node.keys();it.hasNext();){Object value=node.opt(it.next());if(value instanceof JSONObject child){target=navigationTarget(child,depth+1);if(target!=null)return target;}else if(value instanceof JSONArray children)for(int i=0;i<Math.min(100,children.length());i++)if(children.optJSONObject(i)!=null){target=navigationTarget(children.optJSONObject(i),depth+1);if(target!=null)return target;}}return null;}
    private static void scanNavigation(JSONObject node,Map<String,Row> result,int depth){if(depth>10)return;String label=navigationLabel(node,0);Ref target=navigationTarget(node,0);if(!label.isEmpty()&&target!=null)result.putIfAbsent(label,new Row(label,"",target));
        for(Iterator<String> it=node.keys();it.hasNext();){Object value=node.opt(it.next());if(value instanceof JSONObject child)scanNavigation(child,result,depth+1);else if(value instanceof JSONArray children)for(int i=0;i<Math.min(100,children.length());i++)if(children.optJSONObject(i)!=null)scanNavigation(children.optJSONObject(i),result,depth+1);}}
    static JSONArray navigationStructure(JSONObject node){JSONArray result=new JSONArray();navigationStructure(node,result,"root",0);return result;}
    private static void navigationStructure(JSONObject node,JSONArray result,String path,int depth){if(depth>5||result.length()>=70)return;Set<String> allowed=Set.of("data","globalNav","navigation","items","children","links","sections","hubs","primary","secondary","navItems","title","label","text","name","displayText","visuals","actions","action","id","deeplinkId","pageId","type","style","icon","href","target","menu","menus","destinations","primaryNavigation","secondaryNavigation");List<String> keys=new ArrayList<>();node.keys().forEachRemaining(keys::add);Collections.sort(keys);List<String> safe=new ArrayList<>();for(String key:keys)safe.add(allowed.contains(key)?key:"[other_field]");result.put(Diagnostics.obj("path",path,"keys",new JSONArray(safe)));for(String key:keys){Object value=node.opt(key);String safeKey=allowed.contains(key)?key:"[other_field]";if(value instanceof JSONObject child)navigationStructure(child,result,path+"/"+safeKey,depth+1);else if(value instanceof JSONArray children&&children.optJSONObject(0)!=null)navigationStructure(children.optJSONObject(0),result,path+"/"+safeKey+"/[]",depth+1);}}
    private static String rowKey(Row row){return row.target()!=null?row.target().kind()+":"+row.target().id():row.play()!=null?String.valueOf(row.play().resourceId())+":"+row.play().deeplinkId():row.label();}
    static String referenceFingerprint(Ref ref){return ref==null?"":UUID.nameUUIDFromBytes((ref.kind()+":"+ref.id()+":"+ref.offset()).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
    static String titleFingerprint(Row row){return UUID.nameUUIDFromBytes(rowKey(row).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
    static boolean titleRow(Row row){return !row.info().kind().equals("collection")&&(row.play()!=null||row.target()!=null&&!row.info().metadata().isEmpty());}
    static List<Row> collections(Page page){return page.rows().stream().filter(r->r.info().kind().equals("collection")&&r.target()!=null&&!r.label().equalsIgnoreCase("hero")).collect(java.util.stream.Collectors.toList());}
    static Ref feed(String title,UiData.Info info,List<Ref> sources,Page sections){return new Ref("feed","feed_"+UUID.randomUUID(),0,new FeedCursor(title,info,List.copyOf(sources),Set.of(),sections));}
    static JSONArray rowStructure(List<Row> rows){JSONArray result=new JSONArray();for(Row row:rows)result.put(Diagnostics.obj("label",row.label(),"kind",row.info().kind(),"target_kind",row.target()==null?null:row.target().kind(),"target_fingerprint",referenceFingerprint(row.target()),"title_fingerprint",titleFingerprint(row),"play_action",row.play()!=null,"metadata_present",!row.info().metadata().isEmpty()));return result;}
    private final List<Row> rows=new ArrayList<>();
    private int collections,seasons,unavailable,truncated;
    private boolean studioItems;
    private boolean searchItems;

    static Page search(JSONObject root)throws JSONException{
        CatalogBrowser parser=new CatalogBrowser();parser.searchItems=true;parser.visit(root,0);
        List<Row> titles=new ArrayList<>();Set<String> seen=new HashSet<>();for(Row row:parser.rows)if((row.target()!=null||row.play()!=null)&&seen.add(titleFingerprint(row)))titles.add(row);
        List<Ref> pending=new ArrayList<>();searchPages(root,pending,0);
        Ref next=pending.isEmpty()?null:feed("Search",UiData.Info.EMPTY.withKind("search"),pending,null);
        JSONArray containers=new JSONArray();searchStructure(root,containers,0);
        JSONObject facts=Diagnostics.obj("returned_titles",titles.size(),"pending_search_sets",pending.size(),"rows",rowStructure(titles),"containers",containers,"raw_response_omitted",true);
        return new Page("Search","",List.copyOf(titles),next,"",facts,null,Map.of(),UiData.Info.EMPTY.withKind("search"),null);
    }
    private static void searchStructure(JSONObject node,JSONArray out,int depth){
        if(depth>4||out.length()>40)return;String type=text(node,"type"),style=text(UiData.object(node,"style"),"name");JSONArray items=node.optJSONArray("items");
        if(items!=null||depth==0)out.put(Diagnostics.obj("depth",depth,"type",type.matches("[A-Za-z_-]{0,60}")?type:"[other]","style",style.matches("[A-Za-z_-]{0,80}")?style:"[other]","item_count",items==null?0:items.length(),"has_pagination",node.has("pagination"),"has_visuals",node.has("visuals")));
        for(String name:List.of("containers","items")){JSONArray children=node.optJSONArray(name);if(children!=null)for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)searchStructure(child,out,depth+1);}}
    }
    private static void searchPages(JSONObject node,List<Ref> pending,int depth)throws JSONException{
        if(depth>6)return;JSONArray items=node.optJSONArray("items");JSONObject paging=node.optJSONObject("pagination");String type=text(node,"type");
        if((type.equals("set")||type.equals("searchSet"))&&paging!=null&&paging.optBoolean("hasMore",false)){Ref target=reference("search_set",text(node,"id"));if(target==null||items==null||items.length()==0)throw new JSONException("Search pagination lacks a returned reference or items");pending.add(new Ref("search_set",target.id(),items.length()));}
        for(String field:List.of("containers","items")){JSONArray children=node.optJSONArray(field);if(children!=null)for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)searchPages(child,pending,depth+1);}}
    }

    static Page parse(JSONObject root,Ref ref)throws JSONException{return parse(root,ref,false);}
    static Page parse(JSONObject root,Ref ref,boolean studioItems)throws JSONException{
        CatalogBrowser parser=new CatalogBrowser();parser.studioItems=studioItems;
        JSONObject visuals=root.optJSONObject("visuals");
        String title=label(visuals,"Browse");String description=metadata(visuals);
        UiData.Info info=UiData.read(root,ref.kind());boolean series=false;
        JSONArray containers=root.optJSONArray("containers");
        if(containers!=null)for(int i=0;i<containers.length();i++){
            JSONObject container=containers.optJSONObject(i);if(container==null)continue;
            if("details".equals(text(container,"type"))){
                JSONObject details=container.optJSONObject("visuals");
                title=label(details,title);String extra=metadata(details);if(!extra.isEmpty()&&!description.contains(extra))description+="\n\n"+extra;
                info=UiData.prefer(UiData.read(container,""),info);
            }else{if("episodes".equals(text(container,"type")))series=true;parser.visit(container,0);}
        }
        JSONArray items=root.optJSONArray("items");
        if(items!=null)for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item!=null)parser.visit(item,0);}
        boolean paged=ref.kind().equals("set")||ref.kind().equals("season")||ref.kind().equals("search_set");Ref next=null;String pagination="";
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
        facts.put("rows",rowStructure(parser.rows));
        String kind=series?"series":info.kind().equals("continue_watching")?"continue_watching":ref.kind().equals("season")?"season":playAction(root)!=null?"movie":"collection";
        return new Page(title,description,List.copyOf(parser.rows),next,pagination,facts,playAction(root),immutableGenres(genres),info.withKind(kind),trailerAction(root),saveAction(root));
    }
    private void visit(JSONObject node,int depth)throws JSONException{
        if(depth>6||rows.size()>=100){truncated++;return;}
        String type=text(node,"type");JSONObject visuals=node.optJSONObject("visuals");
        if(type.equals("episodes")){
            JSONArray values=node.optJSONArray("seasons");
            if(values!=null)for(int i=0;i<values.length();i++){
                JSONObject season=values.optJSONObject(i);if(season==null)continue;
                Ref target=reference("season",text(season,"id"));JSONObject v=season.optJSONObject("visuals");
                add(new Row(label(v,"Season"),text(v,"episodeCountDisplayText"),target,null,UiData.read(season,"season_tab")));seasons++;
            }
            return;
        }
        if(type.equals("set")){
            if(searchItems){JSONArray inline=node.optJSONArray("items");if(inline!=null)for(int i=0;i<inline.length();i++){JSONObject item=inline.optJSONObject(i);if(item!=null)visit(item,depth+1);}return;}
            Ref target=reference("set",text(node,"id"));
            UiData.Info info=UiData.read(node,"collection");JSONArray inline=node.optJSONArray("items");
            if(info.art().hero().isEmpty()&&inline!=null&&inline.optJSONObject(0)!=null)info=info.withArt(UiData.read(inline.optJSONObject(0),"").art());
            add(new Row(label(visuals,"Collection"),"Open collection",target,null,info));collections++;
            // The complete set is fetched only when explicitly selected.
            return;
        }
        JSONArray children=node.optJSONArray("items");if(children==null)children=node.optJSONArray("containers");
        if(children!=null){for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)visit(child,depth+1);}return;}
        if(visuals!=null)add(new Row(label(visuals,"Untitled item"),brief(visuals),target(node),playAction(node),UiData.read(node,studioItems?"studio":visuals.has("episodeTitle")?"episode":"title")));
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
    private static PlayRef trailerAction(JSONObject node){JSONArray actions=node.optJSONArray("actions");if(actions!=null)for(int i=0;i<actions.length();i++){JSONObject a=actions.optJSONObject(i);if(a!=null&&"trailer".equals(text(a,"type"))&&!text(a,"resourceId").isEmpty())return new PlayRef(text(a,"resourceId"),"",false);}return null;}
    private static WatchlistAction saveAction(JSONObject page){if(!page.has("infoBlock")||page.isNull("infoBlock"))return null;JSONArray actions=page.optJSONArray("actions");if(actions!=null)for(int i=0;i<actions.length();i++){JSONObject a=actions.optJSONObject(i);if(a!=null&&"modifySaves".equals(text(a,"type"))&&a.has("infoBlock")&&!a.isNull("infoBlock"))return new WatchlistAction(page.opt("infoBlock"),a.opt("infoBlock"));}return null;}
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
                Row row=new Row(label(v,"Untitled item"),brief(v),target,play,UiData.read(node,"title"));
                if(rows.size()<100&&rows.stream().noneMatch(r->sameTitle(r,row)))rows.add(row);
            }
        }
        for(String key:List.of("containers","items")){JSONArray children=node.optJSONArray(key);if(children!=null)for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)indexGenres(child,groups,depth+1);}}
    }
    private static Map<String,List<Row>> immutableGenres(Map<String,List<Row>> input){Map<String,List<Row>> result=new TreeMap<>();input.forEach((k,v)->result.put(k,List.copyOf(v)));return Collections.unmodifiableMap(result);}
    static Genres genres(List<Page> sources){
        Map<String,List<Row>> merged=new TreeMap<>();
        for(Page p:sources)p.genres().forEach((name,values)->{List<Row> rows=merged.computeIfAbsent(name,k->new ArrayList<>());for(Row row:values)if(rows.size()<100&&rows.stream().noneMatch(r->sameTitle(r,row)))rows.add(row);});
        Map<String,Page> pages=new HashMap<>();List<Row> menu=new ArrayList<>();int index=0;
        for(Map.Entry<String,List<Row>> entry:merged.entrySet()){
            String key="genre_"+index++;List<Row> rows=List.copyOf(entry.getValue());
            UiData.Info info=UiData.Info.EMPTY.withArt(rows.get(0).info().art()).withKind("genre");
            pages.put(key,new Page(entry.getKey(),"",rows,null,"",Diagnostics.obj("genre_title_count",rows.size()),null,Map.of(),info,null));
            menu.add(new Row(entry.getKey(),"",new Ref("genre",key,0),null,info));
        }
        Page root=new Page("Genres","",List.copyOf(menu),null,"",Diagnostics.obj("genre_count",menu.size()),null,Map.of(),UiData.Info.EMPTY.withKind("genres"),null);
        return new Genres(root,Map.copyOf(pages));
    }
    private static boolean sameTitle(Row a,Row b){if(a.target()!=null&&b.target()!=null)return a.target().kind().equals(b.target().kind())&&a.target().id().equals(b.target().id());return a.play()!=null&&b.play()!=null&&a.play().equals(b.play());}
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
