package com.scotty.disneyhulutv;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.scotty.disneyhulutv.CatalogBrowser.Page;
import com.scotty.disneyhulutv.CatalogBrowser.PlayRef;
import com.scotty.disneyhulutv.CatalogBrowser.Ref;
import com.scotty.disneyhulutv.CatalogBrowser.Row;

/** Follow Disney's episode references, never the next tile in a mixed collection. */
final class EpisodeSequence {
    interface Read { Page browse(Ref ref) throws Exception; }
    record Step(Page page, String season, int index, int seasonIndex) {
        PlayRef play() { return page.rows().get(index).play(); }
    }
    private static final Pattern NUMBERED = Pattern.compile("(?i)Season\\s+(\\d+)");
    private static int number(Row row) {
        Matcher label = NUMBERED.matcher(row.label().trim());
        return label.matches() && label.group(1).length() < 6 ? Integer.parseInt(label.group(1)) : -1;
    }
    private static boolean same(PlayRef a, PlayRef b) {
        if (a == null || b == null) return false;
        return a.equals(b) || (!a.resourceId().isEmpty() && a.resourceId().equals(b.resourceId()))
                || (a.resourceId().isEmpty() && b.resourceId().isEmpty() && !a.deeplinkId().isEmpty()
                    && a.deeplinkId().equals(b.deeplinkId()));
    }
    private static boolean season(Ref ref) { return ref != null && ref.kind().equals("season"); }

    static Step following(Page episodes, String seasonId, Page series, int current,
                          PlayRef watched, Read read) throws Exception {
        if (seasonId == null || watched == null || watched.linear()) return null;
        // Continue Watching can supply a previously recorded season. Relocate the
        // exact play action instead of relying on an index from a different list.
        if (episodes == null) {
            episodes = read.browse(new Ref("season", seasonId, 0));
            current = -1;
        }
        int parent = -1;
        Set<Ref> visited = new HashSet<>();
        for (;;) {
            if (!episodes.info().kind().equals("season")) return null;
            if (current < 0 && parent < 0) {
                for (int i = 0; i < episodes.rows().size(); i++) {
                    if (same(episodes.rows().get(i).play(), watched)) { current = i; break; }
                }
            }
            if (current >= 0 && (current >= episodes.rows().size()
                    || !same(episodes.rows().get(current).play(), watched))) return null;
            if ((current >= 0 || parent >= 0) && current + 1 < episodes.rows().size()) {
                Step next = new Step(episodes, seasonId, current + 1, parent);
                if (next.play() == null || next.play().linear() || same(next.play(), watched)) return null;
                return next;
            }
            Ref cursor = episodes.next();
            if (cursor != null) {
                if (!season(cursor) || !cursor.id().equals(seasonId) || !visited.add(cursor))
                    throw new IOException("Invalid episode pagination cursor");
                Page more = read.browse(cursor);
                if (!more.info().kind().equals("season") || (more.next() != null
                        && more.next().offset() <= cursor.offset())) throw new IOException("Episode page did not advance");
                episodes = episodes.append(more);
                continue;
            }
            // Do not auto-play extras, an unnumbered season, or a different series.
            if (current < 0 || series == null || parent >= 0 || !episodes.pagination().isEmpty()) return null;
            for (int i = 0; i + 1 < series.rows().size(); i++) {
                Row from = series.rows().get(i), to = series.rows().get(i + 1);
                if (!season(from.target()) || !from.target().id().equals(seasonId)) continue;
                if (number(from) < 1 || number(to) != number(from) + 1 || !season(to.target())
                        || to.target().id().equals(seasonId)) return null;
                parent = i + 1;
                seasonId = to.target().id();
                episodes = read.browse(to.target());
                current = -1;
                break;
            }
            if (parent < 0) return null;
        }
    }
}
