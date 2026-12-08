package de.erqf1.minementiers.mixin;

import de.erqf1.minementiers.TierDisplay;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the tier to the player list (Tab). The column width is computed from this text, so it fits. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void minemenTiers$decorateTabName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        Component name = cir.getReturnValue();
        Component decorated = TierDisplay.decorate(name, info.getProfile(), false);
        if (decorated != name) {
            cir.setReturnValue(decorated);
        }
    }
}
