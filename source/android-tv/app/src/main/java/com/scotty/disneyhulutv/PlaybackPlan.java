package com.scotty.disneyhulutv;

import java.net.URI;

/** Ephemeral signed URLs and account credentials; never serialize this object. */
final class PlaybackPlan {
    final String manifest,license,access,parentOperation;
    final String mediaId,fguid;
    final CatalogBrowser.PlayRef resolved;
    final long position;
    PlaybackPlan(String manifest,String license,String access,long position,String parentOperation,String mediaId,String fguid,CatalogBrowser.PlayRef resolved){this.manifest=manifest;this.license=license;this.access=access;this.position=position;this.parentOperation=parentOperation;this.mediaId=mediaId;this.fguid=fguid;this.resolved=resolved;}
    PlaybackPlan at(long value){return new PlaybackPlan(manifest,license,access,Math.max(0,value),parentOperation,mediaId,fguid,resolved);}
    static boolean https(String address){try{URI u=new URI(address);return "https".equals(u.getScheme())&&u.getHost()!=null&&u.getRawUserInfo()==null&&u.getRawFragment()==null&&(u.getPort()==-1||u.getPort()==443);}catch(Exception e){return false;}}
    @Override public String toString(){return "[redacted playback plan]";}
}
