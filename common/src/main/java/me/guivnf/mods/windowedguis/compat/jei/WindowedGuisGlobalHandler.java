package me.guivnf.mods.windowedguis.compat.jei;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;

import java.util.Collection;
import java.util.List;

public final class WindowedGuisGlobalHandler implements IGlobalGuiHandler
{
    private static final List<Rect2i> EVERYWHERE = List.of(new Rect2i(0, 0, Short.MAX_VALUE, Short.MAX_VALUE));

    @Override
    public Collection<Rect2i> getGuiExtraAreas()
    {
        if (WindowManager.isRenderingInWindow()) return EVERYWHERE;
        return Minecraft.getInstance().screen instanceof DesktopScreen desktop
            ? desktop.getReservedAreas()
            : List.of();
    }
}
