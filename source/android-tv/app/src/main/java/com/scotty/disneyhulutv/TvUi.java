package com.scotty.disneyhulutv;

import android.content.*;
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
        void back();void account();void report();void genres();void home();
        void open(CatalogBrowser.Row row,int index);void play(CatalogBrowser.PlayRef action,int index);
        void next();
        void save(WatchlistAction action);
    }
    private final Context context;private final ArtworkLoader images;private final Diagnostics log;private final Bitmap menuArt,genreArt;
    TvUi(Context context,ArtworkLoader images,Diagnostics log){this.context=context;this.images=images;this.log=log;menuArt=asset("concepts/menu.jpg");genreArt=asset("concepts/genres.jpg");}
    private Bitmap asset(String path){try(java.io.InputStream in=context.getAssets().open(path)){return BitmapFactory.decodeStream(in);}catch(Exception error){return null;}}
    static GradientDrawable shape(int fill,int stroke,float radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(radius);if(stroke!=0)d.setStroke(2,stroke);return d;}
    static StateListDrawable control(boolean primary){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_focused},shape(primary?CORAL:0xff231b19,primary?IVORY:CORAL,8));d.addState(new int[]{android.R.attr.state_pressed},shape(CORAL,IVORY,8));d.addState(new int[]{},shape(primary?CORAL:Color.TRANSPARENT,primary?0:BRONZE,8));return d;}
    static void style(Button button){button.setTextColor(IVORY);button.setTextSize(16);button.setAllCaps(false);button.setBackground(control(false));button.setPadding(18,7,18,7);}
    TextView text(String value,float size,boolean serif){TextView t=new TextView(context);t.setText(value);t.setTextSize(TypedValue.COMPLEX_UNIT_PX,size);t.setTextColor(IVORY);t.setTypeface(serif?Typeface.create("serif",Typeface.NORMAL):Typeface.create("sans-serif",Typeface.NORMAL));t.setIncludeFontPadding(false);t.setSaveEnabled(false);return t;}
    final class Stage extends FrameLayout {
        final FrameLayout canvas;final TextView status;final List<View> controls=new ArrayList<>();final Map<Integer,View> rowViews=new HashMap<>();ScrollView scroller;int selected;
        Stage(){super(context);setBackgroundColor(BLACK);canvas=new FrameLayout(context);canvas.setBackground(new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{0xff141613,BLACK,0xff050605}));addView(canvas);status=text("",13,false);status.setTextColor(GRAY);status.setGravity(Gravity.CENTER);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);put(status,190,507,580,22);}
        void put(View v,int x,int y,int w,int h){FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w,h);p.leftMargin=x;p.topMargin=y;canvas.addView(v,p);}
        void busy(boolean value){for(View v:controls)if(!"back".equals(v.getTag())&&!"report".equals(v.getTag()))v.setEnabled(!value);}
        int scrollValue(){return scroller==null?0:scroller.getScrollY();}
        void restorePosition(int index,int scroll){if(index<0)return;post(()->{View view=rowViews.get(index);if(view!=null)view.requestFocusFromTouch();if(scroller!=null)scroller.scrollTo(0,scroll);});}
        TextView button(String label,int x,int y,int w,int h,boolean primary,Runnable action){TextView b=text(label,17,false);b.setGravity(Gravity.CENTER);b.setClickable(true);b.setFocusable(true);b.setBackground(control(primary));b.setOnClickListener(v->action.run());controls.add(b);put(b,x,y,w,h);return b;}
        @Override protected void onMeasure(int widthSpec,int heightSpec){int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);setMeasuredDimension(w,h);canvas.measure(MeasureSpec.makeMeasureSpec(960,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(540,MeasureSpec.EXACTLY));}
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){float scale=Math.min((r-l)/960f,(b-t)/540f);canvas.layout(0,0,960,540);canvas.setPivotX(0);canvas.setPivotY(0);canvas.setScaleX(scale);canvas.setScaleY(scale);canvas.setTranslationX(((r-l)-960*scale)/2);canvas.setTranslationY(((b-t)-540*scale)/2);}
    }
    private void header(Stage s,String title,Actions actions,boolean main){TextView back=s.button("‹",34,23,32,34,false,actions::back);back.setTextSize(TypedValue.COMPLEX_UNIT_PX,38);back.setTag("back");back.setContentDescription(main?"Exit":"Back");back.setBackground(control(false));TextView heading=text(title,20,false);heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));s.put(heading,87,34,450,30);TextView account=s.button(main?"Sign in":"Account",778,25,105,34,false,actions::account);account.setContentDescription(main?"Sign in":"Account");TextView report=s.button("⋯",897,25,33,34,false,actions::report);report.setTag("report");report.setContentDescription("Diagnostic report");}
    private ImageView image(Stage s,int x,int y,int w,int h,boolean circle,String url,boolean mainConcept){
        ImageView v=new ImageView(context);v.setScaleType(ImageView.ScaleType.CENTER_CROP);if(circle){v.setClipToOutline(true);v.setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View view,Outline outline){outline.setOval(0,0,view.getWidth(),view.getHeight());}});}
        s.put(v,x,y,w,h);if(url!=null&&!url.isEmpty())images.show(v,url);else if(mainConcept)concept(v,true);else placeholder(v);return v;
    }
    private void placeholder(ImageView view){view.setTag("");view.setImageDrawable(new ColorDrawable(0xff171a17));}
    private void concept(ImageView view,boolean main){view.setTag("");Bitmap b=main?menuArt:genreArt;if(b==null){view.setImageDrawable(new ColorDrawable(0xff151815));return;}view.setImageDrawable(new Crop(b,main?new Rect(637,201,1155,722):new Rect(636,185,1152,700)));}
    private static final class Crop extends Drawable {
        final Bitmap bitmap;final Rect source;final Paint paint=new Paint(3);Crop(Bitmap b,Rect r){bitmap=b;source=r;}
        @Override public void draw(Canvas c){c.drawBitmap(bitmap,source,getBounds(),paint);}@Override public void setAlpha(int a){paint.setAlpha(a);}@Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}@Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
    Stage arc(String heading,List<CatalogBrowser.Row> rows,int selected,boolean main,Actions actions){
        Stage s=new Stage();header(s,heading,actions,main);s.selected=Math.max(0,Math.min(selected,Math.max(0,rows.size()-1)));
        ImageView hero=image(s,342,103,276,276,true,"",main);
        TextView counter=text("",13,false);counter.setTextColor(GRAY);counter.setGravity(Gravity.CENTER);s.put(counter,315,466,330,25);
        TextView enter=s.button("Browse",414,456,132,32,false,()->{if(!rows.isEmpty())actions.open(rows.get(s.selected),s.selected);});enter.setVisibility(View.GONE);
        List<View> labels=new ArrayList<>();
        Runnable[] bind=new Runnable[1];
        bind[0]=()->{
            for(View label:labels){s.canvas.removeView(label);s.controls.remove(label);}labels.clear();
            int size=Math.min(6,rows.size()),start=rows.size()<=6?0:Math.max(0,Math.min(s.selected-2,rows.size()-6));
            for(int slot=0;slot<size;slot++){
                int index=start+slot;CatalogBrowser.Row row=rows.get(index);float degrees=!main&&size==6?new float[]{-57,-30,0,25,45,64}[slot]:size==1?0:(slot-(size-1)/2f)*22;double angle=Math.toRadians(degrees);
                int x=(int)(480+(main?220:274)*Math.sin(angle))-65,y=(int)((main?236:306)+(main?190:155)*Math.cos(angle))-23;
                String caption=!main&&row.label().equalsIgnoreCase("Action/Adventure")?"Action":row.label();
                TextView label=s.button(caption,x,y,130,46,false,()->actions.open(row,index));label.setRotation(-degrees*.65f);label.setTextSize(TypedValue.COMPLEX_UNIT_PX,main?21:17);label.setTypeface(Typeface.create(main?"sans-serif-condensed":"serif",main?Typeface.BOLD:Typeface.NORMAL));label.setBackgroundColor(Color.TRANSPARENT);label.setSelected(index==s.selected);
                label.setContentDescription(row.label());label.setMaxLines(1);label.setAutoSizeTextTypeUniformWithConfiguration(12,main?21:17,1,TypedValue.COMPLEX_UNIT_PX);
                if(main&&brandRect(row.label())!=null){label.setContentDescription(row.label());label.setText("");label.setRotation(0);label.setBackground(new BrandMark(brandRect(row.label())));FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)label.getLayoutParams();lp.height=68;lp.topMargin=y-10;label.setLayoutParams(lp);}
                if(index==s.selected){label.setTextColor(CORAL);label.setPaintFlags(label.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);}
                label.setOnFocusChangeListener((v,has)->{if(has){s.selected=index;String url=row.info().art().hero();if(!url.isEmpty())images.show(hero,url);else concept(hero,main);counter.setText(rows.size()>6?(index+1)+" / "+rows.size():"");for(View other:labels)if(other instanceof TextView tv){tv.setSelected(other==v);tv.setTextColor(other==v?CORAL:IVORY);tv.setPaintFlags(other==v?tv.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG:tv.getPaintFlags()&~Paint.UNDERLINE_TEXT_FLAG);}}});
                label.setOnKeyListener((v,key,event)->{if(event.getAction()!=KeyEvent.ACTION_DOWN)return false;int delta=key==KeyEvent.KEYCODE_DPAD_RIGHT?1:key==KeyEvent.KEYCODE_DPAD_LEFT?-1:0;if(delta==0)return false;int next=index+delta;if(next<0||next>=rows.size())return true;s.selected=next;bind[0].run();return true;});labels.add(label);
                s.rowViews.put(index,label);if(index==s.selected)label.post(label::requestFocusFromTouch);
            }
            if(!rows.isEmpty()){String url=rows.get(s.selected).info().art().hero();if(!url.isEmpty())images.show(hero,url);else concept(hero,main);}
        };
        if(rows.isEmpty()){counter.setText("Sign in to browse");TextView sign=s.button("Sign in",408,420,144,42,true,actions::account);sign.requestFocusFromTouch();}else bind[0].run();
        if(main){s.button("Genres",387,480,83,29,false,actions::genres);s.button("Home",487,480,83,29,false,actions::home);}
        else{s.button("Home",80,473,85,30,false,actions::home);}
        s.canvas.addView(new ArcLine(),0,new FrameLayout.LayoutParams(960,540));return s;
    }
    private final class ArcLine extends View {
        final Paint p=new Paint(3);ArcLine(){super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){p.setColor(0x667a7b72);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.65f);Path path=new Path();path.moveTo(220,356);path.quadTo(480,500,740,356);c.drawPath(path,p);}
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
    Stage gallery(CatalogBrowser.Page page,int selected,Actions actions){
        Stage s=new Stage();header(s,page.title(),actions,false);
        ImageView hero=image(s,355,48,250,250,true,page.info().art().hero(),false);
        TextView title=text(page.title(),49,true);title.setGravity(Gravity.CENTER);title.setMaxLines(2);title.setAutoSizeTextTypeUniformWithConfiguration(24,49,1,TypedValue.COMPLEX_UNIT_PX);s.put(title,203,299,554,62);
        TextView meta=text("",16,true);meta.setTextColor(GRAY);meta.setGravity(Gravity.CENTER);s.put(meta,205,363,550,25);
        TextView genres=text("",16,true);genres.setGravity(Gravity.CENTER);s.put(genres,240,454,480,22);
        TextView service=text("",13,true);service.setTextColor(GRAY);service.setGravity(Gravity.CENTER);s.put(service,200,483,560,23);
        TextView play=s.button("▶",454,399,52,49,true,()->{if(!page.rows().isEmpty()){CatalogBrowser.Row row=page.rows().get(s.selected);if(row.play()!=null)actions.play(row.play(),s.selected);else actions.open(row,s.selected);}});play.setTextSize(TypedValue.COMPLEX_UNIT_PX,26);play.setContentDescription("Play or open selected title");
        int initial=Math.max(0,Math.min(selected,Math.max(0,page.rows().size()-1)));s.selected=initial;List<View> cards=new ArrayList<>();Runnable[] bind=new Runnable[1];
        bind[0]=()->{
            for(View v:cards){s.canvas.removeView(v);s.controls.remove(v);}cards.clear();int begin=s.selected/6*6;
            for(int n=0;n<6&&begin+n<page.rows().size();n++){
                int i=begin+n;CatalogBrowser.Row row=page.rows().get(i);int x=n<3?42:835,y=66+(n%3)*140;
                FrameLayout card=new FrameLayout(context);card.setFocusable(true);card.setClickable(true);card.setBackground(control(false));card.setContentDescription(row.label());s.put(card,x-5,y-5,92,139);s.controls.add(card);cards.add(card);
                ImageView art=new ImageView(context);art.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(art,new FrameLayout.LayoutParams(80,103));FrameLayout.LayoutParams ap=(FrameLayout.LayoutParams)art.getLayoutParams();ap.leftMargin=6;ap.topMargin=5;
                if(!row.info().art().poster().isEmpty())images.show(art,row.info().art().poster());
                TextView label=text(row.label(),13,true);label.setMaxLines(2);label.setGravity(Gravity.CENTER);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(92,28);lp.topMargin=109;card.addView(label,lp);
                card.setOnFocusChangeListener((v,focus)->{if(focus){s.selected=i;title.setText(row.label());meta.setText(row.info().metadata());genres.setText(String.join(" · ",row.info().genres()));service.setText(row.info().service());if(!row.info().art().hero().isEmpty())images.show(hero,row.info().art().hero());else placeholder(hero);play.setText(row.play()!=null?"▶":"›");}});
                card.setOnClickListener(v->{if(row.target()!=null)actions.open(row,i);else if(row.play()!=null)actions.play(row.play(),i);});s.rowViews.put(i,card);if(i==s.selected)card.post(card::requestFocusFromTouch);
            }
        };bind[0].run();
        s.button("‹",44,486,40,30,false,()->{if(s.selected>=6){s.selected-=6;bind[0].run();}}).setContentDescription("Previous titles");
        s.button("›",875,486,40,30,false,()->{if((s.selected/6+1)*6<page.rows().size()){s.selected=(s.selected/6+1)*6;bind[0].run();}else if(page.next()!=null)actions.next();}).setContentDescription("More titles");
        s.button("Genres",130,486,90,29,false,actions::genres);return s;
    }
    Stage details(CatalogBrowser.Page page,Actions actions){
        Stage s=new Stage();header(s,"Disney+",actions,false);image(s,48,89,338,338,true,page.info().art().hero(),false);
        TextView title=text(page.title(),53,true);title.setMaxLines(2);title.setAutoSizeTextTypeUniformWithConfiguration(26,53,1,TypedValue.COMPLEX_UNIT_PX);s.put(title,443,67,475,79);
        ScrollView scroll=new ScrollView(context);LinearLayout body=new LinearLayout(context);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);s.put(scroll,443,149,467,262);
        scroll.setFocusable(true);
        String summary=page.info().summary().isEmpty()?page.description():page.info().summary();TextView description=text(summary,16,false);description.setTextColor(0xffc5c5bf);description.setLineSpacing(4,1);AutoDescription reading=new AutoDescription();reading.addView(description);body.addView(reading,new LinearLayout.LayoutParams(-1,128));
        add(body,page.info().metadata(),14,GRAY);if(!page.info().badge().isEmpty()){TextView badge=text(page.info().badge().toUpperCase(Locale.ROOT),16,true);badge.setPadding(9,5,9,5);badge.setBackground(shape(0,BRONZE,4));body.addView(badge);}
        add(body,String.join("   ·   ",page.info().genres()),16,IVORY);add(body,page.info().credits(),16,GRAY);
        TextView play=null;if(page.play()!=null)play=s.button("Play  ▶",443,431,113,39,true,()->actions.play(page.play(),-1));
        if(page.trailer()!=null)s.button("Trailer  ▷",568,431,120,39,false,()->actions.play(page.trailer(),-1));
        if(page.save()!=null)s.button("Watchlist ☆",700,431,132,39,false,()->actions.save(page.save()));else s.button("Genres",700,431,110,39,false,actions::genres);TextView service=text(page.info().service(),15,false);service.setTextColor(CORAL);s.put(service,443,484,468,25);
        if(play!=null)play.post(play::requestFocusFromTouch);else scroll.setFocusable(true);return s;
    }
    private void add(LinearLayout body,String value,int size,int color){if(value.isEmpty())return;TextView text=text(value,size,false);text.setTextColor(color);text.setPadding(0,10,0,9);body.addView(text);}
    private final class AutoDescription extends ScrollView {
        long resumeAt;float position;boolean started;final Runnable tick=new Runnable(){public void run(){if(!isAttachedToWindow())return;if(!hasWindowFocus()){postDelayed(this,80);return;}int end=getChildCount()==0?0:Math.max(0,getChildAt(0).getHeight()-getHeight());long now=android.os.SystemClock.uptimeMillis();if(end>0&&now>=resumeAt){if(!started){started=true;log.event("description_auto_scroll","ui_description","success",null,Diagnostics.obj("viewport_height",getHeight(),"content_height",getChildAt(0).getHeight(),"initial_delay_ms",4000,"pixels_per_second",10));}if(position>=end){position=0;resumeAt=now+4000;log.event("description_scroll_cycle","ui_description","success",null,Diagnostics.obj("returned_to_start",true));}else{position=Math.min(end,position+.8f);if(position>=end)resumeAt=now+5000;}scrollTo(0,(int)position);}postDelayed(this,80);}};
        AutoDescription(){super(context);setFocusable(true);setVerticalScrollBarEnabled(false);setVerticalFadingEdgeEnabled(true);setFadingEdgeLength(12);}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();resumeAt=android.os.SystemClock.uptimeMillis()+4000;postDelayed(tick,80);}
        @Override protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
        @Override public boolean onTouchEvent(MotionEvent event){resumeAt=android.os.SystemClock.uptimeMillis()+6000;boolean used=super.onTouchEvent(event);position=getScrollY();return used;}
        @Override public boolean onKeyDown(int key,KeyEvent event){resumeAt=android.os.SystemClock.uptimeMillis()+6000;boolean used=super.onKeyDown(key,event);position=getScrollY();return used;}
    }
    Stage resume(CatalogBrowser.Page page,int selected,Actions actions){
        Stage s=new Stage();header(s,"Continue watching",actions,false);s.selected=Math.max(0,Math.min(selected,Math.max(0,page.rows().size()-1)));
        ImageView hero=image(s,317,89,230,230,true,page.info().art().hero(),false);ProgressRing ring=new ProgressRing();s.put(ring,307,79,250,250);
        TextView title=text(page.title(),37,true);title.setGravity(Gravity.CENTER);title.setMaxLines(2);s.put(title,238,349,386,56);
        TextView remaining=text("",15,false);remaining.setTextColor(GRAY);s.put(remaining,477,420,137,28);
        TextView action=s.button("Resume",342,414,120,34,true,()->{if(!page.rows().isEmpty()){CatalogBrowser.Row row=page.rows().get(s.selected);if(row.play()!=null)actions.play(row.play(),s.selected);else actions.open(row,s.selected);}});
        TextView service=text("",13,false);service.setTextColor(CORAL);s.put(service,342,461,285,25);
        TextView heading=text("Continue watching",18,true);s.put(heading,654,135,230,27);
        List<View> cards=new ArrayList<>();Runnable[] bind=new Runnable[1];
        bind[0]=()->{
        for(View card:cards){s.canvas.removeView(card);s.controls.remove(card);}cards.clear();s.rowViews.clear();int start=s.selected/3*3;
        for(int n=0;n<3&&start+n<page.rows().size();n++){
            int index=start+n;CatalogBrowser.Row row=page.rows().get(index);FrameLayout card=new FrameLayout(context);card.setFocusable(true);card.setClickable(true);card.setBackground(control(false));card.setContentDescription(row.label());s.put(card,654,166+n*96,260,85);s.controls.add(card);s.rowViews.put(index,card);cards.add(card);
            ImageView poster=new ImageView(context);poster.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(poster,new FrameLayout.LayoutParams(62,80));if(!row.info().art().poster().isEmpty())images.show(poster,row.info().art().poster());
            TextView label=text(row.label(),19,true);label.setMaxLines(2);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(183,50);lp.leftMargin=76;lp.topMargin=12;card.addView(label,lp);
            card.setOnFocusChangeListener((v,focused)->{if(focused){s.selected=index;title.setText(row.label());ring.percentage=row.info().progress();ring.invalidate();remaining.setText(row.info().remaining()>0?(row.info().remaining()/60)+" min left":"");service.setText(row.info().service());action.setText(row.info().progress()>0?"Resume":"Play");if(!row.info().art().hero().isEmpty())images.show(hero,row.info().art().hero());else placeholder(hero);}});
            card.setOnClickListener(v->{if(row.target()!=null)actions.open(row,index);else if(row.play()!=null)actions.play(row.play(),index);});if(index==s.selected)card.post(card::requestFocusFromTouch);
        }
        };bind[0].run();
        s.button("‹",654,469,40,31,false,()->{if(s.selected>=3){s.selected-=3;bind[0].run();}}).setContentDescription("Previous continue watching titles");
        if(page.rows().size()>3||page.next()!=null)s.button("More",825,469,85,31,false,()->{if((s.selected/3+1)*3<page.rows().size()){s.selected=(s.selected/3+1)*3;bind[0].run();}else if(page.next()!=null)actions.next();});return s;
    }
    private final class ProgressRing extends View {
        double percentage=-1;final Paint paint=new Paint(3);ProgressRing(){super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas canvas){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xff343633);RectF oval=new RectF(3,3,getWidth()-3,getHeight()-3);canvas.drawOval(oval,paint);if(percentage>=0){paint.setColor(CORAL);canvas.drawArc(oval,-90,(float)(percentage*3.6),false,paint);}}
    }
    Stage episodes(CatalogBrowser.Page page,CatalogBrowser.Page parent,String selectedSeasonId,Actions actions){
        Stage s=new Stage();header(s,"Disney+",actions,false);UiData.Info info=parent==null?page.info():UiData.prefer(page.info(),parent.info());
        image(s,418,15,124,124,true,info.art().hero(),false);TextView title=text(parent==null?page.title():parent.title(),41,true);title.setGravity(Gravity.CENTER);title.setMaxLines(1);title.setAutoSizeTextTypeUniformWithConfiguration(24,41,1,TypedValue.COMPLEX_UNIT_PX);s.put(title,160,142,640,52);
        TextView badge=text(info.badge(),14,true);badge.setTextColor(CORAL);badge.setGravity(Gravity.CENTER);s.put(badge,220,196,520,20);TextView credits=text(info.credits(),12,false);credits.setMaxLines(1);credits.setEllipsize(android.text.TextUtils.TruncateAt.END);credits.setGravity(Gravity.CENTER);credits.setTextColor(GRAY);s.put(credits,190,217,580,17);TextView metadata=text(info.metadata(),13,false);metadata.setTextColor(GRAY);metadata.setGravity(Gravity.CENTER);metadata.setMaxLines(2);metadata.setAutoSizeTextTypeUniformWithConfiguration(11,13,1,TypedValue.COMPLEX_UNIT_PX);s.put(metadata,160,235,640,30);
        LinearLayout tabs=new LinearLayout(context);tabs.setGravity(Gravity.CENTER);HorizontalScrollView tabScroll=new HorizontalScrollView(context);tabScroll.setFillViewport(true);tabScroll.addView(tabs);s.put(tabScroll,227,271,506,29);
        List<CatalogBrowser.Row> seasons=parent==null?page.rows():parent.rows();
        for(int i=0;i<seasons.size();i++){CatalogBrowser.Row row=seasons.get(i);if(row.target()==null||!row.target().kind().equals("season"))continue;final int index=i;TextView tab=text(row.label(),16,false);tab.setGravity(Gravity.CENTER);tab.setPadding(12,4,12,4);tab.setBackground(control(false));tab.setFocusable(true);tab.setClickable(true);tab.setOnClickListener(v->actions.open(row,index));boolean selected=row.target().id().equals(selectedSeasonId);tab.setSelected(selected);if(selected){tab.setTextColor(CORAL);tab.setPaintFlags(tab.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);}tabs.addView(tab,new LinearLayout.LayoutParams(-2,29));s.controls.add(tab);if(parent==null)s.rowViews.put(index,tab);}
        if(parent==null&&page.info().kind().equals("series")){if(tabs.getChildCount()>0)tabs.getChildAt(0).post(()->tabs.getChildAt(0).requestFocusFromTouch());return s;}
        ScrollView list=new ScrollView(context);s.scroller=list;LinearLayout rows=new LinearLayout(context);rows.setOrientation(LinearLayout.VERTICAL);list.addView(rows);s.put(list,192,306,584,210);View first=null;
        for(int i=0;i<page.rows().size();i++){
            CatalogBrowser.Row row=page.rows().get(i);final int index=i;FrameLayout entry=new FrameLayout(context);entry.setBackground(control(false));entry.setFocusable(true);entry.setClickable(true);entry.setContentDescription(row.label());rows.addView(entry,new LinearLayout.LayoutParams(-1,70));s.controls.add(entry);
            ImageView still=new ImageView(context);still.setScaleType(ImageView.ScaleType.CENTER_CROP);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(104,59);ip.leftMargin=5;ip.topMargin=8;entry.addView(still,ip);if(!row.info().art().thumb().isEmpty())images.show(still,row.info().art().thumb());
            TextView label=text((row.info().episode()>0?row.info().episode()+". ":"")+row.label(),19,true);label.setMaxLines(1);label.setAutoSizeTextTypeUniformWithConfiguration(13,19,1,TypedValue.COMPLEX_UNIT_PX);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(390,26);lp.leftMargin=122;lp.topMargin=5;entry.addView(label,lp);
            TextView synopsis=text(row.description(),13,false);synopsis.setTextColor(GRAY);synopsis.setMaxLines(2);FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(390,32);sp.leftMargin=122;sp.topMargin=35;entry.addView(synopsis,sp);
            if(row.info().duration()>0){TextView duration=text((row.info().duration()/60000)+"m",13,false);duration.setTextColor(GRAY);FrameLayout.LayoutParams dp=new FrameLayout.LayoutParams(46,22);dp.leftMargin=531;dp.topMargin=27;entry.addView(duration,dp);}
            entry.setOnClickListener(v->{if(row.play()!=null)actions.play(row.play(),index);else actions.open(row,index);});entry.setOnFocusChangeListener((v,focused)->{if(focused)s.selected=index;});s.rowViews.put(index,entry);if(first==null)first=entry;
        }
        if(page.next()!=null){Button more=new Button(context);more.setText("Next page");style(more);more.setOnClickListener(v->actions.next());rows.addView(more);s.controls.add(more);}
        if(first!=null){View target=first;target.post(target::requestFocusFromTouch);}return s;
    }
}
