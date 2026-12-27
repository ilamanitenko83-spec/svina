package visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visuals.FreeLook;
import visuals.Visuals;

@Mixin(net.minecraft.client.gui.Gui.class)
public class GuiMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void hideCrosshair(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        if (Visuals.on("Crosshair")) ci.cancel();
    }
}
