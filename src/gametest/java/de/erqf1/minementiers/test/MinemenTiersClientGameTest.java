package de.erqf1.minementiers.test;

import de.erqf1.minementiers.MinemenTiersClient;
import de.erqf1.minementiers.ModConfig;
import de.erqf1.minementiers.TierDisplay;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.KitStat;
import de.erqf1.minementiers.data.PlayerStats;
import de.erqf1.minementiers.data.Section;
import de.erqf1.minementiers.test.mixin.EntityRendererInvoker;
import de.erqf1.minementiers.Diagnostics;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Starts the real client (in CI under a virtual display), joins a singleplayer world and checks that
 * the tab list and the name tag carry the tier in the right fonts, and that F4 switches the mode.
 */
public class MinemenTiersClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        ModConfig config = MinemenTiersClient.config();
        // Since 1.4 tiers show in every world by default, singleplayer included.
        require(!config.onlyOnMinemen, "onlyOnMinemen is off by default");
        require(TierDisplay.isActive(config), "active in singleplayer without touching the config");
        config.mode = "overall";

        // CI renders in software (llvmpipe); an uncapped loading screen can starve world generation.
        context.runOnClient(mc -> {
            mc.options.framerateLimit().set(20);
            mc.options.renderDistance().set(4);
            mc.options.simulationDistance().set(5);
        });

        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getClientWorld().waitForChunksRender();

            UUID self = context.computeOnClient(mc -> mc.player.getUUID());
            MinemenTiersClient.service().put(self, Section.MODERN, new PlayerStats(
                    new KitStat(GameMode.OVERALL_SLUG, "Overall", null, "HT3", 0xF2A65E, 2054),
                    List.of(new KitStat("sword", "Sword", "diamond_sword", "LT2", 0xC4D3E8, 1800))));

            Component tab = context.computeOnClient(mc -> tabName(mc, self));
            require(tab.getString().contains("HT3"), "tab list shows overall tier, got: " + tab.getString());
            requireFonts(tab, "HT3", GameMode.byId("overall"));

            Component tag = context.computeOnClient(MinemenTiersClientGameTest::nameTag);
            require(tag.getString().contains("HT3"), "name tag shows overall tier, got: " + tag.getString());
            requireFonts(tag, "HT3", GameMode.byId("overall"));

            // Singleplayer hides the tab list unless an objective is shown in it.
            singleplayer.getServer().runCommand("scoreboard objectives add mt dummy");
            singleplayer.getServer().runCommand("scoreboard objectives setdisplay list mt");
            context.waitTicks(5);
            context.getInput().holdKey(GLFW.GLFW_KEY_TAB);
            context.waitTicks(5);
            context.takeScreenshot("minemen-tiers-tablist");
            context.getInput().releaseKey(GLFW.GLFW_KEY_TAB);

            context.getInput().pressKey(GLFW.GLFW_KEY_F4);
            context.waitTicks(2);
            require("sword".equals(config.mode), "F4 switches to the next mode, now: " + config.mode);
            tab = context.computeOnClient(mc -> tabName(mc, self));
            require(tab.getString().contains("LT2") && !tab.getString().contains("HT3"),
                    "tab list follows the mode, got: " + tab.getString());
            requireFonts(tab, "LT2", GameMode.byId("sword"));
            context.takeScreenshot("minemen-tiers-actionbar");

            // "Best": highest kit tier (LT2 in Sword, overall is not a kit) with the Sword icon.
            config.mode = "best";
            tab = context.computeOnClient(mc -> tabName(mc, self));
            require(tab.getString().contains("LT2"), "best shows the best kit tier, got: " + tab.getString());
            requireFonts(tab, "LT2", GameMode.byId("sword"));
            context.takeScreenshot("minemen-tiers-best");

            // The status command runs and the diagnostics saw the shown badges.
            context.runOnClient(mc -> {
                try {
                    ClientCommandManager.getActiveDispatcher().execute("minemen-tiers",
                            (FabricClientCommandSource) mc.getConnection().getSuggestionsProvider());
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                    throw new AssertionError("/minemen-tiers failed", e);
                }
            });
            require(String.join(" ", Diagnostics.summary()).contains("shown"), "diagnostics count shown badges: " + Diagnostics.summary());

            // Minemen-style name tags: a text display and an armor stand carrying the name ride the player.
            String self_name = context.computeOnClient(mc -> mc.player.getGameProfile().name());
            singleplayer.getServer().runCommand("summon text_display ~ ~2 ~ {Tags:[\"mt\"],billboard:\"center\",text:\"" + self_name + "\"}");
            // "/ride ... mount <player>" refuses ("Players can't be ridden"); servers mount the tag in code, so do the same.
            singleplayer.getServer().runOnServer(server -> {
                net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                for (net.minecraft.world.entity.Entity e : ((net.minecraft.server.level.ServerLevel) player.level()).getAllEntities()) {
                    if (e instanceof net.minecraft.world.entity.Display.TextDisplay display) {
                        require(display.startRiding(player, true, true), "text display mounts the player");
                    }
                }
            });
            singleplayer.getServer().runCommand("summon armor_stand ~ ~ ~ {Tags:[\"mt2\"],Invisible:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"" + self_name + "\"}");
            singleplayer.getServer().runCommand("ride @e[type=armor_stand,tag=mt2,limit=1] mount @e[type=text_display,tag=mt,limit=1]");
            context.waitTicks(10);
            String displayText = context.computeOnClient(MinemenTiersClientGameTest::passengerDisplayText);
            require(displayText.contains(self_name) && displayText.contains("LT2"),
                    "text display on the player gets the tier next to the name, got: " + displayText);
            String standTag = context.computeOnClient(MinemenTiersClientGameTest::passengerStandTag);
            require(standTag.contains("LT2"), "armor stand name on the player gets the tier, got: " + standTag);
            context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(10);
            context.takeScreenshot("minemen-tiers-passenger-nametag");
            context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));

            config.mode = "crystal";
            tab = context.computeOnClient(mc -> tabName(mc, self));
            require(!tab.getString().contains("LT2") && !tab.getString().contains("HT3"),
                    "no badge without a tier, got: " + tab.getString());
        }
    }

    private static Component tabName(Minecraft mc, UUID id) {
        PlayerInfo info = mc.getConnection().getPlayerInfo(id);
        require(info != null, "own player info is in the tab list");
        return mc.gui.getTabList().getNameForDisplay(info);
    }

    private static Component nameTag(Minecraft mc) {
        var renderer = mc.getEntityRenderDispatcher().getRenderer(mc.player);
        Component tag = ((EntityRendererInvoker) renderer).minemenTiersTest$getNameTag(mc.player);
        return tag == null ? Component.empty() : tag;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String passengerDisplayText(Minecraft mc) {
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof net.minecraft.world.entity.Display.TextDisplay display && display.getRootVehicle() == mc.player) {
                net.minecraft.client.renderer.entity.EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(display);
                var state = (net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState) renderer.createRenderState();
                renderer.extractRenderState(display, state, 0f);
                StringBuilder sb = new StringBuilder();
                if (state.cachedInfo != null) {
                    for (var line : state.cachedInfo.lines()) {
                        line.contents().accept((index, style, codePoint) -> {
                            sb.appendCodePoint(codePoint);
                            return true;
                        });
                        sb.append(" | ");
                    }
                }
                return sb.toString();
            }
        }
        return "(no text display riding the player)";
    }

    private static String passengerStandTag(Minecraft mc) {
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof net.minecraft.world.entity.decoration.ArmorStand stand && stand.getRootVehicle() == mc.player) {
                var renderer = mc.getEntityRenderDispatcher().getRenderer(stand);
                Component tag = ((EntityRendererInvoker) renderer).minemenTiersTest$getNameTag(stand);
                return tag == null ? "" : tag.getString();
            }
        }
        return "(no armor stand riding the player)";
    }

    /** The glyph must use the icon font, the tier text and the name must not. */
    private static void requireFonts(Component component, String tier, GameMode mode) {
        String glyph = String.valueOf(mode.glyph());
        boolean[] seen = new boolean[2];
        component.visit((style, text) -> {
            boolean iconFont = TierDisplay.ICON_FONT.equals(style.getFont());
            if (text.contains(glyph)) {
                require(iconFont, "glyph uses the icon font");
                require(text.equals(glyph), "nothing else shares the glyph's segment: '" + text + "'");
                seen[0] = true;
            } else if (!text.isEmpty()) {
                require(!iconFont, "'" + text + "' must not use the icon font");
                if (text.contains(tier)) {
                    seen[1] = true;
                }
            }
            return Optional.empty();
        }, Style.EMPTY);
        require(seen[0] && seen[1], "icon and tier both present in " + component.getString());
    }

    private static void require(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
