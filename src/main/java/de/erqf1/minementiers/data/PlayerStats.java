package de.erqf1.minementiers.data;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Everything parsed from one player page of one section.
 *
 * @param overall the global card: its tier (modern only) and rating
 * @param kits    the kit cards in page order
 */
public record PlayerStats(KitStat overall, List<KitStat> kits) {

    public static final PlayerStats EMPTY = new PlayerStats(null, List.of());

    public boolean isEmpty() {
        return overall == null && kits.isEmpty();
    }

    public Map<String, KitStat> bySlug() {
        return kits.stream().collect(Collectors.toMap(KitStat::slug, Function.identity(), (a, b) -> a));
    }

    /** Finds the card for a mode: by slug first, then by icon, because the site has no stable ids. */
    public KitStat find(GameMode mode) {
        if (mode.isOverall()) {
            return overall;
        }
        for (KitStat kit : kits) {
            if (mode.slugs().contains(kit.slug())) {
                return kit;
            }
        }
        for (KitStat kit : kits) {
            if (mode.matchIcons().contains(kit.iconItem())) {
                return kit;
            }
        }
        return null;
    }
}
