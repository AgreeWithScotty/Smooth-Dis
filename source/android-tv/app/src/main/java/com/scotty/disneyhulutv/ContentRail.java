package com.scotty.disneyhulutv;

import android.content.Context;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.function.BiConsumer;

/** One persistent left rail. Only prepared cards enter the forward scroll buffer. */
final class ContentRail extends RecyclerView {
    private static final int ITEM_HEIGHT=140,ART_AHEAD=64;
    private final ArtworkLoader artwork;
    private final Diagnostics log;
    private final TvUi ui;
    private final TvUi.Stage stage;
    private final TvUi.Actions actions;
    private final BiConsumer<CatalogBrowser.Row,Integer> selection;
    private final LinearLayoutManager layout;
    private final Cards cards=new Cards();
    private CatalogBrowser.Page page;
    private int available,selected,pending=-1,warmed=-1;
    private int focusTarget=-1,anchorGeneration,openAfterAnchor=-1;
    private boolean consumeSelectUp;
    private boolean enabled=true;
    private long lastFrontier;

    ContentRail(Context context,TvUi ui,TvUi.Stage stage,CatalogBrowser.Page page,int initial,ArtworkLoader artwork,Diagnostics log,TvUi.Actions actions,BiConsumer<CatalogBrowser.Row,Integer> selection){
        super(context);this.ui=ui;this.stage=stage;this.page=page;this.artwork=artwork;this.log=log;this.actions=actions;this.selection=selection;
        selected=Math.max(0,Math.min(initial,Math.max(0,page.rows().size()-1)));
        layout=new LinearLayoutManager(context){
            @Override protected void calculateExtraLayoutSpace(RecyclerView.State state,int[] extra){super.calculateExtraLayoutSpace(state,extra);extra[1]+=getPaddingBottom();}
            @Override public boolean requestChildRectangleOnScreen(RecyclerView parent,View child,Rect rect,boolean immediate,boolean focusedChildVisible){return false;}
            @Override public void onLayoutCompleted(RecyclerView.State state){super.onLayoutCompleted(state);finishAnchor();}
        };layout.setInitialPrefetchItemCount(12);setLayoutManager(layout);setAdapter(cards);setItemAnimator(null);setHasFixedSize(true);setItemViewCacheSize(8);
        setClipToPadding(false);setFocusable(true);setDefaultFocusHighlightEnabled(false);setPreserveFocusAfterLayout(false);setVerticalScrollBarEnabled(false);setOverScrollMode(OVER_SCROLL_NEVER);setContentDescription("Content titles");setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        // Returned pages are warmed before first display; restoration uses the private disk cache.
        available=Math.min(page.rows().size(),selected+3);refreshReady();
        addOnScrollListener(new OnScrollListener(){@Override public void onScrolled(RecyclerView view,int dx,int dy){int last=layout.findLastVisibleItemPosition();if(last>=0)warm(Math.max(selected,last));}});
        post(()->{if(!page.rows().isEmpty()){select(selected);restore(selected,selected*ITEM_HEIGHT);}else actions.prefetch(0);});
        log.event("content_rail_displayed","catalog_ui","success",null,Diagnostics.obj("side","left","columns",1,"prepared_rows",available,"loaded_rows",page.rows().size(),"page_buttons",false,"card_frames",false,"artwork_ahead",ART_AHEAD,"focus_anchor","top"));
    }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);int bottom=Math.max(0,h-ITEM_HEIGHT);if(getPaddingBottom()!=bottom)setPadding(0,0,0,bottom);}
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();boolean selectKey=key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER;
        if(selectKey&&event.getAction()==KeyEvent.ACTION_UP&&consumeSelectUp){consumeSelectUp=false;return true;}
        if(enabled&&hasFocus()&&event.getAction()==KeyEvent.ACTION_DOWN){
            if(key==KeyEvent.KEYCODE_DPAD_DOWN)return step(desired(),1);
            if(key==KeyEvent.KEYCODE_DPAD_UP&&step(desired(),-1))return true;
            if(selectKey&&focusTarget>=0){openAfterAnchor=focusTarget;consumeSelectUp=true;return true;}
        }
        return super.dispatchKeyEvent(event);
    }
    private int desired(){return focusTarget>=0?focusTarget:selected;}
    boolean atStart(){return desired()==0;}
    boolean atEnd(){return desired()>=page.rows().size()-1&&page.next()==null;}
    void returnFocus(){focus(selected);}
    CatalogBrowser.Row current(){return page.rows().isEmpty()?null:page.rows().get(selected);}
    void update(CatalogBrowser.Page value){page=value;warmed=-1;refreshReady();warm(selected);if(selected<page.rows().size())selection.accept(page.rows().get(selected),selected);}
    void controlsEnabled(boolean value){enabled=value;for(int i=0;i<getChildCount();i++)getChildAt(i).setEnabled(value);}
    int scrollValue(){int first=layout.findFirstVisibleItemPosition();View item=layout.findViewByPosition(first);return first<0?0:first*ITEM_HEIGHT-(item==null?0:item.getTop());}
    void restore(int index,int scroll){if(page.rows().isEmpty())return;selected=Math.max(0,Math.min(index,page.rows().size()-1));available=Math.max(available,Math.min(page.rows().size(),selected+3));cards.notifyDataSetChanged();focus(selected);}
    private void select(int index){pending=-1;selected=index;stage.selected=index;selection.accept(page.rows().get(index),index);warm(index);log.event("content_rail_focus","catalog_ui","success",null,Diagnostics.obj("index",index,"loaded_rows",page.rows().size(),"prepared_rows",available,"poster_ready",artwork.ready(page.rows().get(index).info().art().poster())));}
    private void warm(int index){
        actions.prefetch(index);if(index==warmed)return;warmed=index;int from=Math.max(0,index-6),end=Math.min(page.rows().size(),index+ART_AHEAD+1);
        for(int i=from;i<end;i++){String address=page.rows().get(i).info().art().poster();artwork.preloadAhead(address).thenRun(()->post(this::refreshReady));}
        artwork.prepare(page.rows(),Math.max(0,index-1),index+5,true);
    }
    private void refreshReady(){int before=available;boolean keepFocus=hasFocus();int focused=desired();while(available<page.rows().size()&&artwork.ready(page.rows().get(available).info().art().poster()))available++;if(available>before){cards.notifyItemRangeInserted(before,available-before);if(keepFocus)post(()->{if(enabled&&hasFocus()&&desired()==focused)focus(focused);});}
        if(pending>=0&&pending<available&&hasFocus()){int next=pending;pending=-1;focus(next);}}
    private void focus(int index){
        if(!enabled||index<0||index>=available)return;focusTarget=index;anchorGeneration++;warm(index);
        setDescendantFocusability(FOCUS_BEFORE_DESCENDANTS);requestFocusFromTouch();setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        View row=layout.findViewByPosition(index);
        if(row!=null&&row.getTop()==getPaddingTop()&&getChildAdapterPosition(row)==index&&!isComputingLayout()){finishAnchor();return;}
        layout.scrollToPositionWithOffset(index,0);
    }
    private void finishAnchor(){
        if(focusTarget<0||!enabled||!isAttachedToWindow())return;
        if(!hasFocus()){log.event("content_rail_anchor_discarded","catalog_ui","cancel",null,Diagnostics.obj("generation",anchorGeneration,"index",focusTarget,"focus_left_rail",true));focusTarget=-1;openAfterAnchor=-1;pending=-1;return;}
        int requested=focusTarget;View row=layout.findViewByPosition(requested);if(row==null||row.getTop()!=getPaddingTop()||getChildAdapterPosition(row)!=requested)return;
        boolean focused=row.hasFocus()||row.requestFocusFromTouch();
        if(focused&&focusTarget==requested){focusTarget=-1;if(selected!=requested)select(requested);}
        log.event("content_rail_anchor","catalog_ui",focused?"success":"failure",null,Diagnostics.obj("attempt_id",java.util.UUID.randomUUID().toString(),"generation",anchorGeneration,"index",requested,"row_top",row.getTop(),"anchor_top",getPaddingTop(),"row_height",row.getHeight(),"viewport_height",getHeight(),"end_padding",getPaddingBottom(),"focused",row.hasFocus(),"bound_index",getChildAdapterPosition(row),"loaded_rows",page.rows().size(),"prepared_rows",available));
        if(focused&&openAfterAnchor>=0){int open=openAfterAnchor;openAfterAnchor=-1;if(open==requested)row.performClick();else log.event("content_rail_open_discarded","catalog_ui","cancel",null,Diagnostics.obj("selection_changed",true));}
    }
    private boolean step(int index,int delta){int next=(focusTarget>=0?focusTarget:index)+delta;if(next<0)return false;if(next>=page.rows().size()&&page.next()==null)return true;
        if(next<available)focus(next);else{pending=next;warm(index);long now=SystemClock.elapsedRealtime();if(now-lastFrontier>2000){lastFrontier=now;log.event("content_rail_buffer_edge","catalog_ui","progress",null,Diagnostics.obj("index",index,"loaded_rows",page.rows().size(),"prepared_rows",available,"filled_viewport_retained",true,"next_page",page.next()!=null));}}return true;}
    private final class Cards extends Adapter<Card> {
        Cards(){setHasStableIds(true);}
        @Override public long getItemId(int position){return position+1L;}
        @Override public int getItemCount(){return available;}
        @Override public Card onCreateViewHolder(ViewGroup parent,int type){FrameLayout box=new FrameLayout(getContext());box.setLayoutParams(new RecyclerView.LayoutParams(142,ITEM_HEIGHT));box.setDefaultFocusHighlightEnabled(false);box.setFocusable(true);box.setClickable(true);box.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            ImageView poster=new ImageView(getContext());poster.setScaleType(ImageView.ScaleType.FIT_CENTER);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(134,105);ip.leftMargin=4;ip.topMargin=4;box.addView(poster,ip);
            TextView label=ui.text("",13,true);label.setGravity(Gravity.CENTER);label.setMaxLines(2);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(134,28);lp.leftMargin=4;lp.topMargin=110;box.addView(label,lp);
            TextView watching=ui.text("",10,false);watching.setTextColor(TvUi.GRAY);watching.setGravity(Gravity.CENTER);watching.setMaxLines(1);watching.setAutoSizeTextTypeUniformWithConfiguration(7,10,1,android.util.TypedValue.COMPLEX_UNIT_PX);FrameLayout.LayoutParams wp=new FrameLayout.LayoutParams(134,14);wp.leftMargin=4;wp.topMargin=125;box.addView(watching,wp);return new Card(box,poster,label,watching);}
        @Override public void onBindViewHolder(Card holder,int position){CatalogBrowser.Row row=page.rows().get(position);holder.label.setText(row.label());holder.label.setTextColor(holder.itemView.hasFocus()?TvUi.CORAL:TvUi.IVORY);holder.poster.setAlpha(holder.itemView.hasFocus()?1f:.8f);holder.itemView.setContentDescription(row.label());holder.itemView.setEnabled(enabled);artwork.show(holder.poster,row.info().art().poster());
            ui.bindWatchTime(holder.watching,row.info(),"content_card");boolean known=holder.watching.getVisibility()==View.VISIBLE;FrameLayout.LayoutParams image=(FrameLayout.LayoutParams)holder.poster.getLayoutParams();image.height=known?92:105;holder.poster.setLayoutParams(image);FrameLayout.LayoutParams title=(FrameLayout.LayoutParams)holder.label.getLayoutParams();title.topMargin=known?96:110;holder.label.setLayoutParams(title);
            holder.itemView.setOnFocusChangeListener((v,focused)->{int index=holder.getBindingAdapterPosition();holder.label.setTextColor(focused?TvUi.CORAL:TvUi.IVORY);holder.label.setPaintFlags(focused?holder.label.getPaintFlags()|android.graphics.Paint.UNDERLINE_TEXT_FLAG:holder.label.getPaintFlags()&~android.graphics.Paint.UNDERLINE_TEXT_FLAG);holder.poster.setAlpha(focused?1f:.8f);if(focused&&index!=NO_POSITION){if(focusTarget>=0&&index!=focusTarget)return;select(index);if(v.getTop()!=getPaddingTop()&&focusTarget<0)focus(index);}});
            holder.itemView.setOnClickListener(v->{int index=holder.getBindingAdapterPosition();if(!enabled||index==NO_POSITION)return;CatalogBrowser.Row chosen=page.rows().get(index);if(chosen.target()!=null)actions.open(chosen,index);else if(chosen.play()!=null)actions.play(chosen.play(),index);});
            holder.itemView.setOnKeyListener((v,key,event)->{if(event.getAction()!=KeyEvent.ACTION_DOWN||!enabled)return false;int index=holder.getBindingAdapterPosition();if(index==NO_POSITION)return false;if(key==KeyEvent.KEYCODE_DPAD_DOWN)return step(index,1);if(key==KeyEvent.KEYCODE_DPAD_UP)return step(index,-1);return false;});}
    }
    private static final class Card extends ViewHolder {final ImageView poster;final TextView label,watching;Card(View root,ImageView poster,TextView label,TextView watching){super(root);this.poster=poster;this.label=label;this.watching=watching;}}
}
