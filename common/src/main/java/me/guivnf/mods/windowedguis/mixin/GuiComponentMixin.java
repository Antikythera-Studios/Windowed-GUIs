package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.minecraft.client.gui.GuiComponent;
import com.mojang.math.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiComponent.class)
public abstract class GuiComponentMixin
{
    @Inject(method = "fillGradient(Lcom/mojang/math/Matrix4f;Lcom/mojang/blaze3d/vertex/BufferBuilder;IIIIIII)V", at = @At("HEAD"), cancellable = true)
    private static void windowedguis$clearDesktop(Matrix4f pose, BufferBuilder buffer, int left, int top, int right, int bottom,
                                                  int depth, int from, int to, CallbackInfo ci)
    {
        if (DesktopScreen.skipsBackground()) ci.cancel();
    }
}
