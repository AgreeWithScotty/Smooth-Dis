package com.scotty.disneyhulutv;

import android.content.Context;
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
    private boolean enabled=true;
    private long lastFrontier;

    ContentRail(Context context,TvUi ui,TvUi.Stage stage,CatalogBrowser.Page page,int initial,ArtworkLoader artwork,Diagnostics log,TvUi.Actions actions,BiConsumer<CatalogBrowser.Row,Integer> selection){
        super(context);this.ui=ui;this.stage=stage;this.page=page;this.artwork=artwork;this.log=log;this.actions=actions;this.selection=selection;
        selected=Math.max(0,Math.min(initial,Math.max(0,page.rows().size()-1)));
        layout=new LinearLayoutManager(context);layout.setInitialPrefetchItemCount(12);setLayoutManager(layout);setAdapter(cards);setItemAnimator(null);setHasFixedSize(true);setItemViewCacheSize(8);
        setClipToPadding(true);setVerticalScrollBarEnabled(false);setOverScrollMode(OVER_SCROLL_NEVER);setContentDescription("Content titles");setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        // Returned pages are warmed before first display; restoration uses the private disk cache.
        available=Math.min(page.rows().size(),selected+3);refreshReady();
        addOnScrollListener(new OnScrollListener(){@Override public void onScrolled(RecyclerView view,int dx,int dy){int last=layout.findLastVisibleItemPosition();if(last>=0)warm(Math.max(selected,last));}});
        post(()->{if(!page.rows().isEmpty()){select(selected);restore(selected,selected*ITEM_HEIGHT);}else actions.prefetch(0);});
        log.event("content_rail_displayed","catalog_ui","success",null,Diagnostics.obj("side","left","columns",1,"prepared_rows",available,"loaded_rows",page.rows().size(),"page_buttons",false,"card_frames",false,"artwork_ahead",ART_AHEAD));
    }
    CatalogBrowser.Row current(){return page.rows().isEmpty()?null:page.rows().get(selected);}
    void update(CatalogBrowser.Page value){page=value;warmed=-1;refreshReady();warm(selected);}
    void controlsEnabled(boolean value){enabled=value;for(int i=0;i<getChildCount();i++)getChildAt(i).setEnabled(value);}
    int scrollValue(){int first=layout.findFirstVisibleItemPosition();View item=layout.findViewByPosition(first);return first<0?0:first*ITEM_HEIGHT-(item==null?0:item.getTop());}
    void restore(int index,int scroll){if(page.rows().isEmpty())return;selected=Math.max(0,Math.min(index,page.rows().size()-1));available=Math.max(available,Math.min(page.rows().size(),selected+3));cards.notifyDataSetChanged();int first=Math.max(0,Math.min(scroll/ITEM_HEIGHT,available-1));layout.scrollToPositionWithOffset(first,-Math.max(0,scroll)%ITEM_HEIGHT);post(()->focus(selected));}
    private void select(int index){pending=-1;selected=index;stage.selected=index;selection.accept(page.rows().get(index),index);warm(index);log.event("content_rail_focus","catalog_ui","success",null,Diagnostics.obj("index",index,"loaded_rows",page.rows().size(),"prepared_rows",available,"poster_ready",artwork.ready(page.rows().get(index).info().art().poster())));}
    private void warm(int index){
        actions.prefetch(index);if(index==warmed)return;warmed=index;int from=Math.max(0,index-6),end=Math.min(page.rows().size(),index+ART_AHEAD+1);
        for(int i=from;i<end;i++){String address=page.rows().get(i).info().art().poster();artwork.preload(address).thenRun(()->post(this::refreshReady));}
        artwork.prepare(page.rows(),Math.max(0,index-1),index+5,true);
    }
    private void refreshReady(){int before=available;boolean keepFocus=hasFocus();int focused=selected;while(available<page.rows().size()&&artwork.ready(page.rows().get(available).info().art().poster()))available++;if(available>before){cards.notifyItemRangeInserted(before,available-before);if(keepFocus)post(()->{if(enabled&&selected==focused)focus(focused);});}
        if(pending>=0&&pending<available&&hasFocus()){int next=pending;pending=-1;focus(next);}}
    private void focus(int index){if(!enabled||index<0||index>=available)return;View row=layout.findViewByPosition(index);if(row!=null){row.requestFocusFromTouch();return;}layout.scrollToPositionWithOffset(index,ITEM_HEIGHT);post(()->{View target=layout.findViewByPosition(index);if(target!=null)target.requestFocusFromTouch();});}
    private boolean step(int index,int delta){int next=index+delta;if(next<0)return false;if(next>=page.rows().size()&&page.next()==null)return true;
        if(next<available)focus(next);else{pending=next;warm(index);long now=SystemClock.elapsedRealtime();if(now-lastFrontier>2000){lastFrontier=now;log.event("content_rail_buffer_edge","catalog_ui","progress",null,Diagnostics.obj("index",index,"loaded_rows",page.rows().size(),"prepared_rows",available,"filled_viewport_retained",true,"next_page",page.next()!=null));}}return true;}
    private final class Cards extends Adapter<Card> {
        Cards(){setHasStableIds(true);}
        @Override public long getItemId(int position){return position+1L;}
        @Override public int getItemCount(){return available;}
        @Override public Card onCreateViewHolder(ViewGroup parent,int type){FrameLayout box=new FrameLayout(getContext());box.setLayoutParams(new RecyclerView.LayoutParams(142,ITEM_HEIGHT));box.setDefaultFocusHighlightEnabled(false);box.setFocusable(true);box.setClickable(true);box.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            ImageView poster=new ImageView(getContext());poster.setScaleType(ImageView.ScaleType.CENTER_CROP);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(83,105);ip.leftMargin=29;ip.topMargin=4;box.addView(poster,ip);
            TextView label=ui.text("",13,true);label.setGravity(Gravity.CENTER);label.setMaxLines(2);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(134,28);lp.leftMargin=4;lp.topMargin=110;box.addView(label,lp);return new Card(box,poster,label);}
        @Override public void onBindViewHolder(Card holder,int position){CatalogBrowser.Row row=page.rows().get(position);holder.label.setText(row.label());holder.label.setTextColor(holder.itemView.hasFocus()?TvUi.CORAL:TvUi.IVORY);holder.poster.setAlpha(holder.itemView.hasFocus()?1f:.8f);holder.itemView.setContentDescription(row.label());holder.itemView.setEnabled(enabled);artwork.show(holder.poster,row.info().art().poster());
            holder.itemView.setOnFocusChangeListener((v,focused)->{int index=holder.getBindingAdapterPosition();holder.label.setTextColor(focused?TvUi.CORAL:TvUi.IVORY);holder.label.setPaintFlags(focused?holder.label.getPaintFlags()|android.graphics.Paint.UNDERLINE_TEXT_FLAG:holder.label.getPaintFlags()&~android.graphics.Paint.UNDERLINE_TEXT_FLAG);holder.poster.setAlpha(focused?1f:.8f);if(focused&&index!=NO_POSITION)select(index);});
            holder.itemView.setOnClickListener(v->{int index=holder.getBindingAdapterPosition();if(!enabled||index==NO_POSITION)return;CatalogBrowser.Row chosen=page.rows().get(index);if(chosen.target()!=null)actions.open(chosen,index);else if(chosen.play()!=null)actions.play(chosen.play(),index);});
            holder.itemView.setOnKeyListener((v,key,event)->{if(event.getAction()!=KeyEvent.ACTION_DOWN||!enabled)return false;int index=holder.getBindingAdapterPosition();if(index==NO_POSITION)return false;if(key==KeyEvent.KEYCODE_DPAD_DOWN)return step(index,1);if(key==KeyEvent.KEYCODE_DPAD_UP)return step(index,-1);return false;});}
    }
    private static final class Card extends ViewHolder {final ImageView poster;final TextView label;Card(View root,ImageView poster,TextView label){super(root);this.poster=poster;this.label=label;}}
}
