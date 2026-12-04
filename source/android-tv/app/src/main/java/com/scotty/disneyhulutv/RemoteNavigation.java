package com.scotty.disneyhulutv;

import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Explicit focus between screen regions. Arc Left/Right remains owned by its locked renderer. */
final class RemoteNavigation {
    private final TvUi.Stage stage;
    private final Diagnostics log;
    private View lastMenu, lastAction;
    private final List<String> menuNames=List.of("For You","Disney+","Hulu","ESPN","Watchlist","Continue Watching","Search","Settings");
    RemoteNavigation(TvUi.Stage stage,Diagnostics log){this.stage=stage;this.log=log;}
    static String name(View view){
        if(view==null)return "none";
        if(view.getContentDescription()!=null)return view.getContentDescription().toString();
        if(view instanceof TextView text)return text.getText().toString();
        return view.getClass().getSimpleName();
    }
    private boolean usable(View view){return view!=null&&view.isShown()&&view.isEnabled()&&view.isFocusable();}
    private boolean focus(View target){if(usable(target))target.requestFocus();return true;}
    private View named(String text){for(View view:stage.controls)if(usable(view)&&name(view).equals(text))return view;return null;}
    private List<View> actions(){List<View> values=new ArrayList<>();for(View view:stage.controls)if(usable(view)&&!stage.rowViews.containsValue(view)&&!"report".equals(view.getTag()))values.add(view);return values;}
    private View report(){return named("Diagnostic report");}
    private View selected(){return stage.rowViews.get(stage.selected);}
    private boolean rail(){if(stage.rail!=null&&stage.rail.current()!=null)stage.rail.returnFocus();return true;}
    private boolean horizontal(List<View> values,View current,int delta){int index=values.indexOf(current);return focus(values.get(Math.max(0,Math.min(values.size()-1,index+delta))));}
    boolean dispatch(KeyEvent event){
        if(event.getAction()!=KeyEvent.ACTION_DOWN)return false;
        int key=event.getKeyCode();if(key<KeyEvent.KEYCODE_DPAD_UP||key>KeyEvent.KEYCODE_DPAD_RIGHT)return false;
        View current=stage.findFocus();if(current==null)return false;
        View portrait=named("Active profile image");
        if(portrait!=null)return landing(current,portrait,key);
        if(stage.rail!=null)return gallery(current,key);
        if(!stage.rowViews.isEmpty())return rows(current,key);
        List<View> buttons=actions();if(buttons.isEmpty())return false;
        if(buttons.contains(current)){
            lastAction=current;
            if(key==KeyEvent.KEYCODE_DPAD_UP)return focus(report());
            if(key==KeyEvent.KEYCODE_DPAD_DOWN)return true;
            return horizontal(buttons,current,key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1);
        }
        if(current==report()&&key==KeyEvent.KEYCODE_DPAD_DOWN)return focus(usable(lastAction)?lastAction:buttons.get(0));
        return false;
    }
    private boolean landing(View current,View portrait,int key){
        List<View> menu=new ArrayList<>();for(String caption:menuNames){View item=named(caption);if(item!=null)menu.add(item);}
        View remembered=usable(lastMenu)?lastMenu:menu.isEmpty()?null:menu.get(0);
        if(menu.contains(current)){
            lastMenu=current;int index=menu.indexOf(current);
            if(key==KeyEvent.KEYCODE_DPAD_LEFT)return focus(portrait);
            if(key==KeyEvent.KEYCODE_DPAD_RIGHT)return true;
            if(key==KeyEvent.KEYCODE_DPAD_UP)return focus(index>0?menu.get(index-1):named("Sign out")!=null?named("Sign out"):named("Sign in"));
            return focus(menu.get(Math.min(menu.size()-1,index+1)));
        }
        if(current==portrait)return focus(key==KeyEvent.KEYCODE_DPAD_UP?named("Sign out")!=null?named("Sign out"):named("Sign in"):remembered);
        if(current==report()||name(current).equals("Sign in")||name(current).equals("Sign out")){
            if(key==KeyEvent.KEYCODE_DPAD_DOWN)return focus(remembered);
            if(key==KeyEvent.KEYCODE_DPAD_LEFT)return focus(current==report()?named("Sign out")!=null?named("Sign out"):named("Sign in"):portrait);
            if(key==KeyEvent.KEYCODE_DPAD_RIGHT)return focus(report());
            return true;
        }
        return false;
    }
    private boolean gallery(View current,int key){
        List<View> buttons=actions();View orb=named("Open title details");View footer=named("Collections");if(footer==null)footer=named("Genres");
        List<View> side=new ArrayList<>(buttons);side.remove(orb);side.remove(footer);
        if(stage.rail.hasFocus()){
            if(key==KeyEvent.KEYCODE_DPAD_RIGHT)return focus(orb);
            if(key==KeyEvent.KEYCODE_DPAD_LEFT)return focus(footer);
            if(key==KeyEvent.KEYCODE_DPAD_UP&&stage.rail.atStart())return focus(report());
            if(key==KeyEvent.KEYCODE_DPAD_DOWN&&stage.rail.atEnd())return focus(footer);
            return false;
        }
        if(current==orb){
            if(key==KeyEvent.KEYCODE_DPAD_LEFT)return rail();
            if(key==KeyEvent.KEYCODE_DPAD_UP)return focus(report());
            return focus(key==KeyEvent.KEYCODE_DPAD_RIGHT&&!side.isEmpty()?side.get(0):footer);
        }
        if(current==footer){
            if(key==KeyEvent.KEYCODE_DPAD_UP)return rail();
            if(key==KeyEvent.KEYCODE_DPAD_RIGHT)return focus(usable(orb)?orb:side.isEmpty()?report():side.get(0));
            return true;
        }
        if(side.contains(current)){
            int index=side.indexOf(current);
            if(key==KeyEvent.KEYCODE_DPAD_LEFT)return focus(usable(orb)?orb:footer);
            if(key==KeyEvent.KEYCODE_DPAD_UP)return focus(index==0?report():side.get(index-1));
            if(key==KeyEvent.KEYCODE_DPAD_DOWN)return focus(index+1==side.size()?footer:side.get(index+1));
            return true;
        }
        if(current==report()&&key==KeyEvent.KEYCODE_DPAD_DOWN){if(usable(orb))return focus(orb);if(stage.rail.current()!=null)return rail();return focus(footer);}
        return false;
    }
    private boolean rows(View current,int key){
        boolean arc=stage.scroller==null;List<View> extra=actions();
        if(stage.rowViews.containsValue(current)){
            if(arc){
                if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT)return false;
                return focus(key==KeyEvent.KEYCODE_DPAD_UP?report():extra.isEmpty()?report():extra.get(0));
            }
            if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT)return focus(extra.isEmpty()?report():extra.get(0));
            List<Integer> indices=new ArrayList<>(stage.rowViews.keySet());java.util.Collections.sort(indices);int at=indices.indexOf(stage.selected);
            int next=at+(key==KeyEvent.KEYCODE_DPAD_UP?-1:1);
            return next<0?focus(extra.isEmpty()?report():extra.get(0)):next>=indices.size()?true:focus(stage.rowViews.get(indices.get(next)));
        }
        if(current==report()){
            if(key==KeyEvent.KEYCODE_DPAD_DOWN)return focus(selected());
            if(key==KeyEvent.KEYCODE_DPAD_LEFT&&!extra.isEmpty())return focus(extra.get(0));
        }
        if(extra.contains(current)){
            if(key==KeyEvent.KEYCODE_DPAD_UP)return focus(selected());
            if(key==KeyEvent.KEYCODE_DPAD_DOWN)return arc?true:focus(selected());
            if(key==KeyEvent.KEYCODE_DPAD_RIGHT&&extra.indexOf(current)==extra.size()-1)return focus(report());
            return horizontal(extra,current,key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1);
        }
        return false;
    }
    void record(KeyEvent event,String before,boolean handled,long began){
        if(event.getAction()!=KeyEvent.ACTION_DOWN||event.getKeyCode()<KeyEvent.KEYCODE_DPAD_UP||event.getKeyCode()>KeyEvent.KEYCODE_DPAD_CENTER)return;
        String attempt=UUID.randomUUID().toString();int code=event.getKeyCode(),repeat=event.getRepeatCount();
        stage.post(()->log.event("remote_focus_transition","remote_navigation",handled?"success":"unhandled",null,Diagnostics.obj("attempt_id",attempt,"key_code",code,"repeat_count",repeat,"before_focus",before,"after_focus",name(stage.findFocus()),"attached",stage.isAttachedToWindow(),"selected_index",stage.selected,"elapsed_ms",SystemClock.elapsedRealtime()-began,"region",stage.rail!=null?"gallery":stage.scroller!=null?"list":stage.rowViews.isEmpty()?"actions":"arc","arc_geometry_modified",false)));
    }
}
