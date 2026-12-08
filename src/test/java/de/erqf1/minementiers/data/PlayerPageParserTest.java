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
        assertEquals(5, stats.kits().size());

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
        assertNull(stats.find(GameMode.byId("crystal")));
    }

    @Test
    void parsesClassicElo() throws IOException {
        PlayerStats stats = PlayerPageParser.parse(fixture("classic.html"));
        assertEquals(2, stats.kits().size());
        KitStat nodebuff = stats.find(GameMode.byId("nodebuff"));
        assertEquals(1307, nodebuff.rating());
        assertFalse(nodebuff.hasTier());
        assertFalse(stats.find(GameMode.byId("sumo")).hasRating());
        assertEquals(3211, stats.overall().rating());
        assertNull(stats.overall().tier());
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
