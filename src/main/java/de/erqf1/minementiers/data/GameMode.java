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

    public boolean isOverall() {
        return slugs.contains(OVERALL_SLUG);
    }

    private static char g(int i) {
        return (char) (0xE100 + i);
    }

    /** All modes in hotkey order. Modern modes first: they are the ones with tiers. */
    public static final List<GameMode> ALL = List.of(
            // Modern practice (1.21): ranked tiers HT/MT/LT 1-5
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
            new GameMode("shieldless_uhc", "Shieldless UHC", Section.MODERN, Set.of("shieldless_uhc", "shieldless-uhc"), Set.of(), g(12), "minecraft:item/golden_carrot.png"),

            // Classic practice (1.8): no tiers on the site, so the ELO is shown
            new GameMode("classic_overall", "Classic Overall", Section.CLASSIC, Set.of(OVERALL_SLUG), Set.of(), g(20), "minecraft:item/iron_sword.png"),
            new GameMode("nodebuff", "NoDebuff", Section.CLASSIC, Set.of("nodebuff"), Set.of("373-16421"), g(21), "minecraft:item/splash_potion.png"),
            new GameMode("sumo", "Sumo", Section.CLASSIC, Set.of("sumo"), Set.of("420-0"), g(22), "minecraft:item/lead.png"),
            new GameMode("builduhc", "BuildUHC", Section.CLASSIC, Set.of("builduhc"), Set.of("327-0"), g(23), "minecraft:item/lava_bucket.png"),
            new GameMode("boxing", "Boxing", Section.CLASSIC, Set.of("boxing"), Set.of("311-0"), g(24), "minecraft:item/diamond_chestplate.png"),
            new GameMode("bridges", "Bridge", Section.CLASSIC, Set.of("bridges"), Set.of("159-11"), g(25), "minecraft:block/blue_terracotta.png"),
            new GameMode("bedfight", "Bed Fight", Section.CLASSIC, Set.of("bedfight"), Set.of("355-0"), g(26), "minecraft:block/red_wool.png"),
            new GameMode("fireballfight", "Fireball Fight", Section.CLASSIC, Set.of("fireballfight"), Set.of("385-0"), g(27), "minecraft:item/fire_charge.png"),
            new GameMode("battlerush", "Battle Rush", Section.CLASSIC, Set.of("battlerush"), Set.of("111-0"), g(28), "minecraft:item/rabbit_foot.png"),
            new GameMode("classic", "Classic", Section.CLASSIC, Set.of("classic"), Set.of("276-0"), g(29), "minecraft:item/diamond_sword.png"),
            new GameMode("finaluhc", "Final UHC", Section.CLASSIC, Set.of("finaluhc"), Set.of("278-0"), g(30), "minecraft:item/diamond_pickaxe.png"),
            new GameMode("pearlfight", "Pearl Fight", Section.CLASSIC, Set.of("pearlfight"), Set.of("368-0"), g(31), "minecraft:item/ender_pearl.png"),
            new GameMode("skywars", "Sky Wars", Section.CLASSIC, Set.of("skywars"), Set.of("381-0"), g(32), "minecraft:item/ender_eye.png"),
            new GameMode("archer", "Archer", Section.CLASSIC, Set.of("archer"), Set.of("261-0"), g(33), "minecraft:item/bow.png")
    );

    public static GameMode byId(String id) {
        for (GameMode mode : ALL) {
            if (mode.id().equals(id)) {
                return mode;
            }
        }
        return null;
    }
}
