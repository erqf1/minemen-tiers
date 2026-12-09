package de.erqf1.minementiers.mixin;

import de.erqf1.minementiers.TierDisplay;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fallback: when the vanilla name tag is hidden and no server name tag could take the tier,
 * draw the tier as its own small line above the player's head.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("RETURN"))
    private void minemenTiers$tierAboveHead(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (state.nameTag != null || !(avatar instanceof AbstractClientPlayer player)) {
            return;
        }
        Component badge = TierDisplay.badgeAboveHead(player, state.distanceToCameraSq);
        if (badge == null) {
            return;
        }
        Vec3 attachment = player.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, player.getYRot(partialTick));
        if (attachment == null) {
            return;
        }
        state.nameTag = badge;
        state.nameTagAttachment = attachment.add(0, TierDisplay.ABOVE_HEAD_OFFSET, 0);
        state.scoreText = null;
    }
}
