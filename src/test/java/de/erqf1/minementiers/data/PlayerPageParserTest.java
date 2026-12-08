package de.erqf1.minementiers.data;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class PlayerPageParserTest {

    static String fixture(String name) throws IOException {
        try (InputStream in = PlayerPageParserTest.class.getResourceAsStream("/fixtures/" + name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void parsesModernKitsWithTiersAndColours() throws IOException {
        PlayerStats stats = PlayerPageParser.parse(fixture("modern.html"));
        assertEquals(7, stats.kits().size());

        KitStat cart = stats.bySlug().get("xbowcart");
        assertEquals("Cart", cart.name());
        assertEquals("tnt_minecart", cart.iconItem());
        assertEquals("HT3", cart.tier());
        assertEquals(0xF2A65E, cart.tierColor());
        assertEquals(1899, cart.rating());

        assertEquals("LT3", stats.bySlug().get("macefight").tier());
        assertEquals("MT4", stats.bySlug().get("sword").tier());
        assertEquals(-1, stats.bySlug().get("sword").rating());
    }

    @Test
    void kitWithoutTierDoesNotBorrowTheNextOne() throws IOException {
        PlayerStats stats = PlayerPageParser.parse(fixture("modern.html"));
        KitStat axe = stats.bySlug().get("axe");
        assertFalse(axe.hasTier(), "axe has no tier on the page");
        assertEquals(1675, axe.rating());
    }

    @Test
    void parsesOverallCard() throws IOException {
        PlayerStats stats = PlayerPageParser.parse(fixture("modern.html"));
        assertNotNull(stats.overall());
        assertEquals("HT3", stats.overall().tier());
        assertEquals(2054, stats.overall().rating());
        assertEquals("HT3", stats.find(GameMode.byId("overall")).tier());
    }

    @Test
    void findsModesBySlugAndFallsBackToIcon() throws IOException {
        PlayerStats stats = PlayerPageParser.parse(fixture("modern.html"));
        assertEquals("LT3", stats.find(GameMode.byId("mace")).tier());
        assertEquals("HT3", stats.find(GameMode.byId("cart")).tier());
        // slug on the page is unknown, the netherite_sword icon identifies it
        assertEquals("HT4", stats.find(GameMode.byId("netherite_potion")).tier());
        assertNull(stats.find(GameMode.byId("smp")));
    }

    @Test
    void parsesWholeSeasonOneRangeFromLt5ToHt1() throws IOException {
        PlayerStats stats = PlayerPageParser.parse(fixture("modern.html"));
        KitStat crystal = stats.find(GameMode.byId("crystal"));
        assertEquals("HT1", crystal.tier());
        assertEquals(0xFFD65A, crystal.tierColor());
        assertEquals("LT5", stats.find(GameMode.byId("uhc")).tier());
    }

    @Test
    void acceptsEveryTierShapeAndRejectsOtherText() {
        for (String tier : new String[]{"HT1", "MT1", "LT1", "HT2", "MT3", "LT4", "HT5", "MT5", "LT5", "HT6", "LT10"}) {
            String html = "<a class=\"practice-kit-card\" href=\"/player/X/practice/modern/sword\"><h3>Sword</h3>"
                    + "<span class=\"practice-ranked-title\" style=\"color: #123456\"><i class=\"fas fa-gem\"></i><span>" + tier + "</span></span></a>";
            assertEquals(tier, PlayerPageParser.parse(html).kits().get(0).tier(), tier);
        }
        String unranked = "<a class=\"practice-kit-card\" href=\"/player/X/practice/modern/sword\"><h3>Sword</h3>"
                + "<span class=\"practice-ranked-title\"><span>Unranked</span></span></a>";
        assertNull(PlayerPageParser.parse(unranked).kits().get(0).tier());
    }

    @Test
    void garbageGivesEmptyStats() {
        assertTrue(PlayerPageParser.parse("").isEmpty());
        assertTrue(PlayerPageParser.parse(null).isEmpty());
        assertTrue(PlayerPageParser.parse("<html><body>Error 404</body></html>").isEmpty());
        assertTrue(PlayerPageParser.parse("<a class=\"practice-kit-card\" href=\"/x\">").kits().isEmpty());
    }

    @Test
    void numbers() {
        assertEquals(1307, PlayerPageParser.parseNumber("1,307 ELO"));
        assertEquals(-1, PlayerPageParser.parseNumber("none"));
        assertEquals(-1, PlayerPageParser.parseNumber(null));
    }
}
