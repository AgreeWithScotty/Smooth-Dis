package com.scotty.disneyhulutv;

/** Opaque provider context is retained only in memory and never sent to diagnostics. */
final class WatchlistAction {
    final Object pageInfo,actionInfo;
    WatchlistAction(Object pageInfo,Object actionInfo){this.pageInfo=pageInfo;this.actionInfo=actionInfo;}
    @Override public String toString(){return "[redacted provider watchlist context]";}
}
