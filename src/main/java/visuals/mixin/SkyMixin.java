package visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visuals.FreeLook;
import visuals.Visuals;

@Mixin(net.minecraft.client.multiplayer.ClientLevel.class)
public class SkyMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void sky(net.minecraft.world.phys.Vec3 pos, float delta, CallbackInfoReturnable<net.minecraft.world.phys.Vec3> cir) {
        if (!Visuals.on("WorldCustomizer") || Visuals.option("WorldCustomizer", 1).equals("Vanilla")) return;
        int c = Visuals.palette(Visuals.option("WorldCustomizer", 1));
        cir.setReturnValue(net.minecraft.world.phys.Vec3.fromRGB24(c));
    }
}
