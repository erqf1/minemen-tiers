package de.erqf1.minementiers.mixin;

import de.erqf1.minementiers.TextDisplayTierState;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Lets the renderer rebuild a text display's cached lines when the tier next to the name changes. */
@Mixin(Display.TextDisplay.class)
public abstract class TextDisplayMixin implements TextDisplayTierState {

    @Shadow
    private Display.TextDisplay.CachedInfo clientDisplayCache;

    @Unique
    private String minemenTiers$badgeKey = "";

    @Override
    public String minemenTiers$badgeKey() {
        return minemenTiers$badgeKey;
    }

    @Override
    public void minemenTiers$updateBadgeKey(String key) {
        if (!key.equals(minemenTiers$badgeKey)) {
            minemenTiers$badgeKey = key;
            clientDisplayCache = null;
        }
    }
}
