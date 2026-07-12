package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin
{
    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void windowedguis$hideInWindow(CallbackInfoReturnable<Boolean> cir)
    {
        if (Minecraft.getInstance().screen instanceof DesktopScreen)
        {
            cir.setReturnValue(false);
        }
    }
}
