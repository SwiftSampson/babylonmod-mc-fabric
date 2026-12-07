package com.palana.babylonmod.mixin.client;

import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.resource.SplashTextResourceSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces the yellow splash line on the title screen with the mod's name. */
@Mixin(SplashTextResourceSupplier.class)
public class SplashTextMixin {

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void babylonmod$splash(CallbackInfoReturnable<SplashTextRenderer> cir) {
        cir.setReturnValue(new SplashTextRenderer("Babyloncraft"));
    }
}
