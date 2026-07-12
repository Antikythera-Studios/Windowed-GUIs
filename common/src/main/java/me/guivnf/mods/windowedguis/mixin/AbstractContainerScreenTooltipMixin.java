package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenTooltipMixin
{
    @Inject(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;II)V",
            at = @At("HEAD"), cancellable = true)
    private void windowedguis$deferTooltip(PoseStack ps, int mx, int my, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow() && !WindowManager.isFinalTooltipPass())
        {
            ci.cancel();
        }
    }
}
