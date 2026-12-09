package de.erqf1.minementiers.data;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStatsTest {

    @Test
    void cardWithoutIconAndUnknownSlugDoesNotThrow() {
        KitStat unknown = new KitStat("brand_new_kit", "New Kit", null, "HT2", -1, 1500);
        KitStat sword = new KitStat("sword", "Sword", "diamond_sword", "LT3", -1, 1400);
        PlayerStats stats = new PlayerStats(null, List.of(unknown, sword));

        for (GameMode mode : GameMode.ALL) {
            assertDoesNotThrow(() -> stats.find(mode), mode.id());
        }
        assertSame(sword, stats.find(GameMode.byId("sword")));
        assertNull(stats.find(GameMode.byId("mace")));
        assertSame(unknown, stats.find(GameMode.byId("best")), "best still counts kits the mod does not know");
        assertNull(GameMode.forKit(stats, unknown), "no icon mode for an unknown kit");
    }
}
