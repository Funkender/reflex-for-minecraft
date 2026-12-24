package com.funkelnder.reflex.mixin;

import com.funkelnder.reflex.ReflexBridge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(targets = "net.minecraft.client.gui.components.DebugScreenOverlay")
abstract class DebugOverlayMixin {
    @Inject(method = "extractLines", at = @At("HEAD"), require = 0)
    private void reflexCheck(GuiGraphicsExtractor graphics, List<String> lines, boolean isLeft, int lineLimit, CallbackInfo ci) {
        if (isLeft) lines.add(ReflexBridge.status());
    }
}
