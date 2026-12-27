package visuals.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visuals.Visuals;

@Mixin(net.minecraft.client.gui.screens.Screen.class)
public class ScreenMixin {
    private long swinoOpened;

    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void slide(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
        g.pose().pushPose();
        Object self = this;
        if (swinoOpened == 0) swinoOpened = System.currentTimeMillis();
        if (!Visuals.on("SmoothScreens") || !(self instanceof ChatScreen || self instanceof AbstractContainerScreen<?>)) return;
        float t = Math.min(1, (System.currentTimeMillis() - swinoOpened) / (Visuals.setting("SmoothScreens", 0) * 1000));
        float left = (1 - t) * (1 - t) * (1 - t);
        g.pose().translate(0, left * (self instanceof ChatScreen ? 24 : 60), 0);
    }

    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void restore(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
        g.pose().popPose();
    }
}
