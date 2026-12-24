package com.funkelnder.reflex.mixin;

import com.funkelnder.reflex.ReflexBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "io.tythee.vulkan.NvidiaReflexBackend", remap = false)
abstract class DriverSleepMixin {
    @Inject(method = "sleep(J)J", at = @At("RETURN"), require = 0, remap = false)
    private void countSleep(long frameId, CallbackInfoReturnable<Long> cir) {
        ReflexBridge.driverSleep(cir.getReturnValue());
    }
}
