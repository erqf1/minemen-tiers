package de.erqf1.minementiers.mixin;

import de.erqf1.minementiers.TextDisplayTierState;
import de.erqf1.minementiers.TierDisplay;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Servers draw custom name tags with a text display riding the player. When its text contains the
 * player's name, the tier is appended to it, right next to the name.
 */
@Mixin(DisplayRenderer.TextDisplayRenderer.class)
public abstract class TextDisplayRendererMixin {

    /** Render thread only: the text to swap while this display's lines are laid out. */
    @Unique
    private static Component minemenTiers$original;
    @Unique
    private static Component minemenTiers$decorated;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display$TextDisplay;Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;F)V",
            at = @At("HEAD"))
    private void minemenTiers$prepare(Display.TextDisplay display, TextDisplayEntityRenderState state, float partialTick, CallbackInfo ci) {
        minemenTiers$original = null;
        minemenTiers$decorated = null;
        if (!(display.getRootVehicle() instanceof Player owner)) {
            return;
        }
        Display.TextDisplay.TextRenderState textState = display.textRenderState();
        if (textState == null) {
            return;
        }
        Component text = textState.text();
        Component decorated = TierDisplay.decoratePassengerText(text, owner);
        ((TextDisplayTierState) display).minemenTiers$updateBadgeKey(decorated == text ? "" : decorated.getString());
        if (decorated != text) {
            minemenTiers$original = text;
            minemenTiers$decorated = decorated;
        }
    }

    @ModifyVariable(method = "splitLines", at = @At("HEAD"), argsOnly = true)
    private Component minemenTiers$swapText(Component text) {
        return text != null && text == minemenTiers$original ? minemenTiers$decorated : text;
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display$TextDisplay;Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;F)V",
            at = @At("RETURN"))
    private void minemenTiers$reset(Display.TextDisplay display, TextDisplayEntityRenderState state, float partialTick, CallbackInfo ci) {
        minemenTiers$original = null;
        minemenTiers$decorated = null;
    }
}
