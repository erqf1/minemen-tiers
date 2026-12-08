package de.erqf1.minementiers;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.KitStat;
import de.erqf1.minementiers.data.PlayerStats;
import de.erqf1.minementiers.data.Section;
import de.erqf1.minementiers.data.TierService;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * {@code /minemen-tiers}: status and diagnostics.
 * {@code /minemen-tiers <name>}: all tiers of one player in chat.
 */
public final class TiersCommand {

    private record Pending(UUID key, String name, long deadline) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    private TiersCommand() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("minemen-tiers")
                .executes(ctx -> {
                    status(ctx.getSource());
                    return 1;
                })
                .then(ClientCommandManager.argument("player", StringArgumentType.word())
                        .executes(ctx -> {
                            lookup(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                            return 1;
                        })));
    }

    private static void status(FabricClientCommandSource source) {
        ModConfig config = MinemenTiersClient.config();
        TierService service = MinemenTiersClient.service();
        String version = FabricLoader.getInstance().getModContainer(MinemenTiersClient.MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        ServerData server = Minecraft.getInstance().getCurrentServer();
        GameMode mode = config.currentMode();

        source.sendFeedback(Component.literal("Minemen Tiers " + version).withStyle(ChatFormatting.GOLD));
        source.sendFeedback(line("Server", server == null ? "none (singleplayer/menu)" : server.ip));
        source.sendFeedback(line("Active here", TierDisplay.isActive(config) ? "yes"
                : (config.enabled ? "no, only on servers whose address contains \"minemen\"" : "no, disabled in config")));
        source.sendFeedback(Component.literal("Mode: ").withStyle(ChatFormatting.GRAY)
                .append(mode == null ? Component.literal("?") : TierDisplay.withIcon(mode, Component.literal(" " + mode.label()))));
        source.sendFeedback(line("Lookups", service.stats()));
        for (String s : Diagnostics.summary()) {
            source.sendFeedback(Component.literal(s).withStyle(ChatFormatting.GRAY));
        }
        List<String> skipped = Diagnostics.skippedNames();
        if (!skipped.isEmpty()) {
            source.sendFeedback(line("Skipped (not real players)", String.join(", ", skipped)));
        }
    }

    private static MutableComponent line(String key, String value) {
        return Component.literal(key + ": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(value).withStyle(ChatFormatting.WHITE));
    }

    private static void lookup(FabricClientCommandSource source, String name) {
        if (!TierService.isValidName(name)) {
            source.sendError(Component.literal("\"" + name + "\" is not a Minecraft name."));
            return;
        }
        // Command lookups get their own cache key so they never mix with entity UUIDs.
        UUID key = UUID.nameUUIDFromBytes(("minemen-tiers:" + name.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
        MinemenTiersClient.service().get(key, name, Section.MODERN);
        synchronized (PENDING) {
            PENDING.add(new Pending(key, name, System.currentTimeMillis() + 20_000));
        }
        source.sendFeedback(Component.literal("Looking up " + name + " on minemen.club ...").withStyle(ChatFormatting.GRAY));
    }

    /** Called every client tick: prints finished command lookups. */
    public static void tick(Minecraft client) {
        if (client.player == null) {
            return;
        }
        List<Pending> done = new ArrayList<>();
        synchronized (PENDING) {
            Iterator<Pending> it = PENDING.iterator();
            while (it.hasNext()) {
                Pending p = it.next();
                TierService.Entry e = MinemenTiersClient.service().entry(p.key(), Section.MODERN);
                if ((e != null && e.state() != TierService.State.LOADING) || System.currentTimeMillis() > p.deadline()) {
                    done.add(p);
                    it.remove();
                }
            }
        }
        for (Pending p : done) {
            client.player.displayClientMessage(result(p), false);
        }
    }

    private static Component result(Pending p) {
        TierService.Entry e = MinemenTiersClient.service().entry(p.key(), Section.MODERN);
        MutableComponent out = Component.literal(p.name() + ": ").withStyle(ChatFormatting.GOLD);
        if (e == null || e.state() == TierService.State.LOADING) {
            return out.append(Component.literal("no answer yet, try again in a moment").withStyle(ChatFormatting.GRAY));
        }
        if (e.state() == TierService.State.NOT_FOUND) {
            return out.append(Component.literal("not found on minemen.club").withStyle(ChatFormatting.GRAY));
        }
        if (e.state() == TierService.State.ERROR && e.stats() == null) {
            return out.append(Component.literal("lookup failed: " + MinemenTiersClient.service().stats()).withStyle(ChatFormatting.RED));
        }
        PlayerStats stats = e.stats();
        boolean any = false;
        for (GameMode mode : GameMode.ALL) {
            if (mode.isBest()) {
                continue;
            }
            KitStat kit = stats.find(mode);
            if (kit != null && kit.hasTier()) {
                out.append(Component.literal(any ? "  " : ""));
                out.append(TierDisplay.tierText(mode, kit));
                any = true;
            }
        }
        if (!any) {
            out.append(Component.literal("no ranked tier in any modern mode").withStyle(ChatFormatting.GRAY));
        }
        return out;
    }
}
