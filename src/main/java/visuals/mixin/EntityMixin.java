package visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visuals.FreeLook;
import visuals.Visuals;

@Mixin(net.minecraft.world.entity.Entity.class)
public class EntityMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void freeLook(double dx, double dy, CallbackInfo ci) {
        if (FreeLook.active && (Object) this == net.minecraft.client.Minecraft.getInstance().player) {
            FreeLook.turn(dx, dy);
            ci.cancel();
        }
    }
}
