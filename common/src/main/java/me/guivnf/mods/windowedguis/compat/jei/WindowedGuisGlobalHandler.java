package me.guivnf.mods.windowedguis.compat.jei;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.Taskbar;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;

import java.util.ArrayList;
import java.util.Collection;

public final class WindowedGuisGlobalHandler implements IGlobalGuiHandler
{
    @Override
    public Collection<Rect2i> getGuiExtraAreas()
    {
        if (!(Minecraft.getInstance().screen instanceof DesktopScreen)) {
            return java.util.Collections.emptyList();
        }
        Collection<Rect2i> rects = new ArrayList<>();
        int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        boolean taskbarVisible =
            !me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideTaskbar
            && !Taskbar.isHidden();
        int taskbarH = taskbarVisible ? Taskbar.HEIGHT : 0;
        if (taskbarVisible)
        {
            rects.add(new Rect2i(0, 0, screenW, taskbarH));
        }

        int obstructionBottom = me.guivnf.mods.windowedguis.compat.ftblib
            .FtbLibSidebarCompat.topObstructionBottom();
        if (obstructionBottom > taskbarH)
        {
            int guiLeft = (screenW - me.guivnf.mods.windowedguis.compat.jei
                .DesktopGuiProperties.GUI_W) / 2;
            if (guiLeft < 0) guiLeft = 0;
            if (guiLeft > 0)
            {
                rects.add(new Rect2i(0, 0, guiLeft, obstructionBottom));
            }
        }
        return rects;
    }
}
