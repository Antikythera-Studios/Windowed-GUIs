package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;
import me.guivnf.mods.windowedguis.compat.mindfuldarkness.MindfulDarknessCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class Tray
{
    private static final int GAP = 3;
    private static final int MARGIN = 1;
    private static final int PROFILE_BUTTON_SIZE = 10;

    private record Item(AbstractWidget widget, float x, float y, float scale)
    {
        double localX(double mx) { return McCompat.widgetX(widget) + (mx - x) / scale; }

        double localY(double my) { return McCompat.widgetY(widget) + (my - y) / scale; }

        boolean contains(double mx, double my)
        {
            return mx >= x && mx < x + widget.getWidth() * scale && my >= y && my < y + widget.getHeight() * scale;
        }
    }

    private final DesktopScreen desktop;
    private List<Item> items = List.of();
    private int left;

    Tray(DesktopScreen desktop)
    {
        this.desktop = desktop;
    }

    void layout(boolean hasProfileButton)
    {
        List<AbstractWidget> widgets = new ArrayList<>(OverlayWidgets.attached(desktop));
        widgets.removeIf(widget -> !widget.active || !widget.visible || MindfulDarknessCompat.isCloseButton(desktop, widget));
        widgets.sort(Comparator.comparingInt((AbstractWidget widget) -> McCompat.widgetX(widget)).reversed());

        items = new ArrayList<>();
        float x = desktop.width - GAP;
        for (AbstractWidget widget : widgets)
        {
            float scale = Math.min((Taskbar.HEIGHT - 2f * MARGIN) / widget.getHeight(), Taskbar.textScale());
            x -= widget.getWidth() * scale;
            items.add(new Item(widget, x, (Taskbar.HEIGHT - widget.getHeight() * scale) / 2, scale));
            x -= GAP;
        }
        if (hasProfileButton) x -= PROFILE_BUTTON_SIZE + GAP;
        left = (int) x;
        Taskbar.setTrayWidth(desktop.width - left);
    }

    int profileButtonX()
    {
        return left + GAP;
    }

    int profileButtonY()
    {
        return Taskbar.visibleHeight() == 0 ? -PROFILE_BUTTON_SIZE * 2 : (Taskbar.HEIGHT - PROFILE_BUTTON_SIZE) / 2;
    }

    void render(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        if (Taskbar.visibleHeight() == 0) return;
        for (Item item : items)
        {
            gg.pose().pushPose();
            gg.pose().translate(item.x, item.y, 0);
            gg.pose().scale(item.scale, item.scale, 1);
            gg.pose().translate(-McCompat.widgetX(item.widget), -McCompat.widgetY(item.widget), 0);
            item.widget.render(gg, (int) Math.floor(item.localX(mouseX)), (int) Math.floor(item.localY(mouseY)), partial);
            gg.pose().popPose();
        }
    }

    boolean contains(double mx, double my)
    {
        return Taskbar.visibleHeight() > 0 && mx >= left && my < Taskbar.HEIGHT;
    }

    boolean mouseClicked(double mx, double my, int button)
    {
        if (!contains(mx, my)) return false;
        for (Item item : items)
        {
            if (item.contains(mx, my) && item.widget.mouseClicked(item.localX(mx), item.localY(my), button)) return true;
        }
        return false;
    }
}
