package de.erqf1.minementiers.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads tiers and ratings from the HTML of {@code https://minemen.club/player/<name>/practice/<section>}.
 * Minemen Club has no public JSON API for this, the page is rendered on the server.
 * Regular expressions keep the mod free of an HTML library; every field is optional so a layout
 * change degrades to "no data" instead of an exception.
 */
public final class PlayerPageParser {

    private static final String CARD_START = "class=\"practice-kit-card\"";
    private static final Pattern HREF = Pattern.compile("href=\"[^\"]*/practice/[a-z]+/([A-Za-z0-9_\\-]+)\"");
    private static final Pattern IMG = Pattern.compile("<img[^>]*src=\"[^\"]*/([A-Za-z0-9_\\-]+)\\.png\"");
    private static final Pattern H3 = Pattern.compile("<h3>([^<]*)</h3>");
    private static final Pattern TIER = Pattern.compile(
            "class=\"practice-ranked-title\"(?:\\s+style=\"[^\"]*?color:\\s*#([0-9A-Fa-f]{6})[^\"]*\")?[^>]*>(?:\\s*<i[^>]*></i>)?\\s*<span>([^<]+)</span>");
    private static final Pattern RANKED = Pattern.compile(
            "class=\"practice-kit-ranked-elo\"[^>]*>(?:\\s*<i[^>]*></i>)?\\s*<span>\\s*([0-9][0-9,.]*)");
    private static final Pattern GLOBAL_CARD = Pattern.compile(
            "class=\"practice-global-card\"(.*?)</div>", Pattern.DOTALL);
    private static final Pattern GLOBAL_RATING = Pattern.compile("<strong>\\s*([0-9][0-9,.]*)\\s*</strong>");
    private static final Pattern TIER_TEXT = Pattern.compile("^[HML]T[1-9][0-9]?$");

    private PlayerPageParser() {
    }

    public static PlayerStats parse(String html) {
        if (html == null || html.isEmpty()) {
            return PlayerStats.EMPTY;
        }
        List<KitStat> kits = new ArrayList<>();
        int pos = html.indexOf(CARD_START);
        while (pos >= 0) {
            // A card is one <a> element without nested links: from its "<a" to its "</a>".
            int tagStart = html.lastIndexOf("<a", pos);
            int end = html.indexOf("</a>", pos);
            if (end < 0) {
                end = html.length();
            }
            KitStat kit = parseCard(html.substring(tagStart >= 0 ? tagStart : pos, end));
            if (kit != null) {
                kits.add(kit);
            }
            pos = html.indexOf(CARD_START, end);
        }
        return new PlayerStats(parseGlobal(html), List.copyOf(kits));
    }

    private static KitStat parseCard(String card) {
        Matcher href = HREF.matcher(card);
        if (!href.find()) {
            return null;
        }
        String slug = href.group(1).toLowerCase(Locale.ROOT);
        String icon = find(IMG, card, 1);
        String name = find(H3, card, 1);
        String[] tier = findTier(card);
        int rating = parseNumber(find(RANKED, card, 1));
        return new KitStat(slug, name == null ? slug : unescape(name.trim()), icon, tier[0], parseColor(tier[1]), rating);
    }

    private static KitStat parseGlobal(String html) {
        Matcher m = GLOBAL_CARD.matcher(html);
        if (!m.find()) {
            return null;
        }
        String body = m.group(1);
        String[] tier = findTier(body);
        int rating = parseNumber(find(GLOBAL_RATING, body, 1));
        if (tier[0] == null && rating < 0) {
            return null;
        }
        return new KitStat(GameMode.OVERALL_SLUG, "Overall", null, tier[0], parseColor(tier[1]), rating);
    }

    /** @return {tier, colourHex}; both may be null */
    private static String[] findTier(String text) {
        Matcher m = TIER.matcher(text);
        if (m.find()) {
            String tier = m.group(2).trim().toUpperCase(Locale.ROOT);
            if (TIER_TEXT.matcher(tier).matches()) {
                return new String[]{tier, m.group(1)};
            }
        }
        return new String[]{null, null};
    }

    private static String find(Pattern pattern, String text, int group) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(group) : null;
    }

    static int parseNumber(String text) {
        if (text == null) {
            return -1;
        }
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 9) {
            return -1;
        }
        return Integer.parseInt(digits);
    }

    private static int parseColor(String hex) {
        if (hex == null) {
            return -1;
        }
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String unescape(String s) {
        return s.replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"")
                .replace("&lt;", "<").replace("&gt;", ">");
    }
}
