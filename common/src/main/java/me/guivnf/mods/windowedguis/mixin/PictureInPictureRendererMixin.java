package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.draw.Fade;
import me.guivnf.mods.windowedguis.client.draw.Frame;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.OversizedItemRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PictureInPictureRenderer.class)
public abstract class PictureInPictureRendererMixin
{
    @Unique private Object windowedguis$source;

    @Inject(method = "blitTexture", at = @At("HEAD"))
    private void windowedguis$startPicture(PictureInPictureRenderState picture, GuiRenderState state, CallbackInfo ci)
    {
        windowedguis$source = picture instanceof OversizedItemRenderState oversized ? oversized.guiItemRenderState() : picture;
    }

    @ModifyArg(method = "blitTexture", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addBlitToCurrentLayer(Lnet/minecraft/client/renderer/state/gui/BlitRenderState;)V"))
    private BlitRenderState windowedguis$placePicture(BlitRenderState blit)
    {
        return Fade.apply(Frame.place(blit, windowedguis$source), windowedguis$source);
    }
}
