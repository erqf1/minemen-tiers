package de.erqf1.minementiers;

import com.mojang.blaze3d.platform.InputConstants;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.TierService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MinemenTiersClient implements ClientModInitializer {

    public static final String MOD_ID = "minemen-tiers";
    public static final Logger LOG = LoggerFactory.getLogger("MinemenTiers");

    private static ModConfig config;
    private static TierService service;
    private static KeyMapping nextModeKey;
    private static KeyMapping previousModeKey;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        config = ModConfig.load();
        service = TierService.createDefault();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        nextModeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.minemen-tiers.next_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F4, category));
        previousModeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.minemen-tiers.previous_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> TiersCommand.register(dispatcher));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            TiersCommand.tick(client);
            if (++ticks % 1200 == 0 && TierDisplay.isActive(config) && Diagnostics.anyActivity()) {
                // Once a minute while on Minemen: enough in latest.log to see why nothing shows.
                LOG.info("Status: mode {}; lookups {}; {}", config.mode, service.stats(), String.join("; ", Diagnostics.summary()));
            }
            while (nextModeKey.consumeClick()) {
                switchMode(client, 1);
            }
            while (previousModeKey.consumeClick()) {
                switchMode(client, -1);
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> service.stop());
        LOG.info("Minemen Tiers loaded, mode {}", config.mode);
    }

    public static void switchMode(Minecraft client, int step) {
        GameMode mode = config.step(step);
        if (client.gui == null) {
            return;
        }
        MutableComponent message = Component.translatable("minemen-tiers.mode",
                TierDisplay.withIcon(mode, Component.literal(" " + mode.label())));
        if (!TierDisplay.isActive(config)) {
            message.append(Component.translatable("minemen-tiers.inactive").withStyle(ChatFormatting.GRAY));
        }
        client.gui.setOverlayMessage(message, false);
    }

    public static ModConfig config() {
        return config;
    }

    public static TierService service() {
        return service;
    }

    public static KeyMapping nextModeKey() {
        return nextModeKey;
    }
}
