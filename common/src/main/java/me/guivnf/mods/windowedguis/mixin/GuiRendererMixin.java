package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.draw.Fade;
import me.guivnf.mods.windowedguis.client.draw.Frame;
import me.guivnf.mods.windowedguis.client.draw.Offscreen;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;

import com.mojang.blaze3d.buffers.GpuBufferSlice;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin
{
    @Unique private GuiItemRenderState windowedguis$item;

    @Inject(method = "submitBlitFromItemAtlas", at = @At("HEAD"))
    private void windowedguis$startItem(GuiItemRenderState item, GuiItemAtlas.SlotView view, CallbackInfo ci)
    {
        windowedguis$item = item;
    }

    @ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addBlitToCurrentLayer(Lnet/minecraft/client/renderer/state/gui/BlitRenderState;)V"))
    private BlitRenderState windowedguis$fadeItem(BlitRenderState blit)
    {
        return Fade.apply(blit, windowedguis$item);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void windowedguis$finish(GpuBufferSlice fog, CallbackInfo ci)
    {
        if (Offscreen.target() != null) return;
        Fade.forgetAll();
        Frame.forgetAll();
    }
}
