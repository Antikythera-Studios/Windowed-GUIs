package me.guivnf.mods.windowedguis.compat.jei;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.gui.handlers.IScreenHandler;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

public final class DesktopScreenHandler implements IScreenHandler<DesktopScreen>
{

    @Override
    @Nullable
    public IGuiProperties apply(DesktopScreen screen)
    {
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        if (sw <= 0 || sh <= 0) return null;
        return new DesktopGuiProperties(DesktopScreen.class, sw, sh);
    }
}
