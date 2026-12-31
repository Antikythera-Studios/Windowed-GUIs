package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.shedaniel.math.Rectangle;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.shedaniel.rei.impl.client.gui.ScreenOverlayImpl", remap = false)
public abstract class ReiSearchFieldMixin
{
    @Inject(method = "getSearchFieldArea", at = @At("RETURN"), require = 0, remap = false)
    private void windowedguis$stayOffTaskbar(CallbackInfoReturnable<Rectangle> cir)
    {
        if (!(Minecraft.getInstance().screen instanceof DesktopScreen desktop)) return;
        cir.getReturnValue().y -= Minecraft.getInstance().getWindow().getGuiScaledHeight() - desktop.height;
    }
}
