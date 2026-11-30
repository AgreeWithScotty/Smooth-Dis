package com.scotty.disneyhulutv;

import org.json.*;
import java.util.*;

/** A bounded, read-only catalog sample. Personalized raw responses never enter reports. */
final class CatalogData {
    record Preview(String display,JSONObject structure){}
    private int containers,items,artwork,descriptions,services,badges,actionItems;
    private final StringBuilder display=new StringBuilder();
    private int displayed;
    static Preview parse(JSONObject page)throws JSONException{
        CatalogData data=new CatalogData();JSONArray rows=page.getJSONArray("containers");
        data.containers=rows.length();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            JSONObject visuals=row.optJSONObject("visuals");
            if(data.displayed<40)data.display.append("\n").append(label(visuals,"Collection")).append("\n");
            data.visit(row,0);
        }
        if(data.items==0)data.display.append("No title items were included in this response.\n");
        if(data.items>data.displayed)data.display.append("\nShowing ").append(data.displayed).append(" of ").append(data.items).append(" returned items.\n");
        JSONObject facts=Diagnostics.obj("container_count",data.containers,"returned_item_count",data.items,"displayed_item_count",data.displayed,
            "items_with_artwork",data.artwork,"items_with_description",data.descriptions,"items_with_service_attribution",data.services,
            "items_with_badges",data.badges,"items_with_actions",data.actionItems,"response_keys",knownKeys(page),
            "sample_only",true,"raw_catalog_and_private_values_omitted",true);
        return new Preview(data.display.toString(),facts);
    }
    private void visit(JSONObject node,int depth){
        if(depth>6)return;
        JSONArray children=node.optJSONArray("items");
        if(children==null)children=node.optJSONArray("containers");
        if(children!=null){for(int i=0;i<children.length();i++){JSONObject child=children.optJSONObject(i);if(child!=null)visit(child,depth+1);}return;}
        JSONObject visuals=node.optJSONObject("visuals");if(visuals==null)return;
        items++;
        if(visuals.optJSONObject("artwork")!=null)artwork++;
        JSONObject description=visuals.optJSONObject("description");if(description!=null)descriptions++;
        if(visuals.has("serviceAttribution")&&!visuals.isNull("serviceAttribution"))services++;
        if(visuals.optJSONObject("badges")!=null)badges++;
        if(node.optJSONArray("actions")!=null&&node.optJSONArray("actions").length()>0)actionItems++;
        if(displayed>=40)return;displayed++;
        display.append("• ").append(label(visuals,"Untitled item")).append('\n');
        if(description!=null){String brief=text(description,"brief");if(!brief.isEmpty())display.append("  ").append(brief,0,Math.min(brief.length(),350)).append('\n');}
    }
    private static String label(JSONObject visuals,String fallback){String value=text(visuals,"title");if(value.isEmpty())value=text(visuals,"name");return value.isEmpty()?fallback:value;}
    private static String text(JSONObject object,String key){Object value=object==null?null:object.opt(key);return value instanceof String s?s:"";}
    private static JSONArray knownKeys(JSONObject page){
        JSONArray result=new JSONArray();for(String key:List.of("type","id","deeplinkId","visuals","actions","containers","style","refresh","personalization","infoBlock"))if(page.has(key))result.put(key);return result;
    }
}
