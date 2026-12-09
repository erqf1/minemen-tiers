package de.erqf1.minementiers;

/** Added to text displays by a mixin: remembers which badge their cached lines were built with. */
public interface TextDisplayTierState {

    String minemenTiers$badgeKey();

    /** Stores the key and drops the cached lines when it changed, so the text is laid out again. */
    void minemenTiers$updateBadgeKey(String key);
}
