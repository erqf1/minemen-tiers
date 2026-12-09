package de.erqf1.minementiers.mixin;

import de.erqf1.minementiers.TierDisplay;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the tier to the name tag above a player's head. When the server hides that tag by putting a
 * named entity (for example an armor stand) on the player, the tier goes onto that entity's name.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
    private void minemenTiers$decorateNameTag(Entity entity, CallbackInfoReturnable<Component> cir) {
        Component name = cir.getReturnValue();
        Component decorated = name;
        if (entity instanceof Player player) {
            decorated = TierDisplay.decorate(name, player.getGameProfile(), true);
        } else if (entity.getRootVehicle() instanceof Player owner) {
            decorated = TierDisplay.decoratePassengerText(name, owner);
        }
        if (decorated != name) {
            cir.setReturnValue(decorated);
        }
    }
}
