package de.erqf1.minementiers.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GameModeTest {

    @Test
    void idsAndGlyphsAreUnique() {
        Set<String> ids = new HashSet<>();
        Set<Character> glyphs = new HashSet<>();
        for (GameMode mode : GameMode.ALL) {
            assertTrue(ids.add(mode.id()), "duplicate id " + mode.id());
            assertTrue(glyphs.add(mode.glyph()), "duplicate glyph for " + mode.id());
        }
        assertEquals("overall", GameMode.ALL.get(0).id(), "default mode comes first");
    }

    @Test
    void everyGlyphIsInTheFontWithTheRightTexture() throws Exception {
        Map<Character, String> font = new HashMap<>();
        try (InputStream in = GameModeTest.class.getResourceAsStream("/assets/minemen-tiers/font/icons.json")) {
            assertNotNull(in);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement p : root.getAsJsonArray("providers")) {
                JsonObject provider = p.getAsJsonObject();
                JsonArray chars = provider.getAsJsonArray("chars");
                font.put(chars.get(0).getAsString().charAt(0), provider.get("file").getAsString());
            }
        }
        for (GameMode mode : GameMode.ALL) {
            assertEquals(mode.texture(), font.get(mode.glyph()), "font entry for " + mode.id());
        }
    }

    @Test
    void everyTextureExistsInTheGame() {
        for (GameMode mode : GameMode.ALL) {
            String path = "assets/minecraft/textures/" + mode.texture().substring("minecraft:".length());
            assertNotNull(GameModeTest.class.getClassLoader().getResource(path), "missing vanilla texture " + path);
        }
    }
}
