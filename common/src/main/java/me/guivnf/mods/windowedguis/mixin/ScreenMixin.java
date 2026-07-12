package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin
{
    @Inject(method = "renderBackground(Lcom/mojang/blaze3d/vertex/PoseStack;I)V",
            at = @At("HEAD"), cancellable = true)
    private void windowedguis$skipBackground(PoseStack ps, int vOffset, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow())
        {
            ci.cancel();
        }
    }
}
