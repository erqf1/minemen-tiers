package de.erqf1.minementiers.data;

/**
 * One kit card from a Minemen Club player page.
 *
 * @param slug      last path segment of the card link, for example {@code macefight}
 * @param name      display name, for example {@code Mace}
 * @param iconItem  item file name of the card icon without extension, for example {@code mace}
 * @param tier      tier text such as {@code HT3}, or {@code null} when the player has none in this kit
 * @param tierColor RGB colour the site uses for the tier, or {@code -1}
 * @param rating    ranked rating or ELO, or {@code -1} when the card shows none
 */
public record KitStat(String slug, String name, String iconItem, String tier, int tierColor, int rating) {

    public boolean hasTier() {
        return tier != null && !tier.isEmpty();
    }

    public boolean hasRating() {
        return rating >= 0;
    }

    /**
     * Sort key for tiers, lower is better: HT1 &lt; MT1 &lt; LT1 &lt; HT2 &lt; ... &lt; LT5.
     * {@link Integer#MAX_VALUE} when there is no tier.
     */
    public int tierRank() {
        if (!hasTier() || tier.length() < 3) {
            return Integer.MAX_VALUE;
        }
        int level;
        try {
            level = Integer.parseInt(tier.substring(2));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
        int sub = switch (tier.charAt(0)) {
            case 'H' -> 0;
            case 'M' -> 1;
            default -> 2;
        };
        return level * 3 + sub;
    }
}
