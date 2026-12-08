package de.erqf1.minementiers.test;

import de.erqf1.minementiers.MinemenTiersClient;
import de.erqf1.minementiers.ModConfig;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.KitStat;
import de.erqf1.minementiers.data.PlayerStats;
import de.erqf1.minementiers.data.Section;
import de.erqf1.minementiers.test.mixin.EntityRendererInvoker;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.UUID;

/**
 * Starts the real client (in CI under a virtual display), joins a singleplayer world and checks that
 * the tab list and the name tag carry the tier, and that F4 switches the mode.
 */
public class MinemenTiersClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        ModConfig config = MinemenTiersClient.config();
        config.onlyOnMinemen = false; // singleplayer is not Minemen Club
        config.includeClassic = true;
        config.mode = "overall";

        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getClientWorld().waitForChunksRender();

            UUID self = context.computeOnClient(mc -> mc.player.getUUID());
            MinemenTiersClient.service().put(self, Section.MODERN, new PlayerStats(
                    new KitStat(GameMode.OVERALL_SLUG, "Overall", null, "HT3", 0xF2A65E, 2054),
                    List.of(new KitStat("sword", "Sword", "diamond_sword", "LT2", 0xC4D3E8, 1800))));

            String tab = context.computeOnClient(mc -> tabName(mc, self));
            require(tab.contains("HT3"), "tab list shows overall tier, got: " + tab);
            require(tab.indexOf(GameMode.byId("overall").glyph()) >= 0, "tab list shows the mode icon");

            String tag = context.computeOnClient(mc -> nameTag(mc));
            require(tag.contains("HT3"), "name tag shows overall tier, got: " + tag);

            context.getInput().pressKey(GLFW.GLFW_KEY_F4);
            context.waitTicks(2);
            require("sword".equals(config.mode), "F4 switches to the next mode, now: " + config.mode);
            tab = context.computeOnClient(mc -> tabName(mc, self));
            require(tab.contains("LT2") && !tab.contains("HT3"), "tab list follows the mode, got: " + tab);

            // Show the tab list and keep a screenshot as a CI artifact.
            context.getInput().holdKey(GLFW.GLFW_KEY_TAB);
            context.waitTicks(5);
            context.takeScreenshot("minemen-tiers-tablist");
            context.getInput().releaseKey(GLFW.GLFW_KEY_TAB);

            config.mode = "crystal";
            tab = context.computeOnClient(mc -> tabName(mc, self));
            require(!tab.contains("LT2") && !tab.contains("HT3"), "no badge without a tier, got: " + tab);
        }
    }

    private static String tabName(Minecraft mc, UUID id) {
        PlayerInfo info = mc.getConnection().getPlayerInfo(id);
        require(info != null, "own player info is in the tab list");
        return mc.gui.getTabList().getNameForDisplay(info).getString();
    }

    @SuppressWarnings("unchecked")
    private static String nameTag(Minecraft mc) {
        var renderer = mc.getEntityRenderDispatcher().getRenderer(mc.player);
        Component tag = ((EntityRendererInvoker) renderer).minemenTiersTest$getNameTag(mc.player);
        return tag == null ? "" : tag.getString();
    }

    private static void require(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
