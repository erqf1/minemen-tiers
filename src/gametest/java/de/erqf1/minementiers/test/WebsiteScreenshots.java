package de.erqf1.minementiers.test;

import com.mojang.authlib.GameProfile;
import de.erqf1.minementiers.MinemenTiersClient;
import de.erqf1.minementiers.ModConfig;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.KitStat;
import de.erqf1.minementiers.data.PlayerStats;
import de.erqf1.minementiers.data.Section;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Screenshots for the project website: a few client-side players with test tiers on a platform,
 * the tab list, the F4 action bar and the chat output of /minemen-tiers. Test data, real rendering.
 */
public class WebsiteScreenshots implements FabricClientGameTest {

    private record Fake(String name, KitStat overall, KitStat kit) {
    }

    private static KitStat kit(String slug, String name, String tier) {
        String icon = switch (slug) {
            case "crystal_netherrite" -> "end_crystal";
            case "sword" -> "diamond_sword";
            case "macefight" -> "mace";
            case "uhc" -> "golden_apple";
            case "potion_netherite" -> "netherite_sword";
            case "axe" -> "diamond_axe";
            case "smp" -> "shield";
            case "xbowcart" -> "tnt_minecart";
            case "diamond_smp" -> "chorus_fruit";
            case "spear" -> "netherite_spear";
            default -> "paper";
        };
        return new KitStat(slug, name, icon, tier, -1, 1500);
    }

    private static KitStat overall(String tier) {
        return new KitStat(GameMode.OVERALL_SLUG, "Overall", null, tier, -1, 1600);
    }

    // Mojang's default skin names; the first five stand in front of the camera.
    private static final List<Fake> FAKES = List.of(
            new Fake("Alex", overall("HT3"), kit("crystal_netherrite", "Crystal", "LT1")),
            new Fake("Kai", overall("MT2"), kit("sword", "Sword", "HT2")),
            new Fake("Steve", overall("LT3"), kit("macefight", "Mace", "HT3")),
            new Fake("Noor", overall("HT4"), kit("uhc", "UHC", "MT3")),
            new Fake("Zuri", overall("LT2"), kit("potion_netherite", "Netherite Potion", "HT1")),
            new Fake("Efe", overall("MT4"), kit("axe", "Axe", "LT3")),
            new Fake("Sunny", overall("LT5"), kit("smp", "SMP", "LT4")),
            new Fake("Makena", overall("HT5"), kit("xbowcart", "Cart", "MT5")),
            new Fake("Ari", overall("LT4"), kit("diamond_smp", "Diamond SMP", "HT4")));

    @Override
    public void runTest(ClientGameTestContext context) {
        ModConfig config = MinemenTiersClient.config();
        config.onlyOnMinemen = false; // singleplayer is not Minemen Club
        config.mode = "best";

        context.runOnClient(mc -> {
            mc.options.framerateLimit().set(20);
            mc.options.renderDistance().set(4);
            mc.options.simulationDistance().set(5);
        });

        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.getInput().resizeWindow(1920, 1080);

            String self = context.computeOnClient(mc -> mc.player.getGameProfile().name());
            UUID selfId = context.computeOnClient(mc -> mc.player.getUUID());
            MinemenTiersClient.service().put(selfId, Section.MODERN,
                    new PlayerStats(overall("MT3"), List.of(kit("spear", "Spear Mace", "HT2"))));

            sp.getServer().runCommand("gamemode creative " + self);
            context.runOnClient(mc -> {
                mc.player.getAbilities().flying = true;
                mc.player.onUpdateAbilities();
            });
            sp.getServer().runCommand("tp " + self + " 0.5 101 0.5 0 8");
            context.waitTicks(40);
            sp.getServer().runCommand("fill -9 100 -4 9 100 14 minecraft:smooth_stone");
            sp.getServer().runCommand("fill -9 100 14 9 103 14 minecraft:stone_bricks");
            sp.getServer().runCommand("tp " + self + " 0.5 101 0.5 0 6");
            sp.getServer().runCommand("time set 6000");
            sp.getServer().runCommand("weather clear");
            context.waitTicks(20);
            sp.getClientWorld().waitForChunksRender();

            context.runOnClient(mc -> {
                @SuppressWarnings("unchecked")
                Collection<PlayerInfo> listed = (Collection<PlayerInfo>) mc.getConnection().getListedOnlinePlayers();
                for (int i = 0; i < FAKES.size(); i++) {
                    Fake f = FAKES.get(i);
                    UUID id = UUID.nameUUIDFromBytes(("website:" + f.name()).getBytes(StandardCharsets.UTF_8));
                    GameProfile profile = new GameProfile(id, f.name());
                    MinemenTiersClient.service().put(id, Section.MODERN, new PlayerStats(f.overall(), List.of(f.kit())));
                    listed.add(new PlayerInfo(profile, false));
                    if (i < 5) {
                        RemotePlayer p = new RemotePlayer(mc.level, profile);
                        double x = 4.7 - i * 2.1;
                        double z = 6.0;
                        p.snapTo(x, 101, z, 180f, 0f);
                        p.setYHeadRot(180f);
                        p.yHeadRotO = 180f;
                        p.setYBodyRot(180f);
                        p.yBodyRotO = 180f;
                        mc.level.addEntity(p);
                    }
                }
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                mc.gui.getChat().clearMessages(false);
                mc.gameRenderer.setRenderHand(false);
            });
            context.waitTicks(2);
            context.takeScreenshot("site-nametags");

            context.getInput().holdKey(GLFW.GLFW_KEY_TAB);
            context.waitTicks(5);
            context.takeScreenshot("site-tablist");
            context.getInput().releaseKey(GLFW.GLFW_KEY_TAB);
            context.waitTicks(5);

            context.getInput().pressKey(GLFW.GLFW_KEY_F4); // best -> overall
            context.waitTicks(3);
            context.takeScreenshot("site-f4-overall");
            context.getInput().pressKey(GLFW.GLFW_KEY_F4); // overall -> sword
            context.waitTicks(3);
            context.takeScreenshot("site-f4-sword");

            context.waitTicks(80); // let the action bar fade
            config.mode = "best";
            String lookup = "Kai";
            UUID key = UUID.nameUUIDFromBytes(("minemen-tiers:" + lookup.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
            MinemenTiersClient.service().put(key, Section.MODERN, new PlayerStats(overall("MT2"), List.of(
                    kit("sword", "Sword", "HT2"), kit("macefight", "Mace", "LT3"), kit("uhc", "UHC", "MT4"), kit("axe", "Axe", "LT5"))));
            context.runOnClient(mc -> mc.gui.getChat().clearMessages(false));
            context.runOnClient(mc -> {
                try {
                    ClientCommandManager.getActiveDispatcher().execute("minemen-tiers " + lookup,
                            (FabricClientCommandSource) mc.getConnection().getSuggestionsProvider());
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                    throw new AssertionError("/minemen-tiers failed", e);
                }
            });
            context.waitTicks(10);
            context.takeScreenshot("site-command");
        }
    }
}
