package de.erqf1.minementiers;

import com.mojang.authlib.GameProfile;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.KitStat;
import de.erqf1.minementiers.data.PlayerStats;
import de.erqf1.minementiers.data.Section;
import de.erqf1.minementiers.data.TierService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.Locale;
import java.util.UUID;

/** Builds the "[icon] HT3" text that goes next to a player name. */
public final class TierDisplay {

    public static final FontDescription ICON_FONT =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath(MinemenTiersClient.MOD_ID, "icons"));

    private static final Style PLAIN = Style.EMPTY.withBold(false).withItalic(false).withUnderlined(false)
            .withStrikethrough(false).withObfuscated(false);

    private TierDisplay() {
    }

    /** Whether lookups are allowed on the current connection. */
    public static boolean isActive(ModConfig config) {
        if (!config.enabled) {
            return false;
        }
        if (!config.onlyOnMinemen) {
            return true;
        }
        ServerData server = Minecraft.getInstance().getCurrentServer();
        return server != null && server.ip != null && server.ip.toLowerCase(Locale.ROOT).contains("minemen");
    }

    /**
     * Returns {@code name} with the tier of the selected mode added, or {@code name} unchanged when
     * the mod is off, nothing is cached yet or the player has no tier in that mode.
     */
    public static Component decorate(Component name, GameProfile profile, boolean nametag) {
        ModConfig config = MinemenTiersClient.config();
        TierService service = MinemenTiersClient.service();
        if (name == null || profile == null || config == null || service == null) {
            return name;
        }
        Diagnostics.Place place = nametag ? Diagnostics.Place.NAMETAG : Diagnostics.Place.TAB;
        GameMode mode = config.currentMode();
        if ((nametag ? !config.showInNametag : !config.showInTabList) || mode == null) {
            Diagnostics.count(place, Diagnostics.Outcome.OFF);
            return name;
        }
        if (!isActive(config)) {
            Diagnostics.count(place, Diagnostics.Outcome.WRONG_SERVER);
            return name;
        }
        Diagnostics.Outcome[] outcome = {Diagnostics.Outcome.SHOWN};
        Component badge = badge(service, profile.id(), profile.name(), mode, outcome);
        Diagnostics.count(place, outcome[0]);
        if (badge == null) {
            return name;
        }
        MutableComponent out = Component.empty();
        if (config.prefix) {
            out.append(badge).append(Component.literal(" ").withStyle(PLAIN)).append(name);
        } else {
            out.append(name).append(Component.literal(" ").withStyle(PLAIN)).append(badge);
        }
        return out;
    }

    static Component badge(TierService service, UUID uuid, String name, GameMode mode, Diagnostics.Outcome[] outcome) {
        if (uuid == null || name == null || !TierService.isValidName(name)) {
            outcome[0] = Diagnostics.Outcome.BAD_NAME;
            return null;
        }
        // Only online-mode (version 4) UUIDs are real accounts; NPCs and offline players are never looked up,
        // but a cached entry (for example from a test) is still shown.
        PlayerStats stats;
        if (uuid.version() == 4) {
            stats = service.get(uuid, name, mode.section());
        } else {
            stats = cachedStats(service, uuid, mode.section());
            if (stats == null) {
                Diagnostics.skipped(name, uuid);
                outcome[0] = Diagnostics.Outcome.NOT_REAL_PLAYER;
                return null;
            }
        }
        if (stats == null) {
            TierService.Entry entry = service.entry(uuid, mode.section());
            outcome[0] = entry == null || entry.state() == TierService.State.LOADING
                    ? Diagnostics.Outcome.WAITING : Diagnostics.Outcome.NO_PAGE;
            return null;
        }
        KitStat kit = stats.find(mode);
        if (kit == null || !kit.hasTier()) {
            outcome[0] = stats.isEmpty() ? Diagnostics.Outcome.NO_PAGE : Diagnostics.Outcome.NO_TIER;
            return null;
        }
        // In "Best" the icon tells which kit the tier comes from.
        GameMode iconMode = mode;
        if (mode.isBest()) {
            GameMode kitMode = GameMode.forKit(stats, kit);
            if (kitMode != null) {
                iconMode = kitMode;
            }
        }
        return tierText(iconMode, kit);
    }

    /** "[icon] HT3" in the site's colour for that tier. */
    public static MutableComponent tierText(GameMode iconMode, KitStat kit) {
        int color = kit.tierColor() >= 0 ? kit.tierColor() : defaultTierColor(kit.tier());
        return withIcon(iconMode, Component.literal(" " + kit.tier()).withStyle(PLAIN.withColor(color)));
    }

    /**
     * Icon followed by {@code text}. Both are siblings under an empty parent: appending the text to the
     * icon itself would make it inherit the icon font and render as boxes.
     */
    public static MutableComponent withIcon(GameMode mode, Component text) {
        return Component.empty().append(icon(mode)).append(text);
    }

    private static PlayerStats cachedStats(TierService service, UUID uuid, Section section) {
        TierService.Entry entry = service.entry(uuid, section);
        return entry == null ? null : entry.stats();
    }

    /** The mode icon as one glyph of the bundled bitmap font. White keeps the texture untinted. */
    public static MutableComponent icon(GameMode mode) {
        return Component.literal(String.valueOf(mode.glyph())).withStyle(PLAIN.withColor(0xFFFFFF).withFont(ICON_FONT));
    }

    /** Fallback colours when the site sends none, like the site: 1 gold, 2 silver, 3 bronze, 4 blue, 5 grey. */
    static int defaultTierColor(String tier) {
        if (tier == null || tier.length() < 3) {
            return 0xFFFFFF;
        }
        return switch (tier.charAt(2)) {
            case '1' -> 0xFFCF4A;
            case '2' -> 0xC4D3E8;
            case '3' -> 0xF2A65E;
            case '4' -> 0x6898EC;
            default -> 0x8F9AA8;
        };
    }
}
