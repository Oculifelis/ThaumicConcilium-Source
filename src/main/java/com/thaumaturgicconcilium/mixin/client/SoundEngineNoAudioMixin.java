package com.thaumaturgicconcilium.mixin.client;

import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dev and test clients only (-Dthaumaturgicconcilium.noaudio or -Dthaumaturgicconcilium.autotest, set by the Gradle client
 * run): the sound engine never opens an audio device, so every play call is a no-op. Normal play is untouched.
 */
@Mixin(SoundEngine.class)
public class SoundEngineNoAudioMixin {
    private static boolean thaumaturgicconcilium$silent() {
        return System.getProperty("thaumaturgicconcilium.noaudio") != null
                || System.getProperty("thaumaturgicconcilium.autotest") != null;
    }

    @Inject(method = "loadLibrary", at = @At("HEAD"), cancellable = true)
    private void thaumaturgicconcilium$noAudio(CallbackInfo ci) {
        if (thaumaturgicconcilium$silent()) ci.cancel();
    }

    @Inject(method = "shouldChangeDevice", at = @At("HEAD"), cancellable = true)
    private void thaumaturgicconcilium$noDeviceChange(CallbackInfoReturnable<Boolean> cir) {
        if (thaumaturgicconcilium$silent()) cir.setReturnValue(false);
    }
}
