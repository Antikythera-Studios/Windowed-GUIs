package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.draw.Fade;
import me.guivnf.mods.windowedguis.client.draw.Frame;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateMixin
{
    @ModifyVariable(method = "addGuiElement", at = @At("HEAD"), argsOnly = true)
    private GuiElementRenderState windowedguis$fadeElement(GuiElementRenderState element)
    {
        return Fade.apply(element);
    }

    @ModifyVariable(method = "addText", at = @At("HEAD"), argsOnly = true)
    private GuiTextRenderState windowedguis$fadeText(GuiTextRenderState text)
    {
        return Fade.apply(text);
    }

    @Inject(method = "addItem", at = @At("HEAD"))
    private void windowedguis$fadeItem(GuiItemRenderState item, CallbackInfo ci)
    {
        Fade.remember(item);
    }

    @ModifyVariable(method = "addPicturesInPictureState", at = @At("HEAD"), argsOnly = true)
    private PictureInPictureRenderState windowedguis$placePicture(PictureInPictureRenderState picture)
    {
        PictureInPictureRenderState placed = Frame.place(picture);
        Fade.remember(placed);
        return placed;
    }
}
