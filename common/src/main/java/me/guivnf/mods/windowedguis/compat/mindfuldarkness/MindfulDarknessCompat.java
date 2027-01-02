package me.guivnf.mods.windowedguis.compat.mindfuldarkness;

import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.compat.McCompat;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.components.AbstractWidget;

public final class MindfulDarknessCompat
{
    private static final int CLOSE_SIZE = 15;
    private static final int CLOSE_FROM_RIGHT = 24;
    private static final int CLOSE_FROM_TOP = -18;
    private static final boolean PRESENT = Platform.isModLoaded("mindfuldarkness");

    private MindfulDarknessCompat() {}

    public static boolean isCloseButton(DesktopScreen desktop, AbstractWidget widget)
    {
        if (!PRESENT || widget.getWidth() != CLOSE_SIZE || widget.getHeight() != CLOSE_SIZE) return false;
        AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) desktop;
        return McCompat.widgetX(widget) == frame.windowedguis$getLeftPos() + frame.windowedguis$getImageWidth() - CLOSE_FROM_RIGHT
            && McCompat.widgetY(widget) == frame.windowedguis$getTopPos() + CLOSE_FROM_TOP;
    }
}
