package visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public class PostMixin {
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void post(net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        visuals.Post.afterWorld();
    }
}
