package com.scotty.disneyhulutv;

import java.util.Locale;

/** Presentation of an own title's reported progress or exact local checkpoint. */
record WatchTime(long played,long duration,long remaining,double percent,boolean estimated,String state,String source) {
    static final WatchTime UNKNOWN=new WatchTime(-1,0,-1,-1,false,"","unknown");
    static WatchTime provider(long duration,double percentage,long secondsRemaining){
        long total=Math.max(0,duration),left=secondsRemaining>=0&&secondsRemaining<=Long.MAX_VALUE/1000?secondsRemaining*1000:-1;
        double pct=Double.isFinite(percentage)&&percentage>=0&&percentage<=100?percentage:-1;
        if(pct==100)return new WatchTime(total,total,0,100,false,"watched","provider_percentage");
        if(pct==0)return new WatchTime(0,total,total>0?total:-1,0,false,"unwatched","provider_percentage");
        if(left>0&&total>0&&left<=total){long position=total-left;return new WatchTime(position,total,left,100d*position/total,false,"in_progress","provider_remaining");}
        if(pct>0&&total>0){long position=Math.min(total,Math.round(total*pct/100d));return new WatchTime(position,total,total-position,pct,true,"in_progress","provider_percentage");}
        if(left>0)return new WatchTime(-1,total,left,pct,false,"in_progress","provider_remaining");
        return pct>0?new WatchTime(-1,total,-1,pct,false,"in_progress","provider_percentage"):UNKNOWN;
    }
    static WatchTime local(PlaybackProgress.State value){
        if(value==null||value.duration()<=0||value.position()<0)return UNKNOWN;
        long position=Math.min(value.duration(),value.position());
        return new WatchTime(position,value.duration(),Math.max(0,value.duration()-position),value.completed()?100:100d*position/value.duration(),false,value.completed()?"watched":position==0?"unwatched":"in_progress","local_checkpoint");
    }
    boolean known(){return !state.isEmpty();}
    String label(){
        if(state.equals("watched"))return "Watched";
        if(state.equals("unwatched"))return "Unwatched";
        String approximate=estimated?"~":"";
        if(played>=0)return approximate+clock(played)+" played"+(remaining>=0?"  ·  "+approximate+clock(remaining)+" left":"");
        if(remaining>=0)return (percent>0?percentage()+"% watched  ·  ":"")+clock(remaining)+" left";
        return percent>0?percentage()+"% watched":"";
    }
    String leftLabel(){return state.equals("watched")?"Watched":remaining>=0?(estimated?"~":"")+clock(remaining)+" left":"";}
    private String percentage(){return percent==(long)percent?Long.toString((long)percent):String.format(Locale.ROOT,"%.1f",percent);}
    static String clock(long milliseconds){long seconds=Math.max(0,milliseconds)/1000;return seconds>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60):String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);}
}
