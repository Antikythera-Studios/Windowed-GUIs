package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsScissorMixin
{
    @ModifyVariable(method = "applyScissor", at = @At("HEAD"), argsOnly = true)
    private ScreenRectangle windowedguis$mapScissorToWindow(ScreenRectangle rect)
    {
        return WindowManager.mapScissorToScreen(rect);
    }
}
