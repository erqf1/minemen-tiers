package de.erqf1.minementiers.data;

import java.util.List;
import java.util.Set;

/**
 * A mode the hotkey can cycle through.
 *
 * @param id         stable id, stored in the config
 * @param label      name shown in the action bar
 * @param section    which player page holds the data
 * @param slugs      card slugs on minemen.club that belong to this mode
 * @param matchIcons card icon file names that belong to this mode (fallback when the slug is unknown)
 * @param glyph      private-use character drawn by the {@code minemen-tiers:icons} font
 * @param texture    vanilla texture the glyph shows, relative to {@code textures/}
 */
public record GameMode(String id, String label, Section section, Set<String> slugs, Set<String> matchIcons,
                       char glyph, String texture) {

    public static final String OVERALL_SLUG = "@overall";
    public static final String BEST_SLUG = "@best";

    public boolean isOverall() {
        return slugs.contains(OVERALL_SLUG);
    }

    /** The "Best" mode: the player's highest tier in any kit, shown with that kit's icon. */
    public boolean isBest() {
        return slugs.contains(BEST_SLUG);
    }

    private static char g(int i) {
        return (char) (0xE100 + i);
    }

    /** All modes in hotkey order: Modern Practice (1.21) kits with ranked tiers LT5 to HT1. */
    public static final List<GameMode> ALL = List.of(
            new GameMode("best", "Best", Section.MODERN, Set.of(BEST_SLUG), Set.of(), g(13), "minecraft:item/diamond.png"),
            new GameMode("overall", "Overall", Section.MODERN, Set.of(OVERALL_SLUG), Set.of("nether_star"), g(0), "minecraft:item/nether_star.png"),
            new GameMode("sword", "Sword", Section.MODERN, Set.of("sword"), Set.of("diamond_sword"), g(1), "minecraft:item/diamond_sword.png"),
            new GameMode("mace", "Mace", Section.MODERN, Set.of("macefight", "mace"), Set.of("mace"), g(2), "minecraft:item/mace.png"),
            new GameMode("crystal", "Crystal", Section.MODERN, Set.of("crystal_netherrite", "crystal"), Set.of("end_crystal"), g(3), "minecraft:item/end_crystal.png"),
            new GameMode("spear_mace", "Spear Mace", Section.MODERN, Set.of("spear", "spear-mace"), Set.of("netherite_spear"), g(4), "minecraft:item/netherite_spear.png"),
            new GameMode("diamond_smp", "Diamond SMP", Section.MODERN, Set.of("diamond_smp", "diamond-smp"), Set.of("chorus_fruit"), g(5), "minecraft:item/chorus_fruit.png"),
            new GameMode("smp", "SMP", Section.MODERN, Set.of("smp"), Set.of("shield"), g(6), "minecraft:item/totem_of_undying.png"),
            new GameMode("uhc", "UHC", Section.MODERN, Set.of("uhc"), Set.of("golden_apple"), g(7), "minecraft:item/golden_apple.png"),
            new GameMode("cart", "Cart", Section.MODERN, Set.of("xbowcart"), Set.of("tnt_minecart"), g(8), "minecraft:item/tnt_minecart.png"),
            new GameMode("netherite_potion", "Netherite Potion", Section.MODERN, Set.of("potion_netherite", "netherite-potion"), Set.of("netherite_sword"), g(9), "minecraft:item/netherite_sword.png"),
            new GameMode("diamond_potion", "Diamond Potion", Section.MODERN, Set.of("potion_diamond", "diamond-potion"), Set.of("splash_potion_strong_healing"), g(10), "minecraft:item/splash_potion.png"),
            new GameMode("axe", "Axe", Section.MODERN, Set.of("axe"), Set.of("diamond_axe"), g(11), "minecraft:item/diamond_axe.png"),
            new GameMode("shieldless_uhc", "Shieldless UHC", Section.MODERN, Set.of("shieldless_uhc", "shieldless-uhc"), Set.of(), g(12), "minecraft:item/golden_carrot.png")
    );

    /** The kit mode a card belongs to, or {@code null} for kits the mod does not know. */
    public static GameMode forKit(PlayerStats stats, KitStat kit) {
        for (GameMode mode : ALL) {
            if (!mode.isBest() && !mode.isOverall() && stats.find(mode) == kit) {
                return mode;
            }
        }
        return null;
    }

    public static GameMode byId(String id) {
        for (GameMode mode : ALL) {
            if (mode.id().equals(id)) {
                return mode;
            }
        }
        return null;
    }
}
