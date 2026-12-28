package com.palana.babylonmod.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.palana.babylonmod.client.FoliageBrushScreen;
import com.palana.babylonmod.client.HouseSettingsScreen;
import com.palana.babylonmod.client.TerrainBrushScreen;

import net.minecraft.client.Mouse;

/**
 * Lets the terrain brush take the mouse wheel while left Ctrl is held, and any of the brushes
 * while the ` key is held, which changes the size of the brush, instead of the hotbar.
 */
@Mixin(Mouse.class)
public class MouseScrollMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void babylonmod$brushScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (vertical != 0 && (TerrainBrushScreen.scroll(vertical) || FoliageBrushScreen.scrollSize(vertical)
                || HouseSettingsScreen.scrollSize(vertical))) {
            ci.cancel();
        }
    }
}
