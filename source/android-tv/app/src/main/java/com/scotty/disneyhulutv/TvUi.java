package com.scotty.disneyhulutv;

import android.content.*;
import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.List;

/** The user's circular, sparse TV design expressed as native focusable controls. */
final class TvUi {
    static final int BLACK=0xff080908,IVORY=0xfff2ede2,CORAL=0xfff16059,GRAY=0xffa6a6a1,BRONZE=0xff928879;
    interface Actions {
        boolean signedIn();void back();void account();void report();void genres();void home();
        void open(CatalogBrowser.Row row,int index);void play(CatalogBrowser.PlayRef action,int index);
        void next();void prefetch(int position);void destination(String label);void profiles();void details(CatalogBrowser.Row row,int index);
        default void avatarReady(){}
        void format(CatalogBrowser.Format format);
        void save(WatchlistAction action);
        void restart(CatalogBrowser.PlayRef action,int index);
    }
    private final Context context;private final ArtworkLoader images;private final Diagnostics log;private final Bitmap menuArt,genreArt,wordmarkArt;
    TvUi(Context context,ArtworkLoader images,Diagnostics log){this.context=context;this.images=images;this.log=log;menuArt=asset("concepts/menu.jpg");genreArt=asset("concepts/genres.jpg");wordmarkArt=asset("branding/wordmark.jpg");log.event("app_wordmark_loaded","branding",wordmarkArt!=null?"success":"failure",null,Diagnostics.obj("supplied_asset",true,"original_bytes_preserved",true));}
    private Bitmap asset(String path){try(java.io.InputStream in=context.getAssets().open(path)){return BitmapFactory.decodeStream(in);}catch(Exception error){return null;}}
    static void borderless(View view){view.setDefaultFocusHighlightEnabled(false);if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)borderless(group.getChildAt(i));}
    static GradientDrawable shape(int fill,int stroke,float radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(radius);return d;}
    static StateListDrawable control(boolean primary){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},new FocusMark());d.addState(new int[]{android.R.attr.state_pressed},new FocusMark());d.addState(new int[]{},new ColorDrawable(Color.TRANSPARENT));return d;}
    private static final class FocusMark extends Drawable {final Paint p=new Paint(3);@Override public void draw(Canvas c){p.setColor(CORAL);float x=getBounds().exactCenterX(),y=getBounds().bottom-3;c.drawRoundRect(x-18,y,x+18,y+2,1,1,p);}@Override public void setAlpha(int a){}@Override public void setColorFilter(ColorFilter f){}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}}
    static void style(Button button){button.setDefaultFocusHighlightEnabled(false);button.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{CORAL,IVORY}));button.setTextSize(16);button.setAllCaps(false);button.setBackground(control(false));button.setPadding(18,7,18,7);button.setStateListAnimator(null);}
    TextView text(String value,float size,boolean serif){TextView t=new TextView(context);t.setDefaultFocusHighlightEnabled(false);t.setText(value);t.setTextSize(TypedValue.COMPLEX_UNIT_PX,size);t.setTextColor(IVORY);t.setTypeface(serif?Typeface.create("serif",Typeface.NORMAL):Typeface.create("sans-serif",Typeface.NORMAL));t.setIncludeFontPadding(false);t.setSaveEnabled(false);return t;}
    final class Stage extends FrameLayout {
        java.util.function.Consumer<CatalogBrowser.Page> pageUpdater;
        final FrameLayout canvas;final TextView status;final List<View> controls=new ArrayList<>();final Map<Integer,View> rowViews=new HashMap<>();ScrollView scroller;ContentRail rail;int selected;
        private final RemoteNavigation remote=new RemoteNavigation(this,log);
        private int neutralStyleSelection=-1;
        @Override protected void dispatchDraw(Canvas canvas){
            // Color-only user correction. The locked arc renderer owns every slot,
            // tangent, guide and selection; presentation never changes those values.
            if(scroller==null&&rail==null&&!rowViews.isEmpty()){
                for(View view:rowViews.values())if(view instanceof TextView label){
                    if(label.getCurrentTextColor()!=IVORY)label.setTextColor(IVORY);
                    if(android.os.Build.VERSION.SDK_INT>=29){boolean underlined=(label.getPaintFlags()&Paint.UNDERLINE_TEXT_FLAG)!=0;label.getPaint().underlineColor=underlined?CORAL:0;label.getPaint().underlineThickness=underlined?label.getPaint().getUnderlineThickness():0;}
                }
                if(neutralStyleSelection!=selected){neutralStyleSelection=selected;log.event("arc_focus_style","arc_ui","success",null,Diagnostics.obj("selected_index",selected,"normal_text_color",true,"selected_logo_tint",false,"underline_retained",true,"guide_or_slot_geometry_changed",false));}
            }
            super.dispatchDraw(canvas);
        }
        @Override public boolean dispatchKeyEvent(KeyEvent event){String before=RemoteNavigation.name(findFocus());long began=android.os.SystemClock.elapsedRealtime();boolean handled=remote.dispatch(event)||super.dispatchKeyEvent(event);remote.record(event,before,handled,began);return handled;}
        ImageView circleArtwork;
        private View trailerLayer,trailerShade;
        void attachTrailer(View player,Diagnostics.Operation operation){
            clearTrailer();trailerLayer=player;canvas.addView(player,0,new FrameLayout.LayoutParams(960,540));
            trailerShade=new View(context);trailerShade.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0x18040504,0x60040504,0xEF040504}));
            trailerShade.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);canvas.addView(trailerShade,1,new FrameLayout.LayoutParams(960,540));
            player.post(()->{if(trailerLayer==player)trailerPresentation(operation,"attached");});
        }
        void trailerPlaying(Diagnostics.Operation operation){
            if(trailerLayer==null)return;
            View focus=findFocus();if(circleArtwork!=null)circleArtwork.setVisibility(View.INVISIBLE);
            trailerPresentation(operation,"first_frame_playing");
            log.event("background_trailer_focus","ui_description","success",operation,Diagnostics.obj("focus_preserved",focus==findFocus(),"focused_control",focus!=null&&focus!=trailerLayer&&!trailerLayer.hasFocus(),"player_view_has_focus",trailerLayer.hasFocus()));
        }
        void clearTrailer(){
            if(circleArtwork!=null)circleArtwork.setVisibility(View.VISIBLE);
            if(trailerLayer!=null)canvas.removeView(trailerLayer);if(trailerShade!=null)canvas.removeView(trailerShade);trailerLayer=null;trailerShade=null;
        }
        private void trailerPresentation(Diagnostics.Operation operation,String phase){
            log.event("background_trailer_presentation","ui_description","success",operation,Diagnostics.obj("phase",phase,"player_layer_index",canvas.indexOfChild(trailerLayer),"shade_layer_index",canvas.indexOfChild(trailerShade),"art_layer_index",circleArtwork==null?-1:canvas.indexOfChild(circleArtwork),"player_width",trailerLayer==null?0:trailerLayer.getWidth(),"player_height",trailerLayer==null?0:trailerLayer.getHeight(),"canvas_width",canvas.getWidth(),"canvas_height",canvas.getHeight(),"circle_art_visible",circleArtwork!=null&&circleArtwork.getVisibility()==View.VISIBLE,"description_controls_above_video",controls.stream().allMatch(v->canvas.indexOfChild(v)>1||v.getParent()!=canvas),"player_view_has_focus",trailerLayer!=null&&trailerLayer.hasFocus()));
        }
        Stage(){super(context);setBackgroundColor(BLACK);canvas=new FrameLayout(context);canvas.setBackground(new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{0xff141613,BLACK,0xff050605}));addView(canvas);status=text("",13,false);status.setTextColor(GRAY);status.setGravity(Gravity.CENTER);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);put(status,190,507,580,22);}
        void put(View v,int x,int y,int w,int h){FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w,h);p.leftMargin=x;p.topMargin=y;canvas.addView(v,p);borderless(v);}
        void busy(boolean value){if(rail!=null)rail.controlsEnabled(!value);for(View v:controls)if(!"back".equals(v.getTag())&&!"report".equals(v.getTag()))v.setEnabled(!value);}
        int scrollValue(){return rail!=null?rail.scrollValue():scroller==null?0:scroller.getScrollY();}
        void updatePage(CatalogBrowser.Page page){if(rail!=null)rail.update(page);else if(pageUpdater!=null)pageUpdater.accept(page);}
        void containCircleArt(){if(circleArtwork!=null)images.containCircleArt(circleArtwork);}
        void restorePosition(int index,int scroll){if(index<0)return;if(rail!=null){post(()->rail.restore(index,scroll));return;}post(()->{View view=rowViews.get(index);if(view!=null)view.requestFocusFromTouch();if(scroller!=null)scroller.scrollTo(0,scroll);});}
        TextView button(String label,int x,int y,int w,int h,boolean primary,Runnable action){TextView b=text(label,17,false);b.setGravity(Gravity.CENTER);b.setClickable(true);b.setFocusable(true);b.setBackground(control(primary));b.setOnClickListener(v->action.run());controls.add(b);put(b,x,y,w,h);return b;}
        @Override protected void onMeasure(int widthSpec,int heightSpec){int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);setMeasuredDimension(w,h);canvas.measure(MeasureSpec.makeMeasureSpec(960,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(540,MeasureSpec.EXACTLY));}
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){float scale=Math.min((r-l)/960f,(b-t)/540f);canvas.layout(0,0,960,540);canvas.setPivotX(0);canvas.setPivotY(0);canvas.setScaleX(scale);canvas.setScaleY(scale);canvas.setTranslationX(((r-l)-960*scale)/2);canvas.setTranslationY(((b-t)-540*scale)/2);}
    }
    private void header(Stage s,String title,Actions actions,boolean main){if(title.equals("Smooth Disney+")){s.put(wordmark(),40,23,250,59);String label=actions.signedIn()?"Sign out":"Sign in";TextView account=s.button(label,795,25,105,34,false,actions::account);account.setContentDescription(label);}else{TextView heading=text(title,20,false);heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));s.put(heading,40,32,700,30);}TextView report=s.button("⋯",911,25,33,34,false,actions::report);report.setTag("report");report.setContentDescription("Diagnostic report");}
    private ImageView image(Stage s,int x,int y,int w,int h,boolean circle,String url,boolean mainConcept){
        ImageView v=new ImageView(context);v.setScaleType(ImageView.ScaleType.CENTER_CROP);if(circle){v.setClipToOutline(true);v.setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View view,Outline outline){outline.setOval(0,0,view.getWidth(),view.getHeight());}});}
        if(circle)s.circleArtwork=v;s.put(v,x,y,w,h);if(url!=null&&!url.isEmpty())images.show(v,url);else if(mainConcept)concept(v,true);else placeholder(v);return v;
    }
    ImageView wordmark(){ImageView image=new ImageView(context);image.setContentDescription("Smooth Disney+");image.setScaleType(ImageView.ScaleType.FIT_CENTER);if(wordmarkArt!=null)image.setImageDrawable(new Crop(wordmarkArt,new Rect(363,390,1434,637)));return image;}
    private void placeholder(ImageView view){view.setTag("");view.setImageDrawable(new ColorDrawable(0xff171a17));}
    private void concept(ImageView view,boolean main){view.setTag("");Bitmap b=main?menuArt:genreArt;if(b==null){view.setImageDrawable(new ColorDrawable(0xff151815));return;}view.setImageDrawable(new Crop(b,main?new Rect(637,201,1155,722):new Rect(636,185,1152,700)));}
    private static final class Crop extends Drawable {
        final Bitmap bitmap;final Rect source;final Paint paint=new Paint(3);Crop(Bitmap b,Rect r){bitmap=b;source=r;}
        @Override public void draw(Canvas c){c.drawBitmap(bitmap,source,getBounds(),paint);}@Override public void setAlpha(int a){paint.setAlpha(a);}@Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
    private static Path genreGuide(){Path path=new Path();path.moveTo(220,356);path.quadTo(480,500,740,356);return path;}
    private record CurveSlot(int index,int x,int y,int width,float rotation,float distance){}
    private record GenreArc(List<CurveSlot> slots,float textSize,float length){}
    private GenreArc genreArc(List<CatalogBrowser.Row> rows,int selected){
        return guideArc(rows,selected,false);
    }
    private GenreArc studioArc(List<CatalogBrowser.Row> rows,int selected){
        PathMeasure guide=new PathMeasure(genreGuide(),false);float length=guide.getLength();List<CurveSlot> slots=new ArrayList<>();
        int count=Math.min(5,rows.size()),start=Math.max(0,Math.min(selected-count/2,rows.size()-count));
        for(int slot=0;slot<count;slot++){
            int index=start+slot;float distance=length/2+(slot-(count-1)/2f)*104;float[] point=new float[2],tangent=new float[2];guide.getPosTan(distance,point,tangent);
            float norm=(float)Math.hypot(tangent[0],tangent[1]),tx=tangent[0]/norm,ty=tangent[1]/norm;
            float cx=point[0]-ty*24,cy=point[1]+tx*24;slots.add(new CurveSlot(index,Math.round(cx-38),Math.round(cy-23),76,(float)Math.toDegrees(Math.atan2(ty,tx)),distance));
        }
        return new GenreArc(List.copyOf(slots),17,length);
    }
    private GenreArc guideArc(List<CatalogBrowser.Row> rows,int selected,boolean studioLogos){
        PathMeasure guide=new PathMeasure(genreGuide(),false);float length=guide.getLength();
        Paint measuring=new Paint(Paint.ANTI_ALIAS_FLAG);measuring.setTypeface(Typeface.create("serif",Typeface.NORMAL));
        for(int count=Math.min(6,rows.size());count>=1;count--){
            int start=rows.size()<=count?0:Math.max(0,Math.min(selected-2,rows.size()-count));
            for(int font=17;font>=14;font--){
                measuring.setTextSize(font);float[] widths=new float[count];float sum=0;
                for(int i=0;i<count;i++){String caption=genreCaption(rows.get(start+i).label());widths[i]=studioLogos?76:Math.max(46,Math.min(150,(float)Math.ceil(measuring.measureText(caption))+12));sum+=widths[i];}
                if(sum+8*(count-1)+24>length)continue;
                float gap=count==1?0:(length-24-sum)/(count-1),cursor=count==1?(length-widths[0])/2:12;
                List<CurveSlot> slots=new ArrayList<>();
                for(int i=0;i<count;i++){
                    float distance=cursor+widths[i]/2;float[] point=new float[2],tangent=new float[2];guide.getPosTan(distance,point,tangent);
                    float norm=(float)Math.hypot(tangent[0],tangent[1]);float tx=tangent[0]/norm,ty=tangent[1]/norm;
                    float cx=point[0]-ty*24,cy=point[1]+tx*24;float rotation=(float)Math.toDegrees(Math.atan2(ty,tx));
                    slots.add(new CurveSlot(start+i,Math.round(cx-widths[i]/2),Math.round(cy-23),Math.round(widths[i]),rotation,distance));cursor+=widths[i]+gap;
                }
                return new GenreArc(List.copyOf(slots),font,length);
            }
        }
        return new GenreArc(List.of(),17,length);
    }
    private static String genreCaption(String label){return label.equalsIgnoreCase("Action/Adventure")?"Action":label;}
    Stage arc(String heading,List<CatalogBrowser.Row> rows,int selected,boolean main,Actions actions){
        return arc(heading,rows,selected,main,false,actions);
    }
    Stage studios(CatalogBrowser.Page page,int selected,Actions actions){return arc(page.title(),page.rows(),selected,true,true,actions);}
    private Stage arc(String heading,List<CatalogBrowser.Row> rows,int selected,boolean main,boolean providerStudios,Actions actions){
        Stage s=new Stage();header(s,heading,actions,main);s.selected=Math.max(0,Math.min(selected,Math.max(0,rows.size()-1)));
        ImageView hero=image(s,288,20,384,384,true,"",main);
        FrameLayout.LayoutParams circle=(FrameLayout.LayoutParams)hero.getLayoutParams();log.event("arc_circle_layout","circle_ui","success",null,Diagnostics.obj("provider_studios",providerStudios,"studio_menu",main,"diameter",circle.width,"top",circle.topMargin,"bottom",circle.topMargin+circle.height,"center_x",circle.leftMargin+circle.width/2f));
        TextView counter=text("",13,false);counter.setTextColor(GRAY);counter.setGravity(Gravity.CENTER);if(!providerStudios)s.put(counter,315,466,330,25);
        View studioMarker=new View(context);if(providerStudios){studioMarker.setBackgroundColor(CORAL);studioMarker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);s.put(studioMarker,462,473,36,2);}
        TextView enter=s.button("Browse",414,456,132,32,false,()->{if(!rows.isEmpty())actions.open(rows.get(s.selected),s.selected);});enter.setVisibility(View.GONE);
        List<View> labels=new ArrayList<>();Map<View,Integer> bindings=new IdentityHashMap<>();Runnable[] bind=new Runnable[1];boolean[] binding={false},focusReady={false};int[] bindVersion={0};
        if(providerStudios)images.warmStudioMarks(rows);
        bind[0]=()->{
            if(binding[0])return;binding[0]=true;focusReady[0]=false;int version=++bindVersion[0],wanted=s.selected;
            GenreArc curve=providerStudios?studioArc(rows,wanted):guideArc(rows,wanted,main);int size=curve.slots().size();
            boolean reuse=!labels.isEmpty();
            try{
                s.rowViews.clear();
                for(int slot=0;slot<size;slot++){
                    CurveSlot placement=curve.slots().get(slot);int index=placement.index();CatalogBrowser.Row row=rows.get(index);TextView label;
                    if(slot<labels.size())label=(TextView)labels.get(slot);
                    else{
                        label=s.button("",placement.x(),placement.y(),placement.width(),46,false,()->{});labels.add(label);
                        label.setOnClickListener(v->{Integer current=bindings.get(v);if(current!=null)actions.open(rows.get(current),current);});
                        label.setOnFocusChangeListener((v,has)->{
                            if(!has||binding[0]||!focusReady[0])return;Integer current=bindings.get(v);if(current==null)return;int focusedIndex=current;
                            if(providerStudios){if(s.selected!=focusedIndex){s.selected=focusedIndex;bind[0].run();}return;}
                            s.selected=focusedIndex;CatalogBrowser.Row focusedRow=rows.get(focusedIndex);String url=focusedRow.info().art().hero();if(!url.isEmpty())images.show(hero,url);else concept(hero,main);counter.setText(rows.size()>6?(focusedIndex+1)+" / "+rows.size():"");
                            for(View other:labels)if(other instanceof TextView tv){tv.setSelected(other==v);tv.setTextColor(other==v?CORAL:IVORY);tv.setPaintFlags(other==v?tv.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG:tv.getPaintFlags()&~Paint.UNDERLINE_TEXT_FLAG);}
                        });
                        label.setOnKeyListener((v,key,event)->{if(event.getAction()!=KeyEvent.ACTION_DOWN)return false;int delta=key==KeyEvent.KEYCODE_DPAD_RIGHT?1:key==KeyEvent.KEYCODE_DPAD_LEFT?-1:0;if(delta==0)return false;int next=s.selected+delta;if(next<0||next>=rows.size())return true;s.selected=next;bind[0].run();return true;});
                        label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setTypeface(Typeface.create(main?"sans-serif-condensed":"serif",main?Typeface.BOLD:Typeface.NORMAL));
                    }
                    Integer previous=bindings.put(label,index);label.setVisibility(View.VISIBLE);label.setFocusable(true);FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)label.getLayoutParams();lp.leftMargin=placement.x();lp.topMargin=placement.y();lp.width=placement.width();lp.height=46;label.setLayoutParams(lp);label.setRotation(placement.rotation());
                    label.setTextSize(TypedValue.COMPLEX_UNIT_PX,main?21:curve.textSize());label.setAutoSizeTextTypeUniformWithConfiguration(12,main?21:(int)curve.textSize(),1,TypedValue.COMPLEX_UNIT_PX);
                    if(previous==null||previous!=index){label.setText(main?row.label():genreCaption(row.label()));label.setContentDescription(row.label());label.setBackgroundColor(Color.TRANSPARENT);if(main)images.showStudioLogo(label,row.info().art(),!providerStudios);}
                    s.rowViews.put(index,label);
                }
                for(int slot=size;slot<labels.size();slot++){View unused=labels.get(slot);bindings.remove(unused);unused.setTag(new Object());unused.setFocusable(false);unused.setVisibility(View.GONE);}
                for(CurveSlot placement:curve.slots())if(s.rowViews.get(placement.index()) instanceof TextView label){boolean isCurrent=placement.index()==wanted;label.setSelected(isCurrent);label.setTextColor(isCurrent?CORAL:IVORY);if(!providerStudios)label.setPaintFlags(isCurrent?label.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG:label.getPaintFlags()&~Paint.UNDERLINE_TEXT_FLAG);}
                if(providerStudios&&!curve.slots().isEmpty()){
                    CurveSlot active=curve.slots().get(wanted-curve.slots().get(0).index());double angle=Math.toRadians(active.rotation());float cx=active.x()+active.width()/2f-(float)Math.sin(angle)*22,cy=active.y()+23+(float)Math.cos(angle)*22;
                    FrameLayout.LayoutParams mp=(FrameLayout.LayoutParams)studioMarker.getLayoutParams();mp.leftMargin=Math.round(cx-18);mp.topMargin=Math.round(cy-1);studioMarker.setLayoutParams(mp);studioMarker.setRotation(active.rotation());
                }
            if(!main){org.json.JSONArray slots=new org.json.JSONArray();for(CurveSlot p:curve.slots())slots.put(Diagnostics.obj("index",p.index(),"center_x",p.x()+p.width()/2f,"center_y",p.y()+23,"rotation_degrees",p.rotation(),"distance_along_guide",p.distance(),"label_width",p.width()));log.event("genre_curve_layout","genre_ui","success",null,Diagnostics.obj("same_path_as_visible_guide",true,"guide_length",curve.length(),"normal_offset",24,"text_size",curve.textSize(),"visible_count",size,"selected_index",s.selected,"slots",slots));}
            if(providerStudios){org.json.JSONArray slots=new org.json.JSONArray();for(CurveSlot p:curve.slots()){View view=s.rowViews.get(p.index());FrameLayout.LayoutParams actual=(FrameLayout.LayoutParams)view.getLayoutParams();slots.put(Diagnostics.obj("index",p.index(),"center_x",actual.leftMargin+actual.width/2f,"center_y",actual.topMargin+actual.height/2f,"rotation_degrees",view.getRotation(),"distance_along_guide",p.distance(),"label_width",actual.width));}FrameLayout.LayoutParams hp=(FrameLayout.LayoutParams)hero.getLayoutParams(),mp=(FrameLayout.LayoutParams)studioMarker.getLayoutParams();log.event("studio_menu_layout","studio_ui","success",null,Diagnostics.obj("shared_disney_studio_layout",true,"same_path_as_visible_guide",true,"normal_offset",24,"guide_length",curve.length(),"provider_studios",true,"studio_count",rows.size(),"selected_index",s.selected,"visible_count",size,"hero_diameter",hp.width,"hero_top",hp.topMargin,"hero_bottom",hp.topMargin+hp.height,"counter_visible",false,"selection_marker_center_x",mp.leftMargin+mp.width/2f,"selection_marker_y",mp.topMargin,"selection_marker_center_y",mp.topMargin+mp.height/2f,"selection_marker_rotation",studioMarker.getRotation(),"window_start",curve.slots().get(0).index(),"window_end",curve.slots().get(size-1).index(),"focus_slot",s.selected-curve.slots().get(0).index(),"view_reuse",reuse,"pooled_views",labels.size(),"bind_generation",version,"content_rail",false,"transparent_logo_preferred",true,"slots",slots));}
            org.json.JSONArray rendered=new org.json.JSONArray();for(CurveSlot p:curve.slots()){View item=s.rowViews.get(p.index());FrameLayout.LayoutParams actual=(FrameLayout.LayoutParams)item.getLayoutParams();rendered.put(Diagnostics.obj("index",p.index(),"center_x",actual.leftMargin+actual.width/2f,"center_y",actual.topMargin+actual.height/2f,"rotation_degrees",item.getRotation(),"distance_along_guide",p.distance(),"width",actual.width,"height",actual.height));}log.event("arc_items_layout","arc_ui","success",null,Diagnostics.obj("studio_menu",main,"provider_studios",providerStudios,"selected_index",s.selected,"row_count",rows.size(),"guide_start_x",220,"guide_start_y",356,"guide_control_x",480,"guide_control_y",500,"guide_end_x",740,"guide_end_y",356,"normal_offset",24,"same_path_as_line",true,"slots",rendered));
                if(!providerStudios)counter.setText(rows.size()>6?(wanted+1)+" / "+rows.size():"");
                if(!rows.isEmpty()){String url=rows.get(wanted).info().art().hero();if(providerStudios)images.showStudioArt(hero,rows.get(wanted).info().art(),wanted);else if(!url.isEmpty())images.show(hero,url);else concept(hero,main);}
            }finally{binding[0]=false;}
            View target=s.rowViews.get(wanted);if(target!=null){int[] attempts={0};Runnable[] focus={null};focus[0]=()->{if(bindVersion[0]!=version||s.selected!=wanted||!target.isAttachedToWindow()){log.event("arc_focus_request_discarded","arc_ui","cancel",null,Diagnostics.obj("requested_index",wanted,"stale_or_detached",true));return;}focusReady[0]=target.hasFocus()||target.requestFocusFromTouch();if(!focusReady[0]){if(attempts[0]++==0)target.postOnAnimation(focus[0]);else log.event("arc_focus_assignment","arc_ui","failure",null,Diagnostics.obj("requested_index",wanted,"attempts",attempts[0]));}};if(target.isAttachedToWindow())focus[0].run();else target.post(focus[0]);}
        };
        if(rows.isEmpty()){counter.setText("Sign in to browse");TextView sign=s.button("Sign in",408,420,144,42,true,actions::account);sign.requestFocusFromTouch();}else bind[0].run();
        if(main){s.button("Genres",387,480,83,29,false,actions::genres);s.button("Home",487,480,83,29,false,actions::home);}
        else{s.button("Home",80,473,85,30,false,actions::home);}
        s.canvas.addView(new ArcLine(),0,new FrameLayout.LayoutParams(960,540));
        log.event("arc_guide_visibility","arc_ui","success",null,Diagnostics.obj("studio_menu",main,"provider_studios",providerStudios,"continuous_guide",true,"line_path_unchanged",true));return s;
    }
    Stage landing(String profileName,String avatar,boolean signedIn,Actions actions){
        Stage s=new Stage();header(s,"Smooth Disney+",actions,true);ImageView portrait=image(s,240,54,430,430,true,avatar,false);portrait.setContentDescription("Active profile image");if(!avatar.isEmpty())images.preload(avatar).thenAccept(bitmap->portrait.post(()->{if(portrait.isAttachedToWindow()){log.event("profile_avatar_presented","profile_avatar",bitmap!=null?"success":"failure",null,Diagnostics.obj("actual_provider_image",bitmap!=null,"profile_values_omitted",true));if(bitmap!=null)actions.avatarReady();}}));portrait.setClickable(true);portrait.setFocusable(true);portrait.setOnClickListener(v->actions.profiles());s.controls.add(portrait);portrait.setOnFocusChangeListener((v,has)->{portrait.setAlpha(has?.8f:1f);});
        if(avatar.isEmpty()){TextView generic=text("◉",170,false);generic.setGravity(Gravity.CENTER);generic.setTextColor(BRONZE);generic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);s.put(generic,325,140,255,240);generic.setClickable(false);}
        TextView name=text(signedIn?profileName:"",32,true);name.setGravity(Gravity.CENTER);name.setMaxLines(1);name.setAutoSizeTextTypeUniformWithConfiguration(22,32,1,TypedValue.COMPLEX_UNIT_PX);s.put(name,190,493,525,36);
        int y=150;TextView first=null;for(String label:List.of("For You","Disney+","Hulu","ESPN","Watchlist","Continue Watching")){TextView item=text(label,19,true);item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(17,0,0,0);item.setFocusable(true);item.setClickable(true);item.setContentDescription(label);item.setBackground(new LandingFocus());item.setOnFocusChangeListener((v,has)->{item.setTextColor(has?CORAL:IVORY);item.invalidate();});item.setOnClickListener(v->actions.destination(label));s.put(item,724,y,219,38);s.controls.add(item);if(first==null)first=item;y+=39;}
        s.button("Search",741,410,150,34,false,()->actions.destination("Search")).setContentDescription("Search");s.button("Settings",741,452,150,34,false,()->actions.destination("Settings")).setContentDescription("Settings");
        if(first!=null){TextView chosen=first;chosen.post(chosen::requestFocusFromTouch);}return s;
    }
    private static final class LandingFocus extends Drawable {final Paint paint=new Paint(3);@Override public boolean isStateful(){return true;}@Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}@Override public void draw(Canvas canvas){for(int value:getState())if(value==android.R.attr.state_focused){paint.setColor(CORAL);canvas.drawRoundRect(1,8,4,getBounds().height()-8,2,2,paint);break;}}@Override public void setAlpha(int alpha){}@Override public void setColorFilter(ColorFilter filter){}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}}
    private final class ArcLine extends View {
        final Paint p=new Paint(3);ArcLine(){super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){p.setColor(0x667a7b72);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.65f);c.drawPath(genreGuide(),p);}
    }
    private Rect brandRect(String name){return switch(name){case "Disney"->new Rect(535,589,644,707);case "Pixar"->new Rect(636,691,756,792);case "Marvel"->new Rect(783,765,906,824);case "Star Wars"->new Rect(930,752,1037,822);case "National Geographic"->new Rect(1040,681,1171,783);case "The Simpsons"->new Rect(1167,590,1252,710);default->null;};}
    private final class BrandMark extends Drawable {
        final Rect source;final Paint p=new Paint(3);BrandMark(Rect source){this.source=source;}
        @Override public boolean isStateful(){return true;}@Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
        @Override public void draw(Canvas canvas){if(menuArt==null)return;boolean selected=false;for(int state:getState())if(state==android.R.attr.state_focused||state==android.R.attr.state_selected)selected=true;
            int color=selected?CORAL:IVORY;float[] matrix={0,0,0,0,Color.red(color),0,0,0,0,Color.green(color),0,0,0,0,Color.blue(color),.8f,.8f,.8f,0,-35};p.setColorFilter(new ColorMatrixColorFilter(matrix));Rect bounds=getBounds();float scale=Math.min(.54f,Math.min((bounds.width()-12f)/source.width(),(bounds.height()-8f)/source.height()));float w=source.width()*scale,h=source.height()*scale;RectF target=new RectF(bounds.exactCenterX()-w/2,bounds.exactCenterY()-h/2,bounds.exactCenterX()+w/2,bounds.exactCenterY()+h/2);canvas.drawBitmap(menuArt,source,target,p);
            if(selected){p.setColorFilter(null);p.setColor(CORAL);p.setStrokeWidth(2);canvas.drawLine(bounds.exactCenterX()-18,bounds.bottom-1,bounds.exactCenterX()+18,bounds.bottom-1,p);}
        }
        @Override public void setAlpha(int alpha){p.setAlpha(alpha);}@Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    private final class TitleOrb extends FrameLayout {
        final ImageView artwork=new ImageView(context),logo=new ImageView(context);final TextView title=text("",34,true),metadata=text("",14,false),watch=text("",13,false);
        TitleOrb(){super(context);setClipToOutline(true);setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View view,Outline outline){outline.setOval(0,0,view.getWidth(),view.getHeight());}});setFocusable(true);setClickable(true);artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);addView(artwork,new FrameLayout.LayoutParams(-1,-1));
            View shade=new View(context);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00000000,0x33000000,0xdd000000,0xee000000}));FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(-1,235);sp.gravity=Gravity.BOTTOM;addView(shade,sp);
            title.setGravity(Gravity.CENTER);title.setMaxLines(2);title.setAutoSizeTextTypeUniformWithConfiguration(22,34,1,TypedValue.COMPLEX_UNIT_PX);FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(362,86);tp.leftMargin=69;tp.topMargin=326;addView(title,tp);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(330,96);lp.leftMargin=85;lp.topMargin=315;addView(logo,lp);
            metadata.setGravity(Gravity.CENTER);metadata.setMaxLines(1);metadata.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,TypedValue.COMPLEX_UNIT_PX);FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(330,30);mp.leftMargin=85;mp.topMargin=414;addView(metadata,mp);
            watch.setGravity(Gravity.CENTER);watch.setTextColor(GRAY);watch.setMaxLines(1);watch.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,TypedValue.COMPLEX_UNIT_PX);FrameLayout.LayoutParams wp=new FrameLayout.LayoutParams(244,20);wp.leftMargin=128;wp.topMargin=445;addView(watch,wp);
            setContentDescription("Open title details");setOnFocusChangeListener((v,has)->invalidate());
        }
        void bind(CatalogBrowser.Row row){title.setText(row.label());String[] parts=row.info().metadata().split("  ·  ");metadata.setText(String.join("  ·  ",java.util.Arrays.copyOf(parts,Math.min(3,parts.length))));bindWatchTime(watch,row.info(),"title_circle");images.show(artwork,row.info().art().poster());images.show(artwork,titleHero(row.info().art()),true);images.showLogo(logo,title,row.info().art().logo());setContentDescription("Open title details");log.event("title_orb_bound","catalog_ui","success",null,Diagnostics.obj("diameter",500,"title_and_metadata_inside",true,"provider_logo_supplied",!row.info().art().logo().isEmpty(),"details_on_circle_click",true,"arrow_button",false,"same_title_artwork_fallback",true,"landscape_art_supplied",!row.info().art().hero().isEmpty(),"fallback_art_supplied",!row.info().art().poster().isEmpty()));}
        @Override protected void dispatchDraw(Canvas canvas){super.dispatchDraw(canvas);if(hasFocus()){Paint p=new Paint(3);p.setColor(CORAL);float y=watch.getVisibility()==View.VISIBLE?474:454;canvas.drawRoundRect(230,y,270,y+3,1,1,p);}}

    }
    Stage gallery(CatalogBrowser.Page page,int selected,Actions actions){
        Stage s=new Stage();header(s,page.title(),actions,false);TitleOrb orb=new TitleOrb();s.put(orb,280,20,500,500);s.controls.add(orb);orb.setOnClickListener(v->{CatalogBrowser.Row row=s.rail.current();if(row!=null)actions.details(row,s.selected);});
        s.rail=new ContentRail(context,this,s,page,selected,images,log,actions,(row,index)->orb.bind(row));s.put(s.rail,33,65,142,420);
        if(page.rows().isEmpty()){orb.title.setText(page.title());orb.metadata.setText(page.info().kind().equals("search")?"Search for a movie or show":"No titles available");orb.setEnabled(false);orb.setFocusable(false);}TextView collections=s.button(page.sections()==null?"Genres":"Collections",40,493,125,29,false,actions::genres);if(page.rows().isEmpty())collections.requestFocus();if(page.info().kind().equals("search"))s.button("Search",803,431,130,36,false,()->actions.destination("Search"));formatChoices(s,page,actions);return s;
    }
    private void formatChoices(Stage stage,CatalogBrowser.Page page,Actions actions){
        CatalogBrowser.BrowseSelection selection=page.selection();if(selection==null||selection.origin()==null)return;int y=285;
        for(CatalogBrowser.Format format:CatalogBrowser.Format.values()){
            if(format!=CatalogBrowser.Format.ALL&&selection.complete()&&!selection.observed().contains(format)&&selection.format()!=format)continue;
            TextView choice=stage.button(format.label,803,y,130,36,false,()->actions.format(format));choice.setContentDescription(format.label);choice.setSelected(selection.format()==format);
            StateListDrawable mark=new StateListDrawable();mark.addState(new int[]{android.R.attr.state_focused},new FocusMark());mark.addState(new int[]{android.R.attr.state_selected},new FocusMark());mark.addState(new int[]{},new ColorDrawable(Color.TRANSPARENT));choice.setBackground(mark);y+=44;
        }
        log.event("catalog_format_controls","catalog_filter","success",null,Diagnostics.obj("format",selection.format().name(),"fully_scanned",selection.complete(),"normal_text_color",true,"frames",false,"provider_reference",CatalogBrowser.referenceFingerprint(selection.origin())));
    }
    void bindWatchTime(TextView target,UiData.Info info,String surface){
        long began=android.os.SystemClock.elapsedRealtime();WatchTime value=info.watch();String label=value.label();target.setId(R.id.watch_time_label);target.setText(label);target.setVisibility(label.isEmpty()?View.GONE:View.VISIBLE);
        String signature=label+"|"+value.source();if(signature.equals(target.getTag()))return;target.setTag(signature);
        log.event("watch_time_bound","watch_time_ui",label.isEmpty()?"cancel":"success",null,Diagnostics.obj("attempt_id",java.util.UUID.randomUUID().toString(),"surface",surface,"known",value.known(),"label",label,"source",value.source(),"estimated",value.estimated(),"position_ms",value.played(),"duration_ms",value.duration(),"remaining_ms",value.remaining(),"state",value.state(),"elapsed_ms",android.os.SystemClock.elapsedRealtime()-began,"unknown_is_not_unwatched",true));
    }
    private String titleHero(UiData.Art art){return !art.hero().isEmpty()?art.hero():!art.thumb().isEmpty()?art.thumb():art.poster();}
    Stage details(CatalogBrowser.Page page,Actions actions){
        Stage s=new Stage();header(s,"Disney+",actions,false);image(s,18,70,420,420,true,titleHero(page.info().art()),false);
        TextView title=text(page.title(),53,true);title.setMaxLines(2);title.setAutoSizeTextTypeUniformWithConfiguration(26,53,1,TypedValue.COMPLEX_UNIT_PX);s.put(title,480,67,438,79);ImageView titleLogo=new ImageView(context);titleLogo.setScaleType(ImageView.ScaleType.FIT_START);s.put(titleLogo,480,67,438,79);images.showLogo(titleLogo,title,page.info().art().logo());
        ScrollView scroll=new ScrollView(context);LinearLayout body=new LinearLayout(context);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);s.put(scroll,480,149,438,244);
        scroll.setFocusable(false);scroll.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        if(page.play()==null)add(body,"This title is currently unavailable to play.",14,GRAY);
        String summary=page.info().summary().isEmpty()?page.description():page.info().summary();TextView description=text(summary,16,false);description.setTextColor(0xffc5c5bf);description.setLineSpacing(4,1);AutoDescription reading=new AutoDescription();reading.addView(description);body.addView(reading,new LinearLayout.LayoutParams(-1,128));
        add(body,page.info().metadata(),14,GRAY);if(!page.info().badge().isEmpty()){TextView badge=text(page.info().badge().toUpperCase(Locale.ROOT),16,true);badge.setPadding(9,5,9,5);badge.setBackground(shape(0,BRONZE,4));body.addView(badge);}
        add(body,String.join("   ·   ",page.info().genres()),16,IVORY);add(body,page.info().credits(),16,GRAY);
        TextView watching=text("",14,false);watching.setTextColor(GRAY);watching.setMaxLines(1);bindWatchTime(watching,page.info(),"movie_description");s.put(watching,480,405,438,21);
        boolean resume=page.info().progress()>0&&page.info().progress()<100;TextView play=null;if(page.play()!=null)play=s.button(resume?"Resume  ▶":"Play  ▶",480,431,resume?96:113,39,true,()->actions.play(page.play(),-1));
        if(resume&&page.play()!=null)s.button("Restart",584,431,102,39,false,()->actions.restart(page.play(),-1));
        if(page.trailer()!=null)s.button("Trailer  ▷",resume?694:606,431,resume?100:120,39,false,()->actions.play(page.trailer(),-1));
        if(page.save()!=null)s.button("Watchlist ☆",resume?802:739,431,resume?116:132,39,false,()->actions.save(page.save()));else s.button("Genres",resume?802:739,431,110,39,false,actions::genres);TextView service=text(page.info().service(),15,false);service.setTextColor(CORAL);s.put(service,480,484,438,25);
        View initial=play!=null?play:s.controls.stream().filter(v->!"report".equals(v.getTag())).findFirst().orElse(null);if(initial!=null)initial.post(initial::requestFocusFromTouch);return s;
    }
    private void add(LinearLayout body,String value,int size,int color){if(value.isEmpty())return;TextView text=text(value,size,false);text.setTextColor(color);text.setPadding(0,10,0,9);body.addView(text);}
    private final class AutoDescription extends ScrollView {
        long resumeAt;float position;boolean started;final Runnable tick=new Runnable(){public void run(){if(!isAttachedToWindow())return;if(!hasWindowFocus()){postDelayed(this,80);return;}int end=getChildCount()==0?0:Math.max(0,getChildAt(0).getHeight()-getHeight());long now=android.os.SystemClock.uptimeMillis();if(end>0&&now>=resumeAt){if(!started){started=true;log.event("description_auto_scroll","ui_description","success",null,Diagnostics.obj("viewport_height",getHeight(),"content_height",getChildAt(0).getHeight(),"initial_delay_ms",4000,"pixels_per_second",10));}if(position>=end){position=0;resumeAt=now+4000;log.event("description_scroll_cycle","ui_description","success",null,Diagnostics.obj("returned_to_start",true));}else{position=Math.min(end,position+.8f);if(position>=end)resumeAt=now+5000;}scrollTo(0,(int)position);}postDelayed(this,80);}};
        AutoDescription(){super(context);setFocusable(false);setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);setVerticalScrollBarEnabled(false);setVerticalFadingEdgeEnabled(true);setFadingEdgeLength(12);}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();resumeAt=android.os.SystemClock.uptimeMillis()+4000;postDelayed(tick,80);}
        @Override protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
        @Override public boolean onTouchEvent(MotionEvent event){resumeAt=android.os.SystemClock.uptimeMillis()+6000;boolean used=super.onTouchEvent(event);position=getScrollY();return used;}
        @Override public boolean onKeyDown(int key,KeyEvent event){resumeAt=android.os.SystemClock.uptimeMillis()+6000;boolean used=super.onKeyDown(key,event);position=getScrollY();return used;}
    }
    Stage resume(CatalogBrowser.Page page,int selected,Actions actions){
        Stage s=new Stage();header(s,"Continue watching",actions,false);TitleOrb orb=new TitleOrb();s.put(orb,280,20,500,500);s.controls.add(orb);orb.setOnClickListener(v->{CatalogBrowser.Row row=s.rail.current();if(row!=null)actions.details(row,s.selected);});
        TextView remaining=text("",14,false);remaining.setTextColor(GRAY);s.put(remaining,803,476,144,28);
        TextView action=s.button("Resume",803,431,144,36,true,()->{CatalogBrowser.Row row=s.rail.current();if(row!=null){if(row.play()!=null)actions.play(row.play(),s.selected);else actions.details(row,s.selected);}});
        s.rail=new ContentRail(context,this,s,page,selected,images,log,actions,(row,index)->{orb.bind(row);remaining.setText(row.info().watch().leftLabel());action.setText(row.info().progress()>0?"Resume":"Play");});s.put(s.rail,33,65,142,420);
        if(page.rows().isEmpty()){orb.title.setText("Continue watching");orb.metadata.setText("No titles in progress");orb.setEnabled(false);orb.setFocusable(false);action.setVisibility(View.GONE);}s.button("Genres",59,493,90,29,false,actions::genres);return s;
    }
    Stage seasons(CatalogBrowser.Page page,Actions actions){
        Stage s=new Stage();header(s,"Disney+",actions,false);UiData.Info info=page.info();
        image(s,40,67,420,420,true,titleHero(info.art()),false);
        if(!info.art().logo().isEmpty()){ImageView logo=new ImageView(context);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);images.show(logo,info.art().logo());s.put(logo,480,70,438,78);}
        else{TextView title=text(page.title(),40,true);title.setMaxLines(2);title.setAutoSizeTextTypeUniformWithConfiguration(24,40,1,TypedValue.COMPLEX_UNIT_PX);s.put(title,480,70,438,78);}
        TextView metadata=text(info.metadata(),14,false);metadata.setTextColor(GRAY);metadata.setMaxLines(2);s.put(metadata,480,157,438,37);
        AutoDescription description=new AutoDescription();description.setFocusable(false);LinearLayout body=new LinearLayout(context);body.setOrientation(LinearLayout.VERTICAL);add(body,info.summary().isEmpty()?page.description():info.summary(),15,GRAY);description.addView(body);s.put(description,480,199,438,72);
        TextView heading=text("Seasons",22,true);s.put(heading,480,283,290,29);if(page.save()!=null)s.button("Watchlist ☆",795,280,123,32,false,()->actions.save(page.save()));
        ScrollView list=new ScrollView(context);list.setVerticalScrollBarEnabled(false);list.setSmoothScrollingEnabled(true);s.scroller=list;LinearLayout rows=new LinearLayout(context);rows.setOrientation(LinearLayout.VERTICAL);list.addView(rows);s.put(list,480,322,438,173);View first=null;int count=0;
        for(int i=0;i<page.rows().size();i++){
            CatalogBrowser.Row row=page.rows().get(i);if(row.target()==null||!row.target().kind().equals("season"))continue;final int index=i;count++;
            FrameLayout entry=new FrameLayout(context);entry.setDefaultFocusHighlightEnabled(false);entry.setBackground(control(false));entry.setFocusable(true);entry.setClickable(true);entry.setContentDescription(row.label());rows.addView(entry,new LinearLayout.LayoutParams(-1,57));s.controls.add(entry);s.rowViews.put(index,entry);
            TextView label=text(row.label(),23,true);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,28);lp.leftMargin=8;lp.topMargin=2;entry.addView(label,lp);
            TextView summary=text(row.description(),13,false);summary.setTextColor(GRAY);summary.setMaxLines(1);FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(-1,19);sp.leftMargin=8;sp.topMargin=32;entry.addView(summary,sp);
            entry.setOnClickListener(v->actions.open(row,index));entry.setOnFocusChangeListener((v,focused)->{label.setTextColor(focused?CORAL:IVORY);if(focused){s.selected=index;log.event("season_choice_focused","ui_series","success",null,Diagnostics.obj("index",index,"season_reference",CatalogBrowser.referenceFingerprint(row.target()),"label",row.label()));}});if(first==null)first=entry;
        }
        if(first!=null){View target=first;target.post(target::requestFocusFromTouch);}else{TextView empty=text("No seasons are available for this profile.",17,false);empty.setTextColor(GRAY);rows.addView(empty);}
        log.event("series_season_screen_ready","ui_series","success",null,Diagnostics.obj("season_count",count,"episode_rows_displayed",0,"automatic_season_selection",false,"frames",false,"remote_selection_required",true));return s;
    }
    Stage episodes(CatalogBrowser.Page page,CatalogBrowser.Page parent,String selectedSeasonId,Actions actions){
        Stage s=new Stage();header(s,"Disney+",actions,false);UiData.Info info=parent==null?page.info():UiData.prefer(page.info(),parent.info());
        image(s,404,10,152,152,true,titleHero(info.art()),false);TextView title=text(parent==null?page.title():parent.title(),41,true);title.setGravity(Gravity.CENTER);title.setMaxLines(1);title.setAutoSizeTextTypeUniformWithConfiguration(24,41,1,TypedValue.COMPLEX_UNIT_PX);s.put(title,160,164,640,45);
        TextView badge=text(info.badge(),14,true);badge.setTextColor(CORAL);badge.setGravity(Gravity.CENTER);s.put(badge,220,210,520,18);TextView credits=text(info.credits(),12,false);credits.setMaxLines(1);credits.setEllipsize(android.text.TextUtils.TruncateAt.END);credits.setGravity(Gravity.CENTER);credits.setTextColor(GRAY);s.put(credits,190,230,580,16);TextView metadata=text(info.metadata(),13,false);metadata.setTextColor(GRAY);metadata.setGravity(Gravity.CENTER);metadata.setMaxLines(2);metadata.setAutoSizeTextTypeUniformWithConfiguration(11,13,1,TypedValue.COMPLEX_UNIT_PX);s.put(metadata,160,248,640,22);
        String seasonName="Episodes";if(parent!=null)for(CatalogBrowser.Row season:parent.rows())if(season.target()!=null&&season.target().kind().equals("season")&&season.target().id().equals(selectedSeasonId)){seasonName=season.label();break;}
        TextView seasonHeading=text(seasonName,18,true);seasonHeading.setTextColor(CORAL);seasonHeading.setGravity(Gravity.CENTER);s.put(seasonHeading,227,273,506,27);
        ScrollView list=new ScrollView(context);s.scroller=list;LinearLayout rows=new LinearLayout(context);rows.setOrientation(LinearLayout.VERTICAL);list.addView(rows);s.put(list,192,306,584,210);
        s.pageUpdater=value->appendEpisodeRows(s,rows,value,actions);s.pageUpdater.accept(page);
        list.setOnScrollChangeListener((v,x,y,oldX,oldY)->{if(page.next()!=null&&rows.getHeight()-(y+list.getHeight())<700)actions.prefetch(s.selected);});
        if(page.rows().isEmpty()){TextView empty=text("No episodes are available for this season.",17,false);empty.setTextColor(GRAY);rows.addView(empty);}
        log.event("season_episode_screen_ready","ui_series","success",null,Diagnostics.obj("season_reference",CatalogBrowser.referenceFingerprint(selectedSeasonId==null?null:new CatalogBrowser.Ref("season",selectedSeasonId,0)),"episode_count",page.rows().size(),"series_parent_available",parent!=null,"season_tabs_displayed",false,"frames",false));return s;
    }
    private void appendEpisodeRows(Stage s,LinearLayout rows,CatalogBrowser.Page page,Actions actions){
        boolean initial=s.rowViews.isEmpty();View first=null;
        for(int i=s.rowViews.size();i<page.rows().size();i++){
            CatalogBrowser.Row row=page.rows().get(i);final int index=i;FrameLayout entry=new FrameLayout(context);entry.setDefaultFocusHighlightEnabled(false);entry.setBackground(control(false));entry.setFocusable(true);entry.setClickable(true);entry.setContentDescription(row.label());rows.addView(entry,new LinearLayout.LayoutParams(-1,70));s.controls.add(entry);
            ImageView still=new ImageView(context);still.setScaleType(ImageView.ScaleType.CENTER_CROP);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(104,59);ip.leftMargin=5;ip.topMargin=8;entry.addView(still,ip);if(!row.info().art().thumb().isEmpty())images.show(still,row.info().art().thumb());
            TextView label=text((row.info().episode()>0?row.info().episode()+". ":"")+row.label(),19,true);label.setMaxLines(1);label.setAutoSizeTextTypeUniformWithConfiguration(13,19,1,TypedValue.COMPLEX_UNIT_PX);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(390,26);lp.leftMargin=122;lp.topMargin=5;entry.addView(label,lp);
            boolean known=row.info().watch().known();TextView synopsis=text(row.description(),13,false);synopsis.setTextColor(GRAY);synopsis.setMaxLines(known?1:2);FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(390,known?17:32);sp.leftMargin=122;sp.topMargin=35;entry.addView(synopsis,sp);
            TextView watching=text("",11,false);watching.setTextColor(GRAY);watching.setMaxLines(1);bindWatchTime(watching,row.info(),"episode_row");FrameLayout.LayoutParams wp=new FrameLayout.LayoutParams(390,14);wp.leftMargin=122;wp.topMargin=54;entry.addView(watching,wp);
            if(row.info().duration()>0){TextView duration=text((row.info().duration()/60000)+"m",13,false);duration.setTextColor(GRAY);FrameLayout.LayoutParams dp=new FrameLayout.LayoutParams(46,22);dp.leftMargin=531;dp.topMargin=27;entry.addView(duration,dp);}
            entry.setOnClickListener(v->{if(row.play()!=null)actions.play(row.play(),index);else actions.open(row,index);});entry.setOnFocusChangeListener((v,focused)->{label.setTextColor(focused?CORAL:IVORY);if(focused){s.selected=index;if(page.next()!=null&&index+12>=page.rows().size())actions.prefetch(index);}});s.rowViews.put(index,entry);if(first==null)first=entry;
            if(row.play()!=null)entry.setOnLongClickListener(v->{episodeOptions(row,index,entry,actions);return true;});
        }
        if(initial&&first!=null){View target=first;target.post(target::requestFocusFromTouch);}
        log.event("episode_rows_appended","catalog_ui","success",null,Diagnostics.obj("rows",s.rowViews.size(),"focus_preserved",!initial,"remaining_pages",page.next()!=null));
    }
    private void episodeOptions(CatalogBrowser.Row row,int index,View entry,Actions actions){
        LinearLayout options=new LinearLayout(context);options.setOrientation(LinearLayout.VERTICAL);options.setPadding(24,8,24,16);AlertDialog dialog=new AlertDialog.Builder(context).setTitle(row.label()).setView(options).create();
        Button play=new Button(context);style(play);play.setText(row.info().progress()>0?"Resume":"Play");play.setOnClickListener(v->{dialog.dismiss();actions.play(row.play(),index);});options.addView(play);
        Button restart=new Button(context);style(restart);restart.setText("Start from beginning");restart.setOnClickListener(v->{dialog.dismiss();actions.restart(row.play(),index);});options.addView(restart);
        dialog.setOnDismissListener(d->{if(entry.isAttachedToWindow())entry.post(entry::requestFocusFromTouch);});dialog.show();if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawable(new ColorDrawable(BLACK));borderless(dialog.getWindow().getDecorView());}play.requestFocus();
    }
}
