package me.guivnf.mods.windowedguis.compat.jei;

import mezz.jei.api.gui.handlers.IGuiProperties;
import net.minecraft.client.gui.screens.Screen;

public final class DesktopGuiProperties implements IGuiProperties
{
    public static final int GUI_W = 176;
    public static final int GUI_H = 166;

    private final Class<? extends Screen> screenClass;
    private final int screenW;
    private final int screenH;
    private final int guiLeft;
    private final int guiTop;

    public DesktopGuiProperties(Class<? extends Screen> screenClass, int screenW, int screenH)
    {
        this.screenClass = screenClass;
        this.screenW = screenW;
        this.screenH = screenH;
        this.guiLeft = Math.max(0, (screenW - GUI_W) / 2);
        this.guiTop = Math.max(0, (screenH - GUI_H) / 2);
    }

    @Override public Class<? extends Screen> getScreenClass() { return screenClass; }
    @Override public int getGuiLeft() { return guiLeft; }
    @Override public int getGuiTop() { return guiTop; }
    @Override public int getGuiXSize() { return GUI_W; }
    @Override public int getGuiYSize() { return GUI_H; }
    @Override public int getScreenWidth() { return screenW; }
    @Override public int getScreenHeight() { return screenH; }
}
