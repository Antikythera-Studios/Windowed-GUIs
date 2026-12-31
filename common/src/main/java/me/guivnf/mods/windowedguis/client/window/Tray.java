package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;
import me.guivnf.mods.windowedguis.compat.mindfuldarkness.MindfulDarknessCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class Tray
{
    private static final int GAP = 3;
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
    private Area profileButton = new Area(0, 0, 0, 0);
    private int start;

    Tray(DesktopScreen desktop)
    {
        this.desktop = desktop;
    }

    void layout(boolean hasProfileButton)
    {
        List<AbstractWidget> widgets = new ArrayList<>(OverlayWidgets.docked(desktop));
        widgets.removeIf(widget -> !widget.active || !widget.visible || MindfulDarknessCompat.isCloseButton(desktop, widget));
        widgets.sort(Comparator.comparingInt((AbstractWidget widget) -> McCompat.widgetX(widget)).reversed());

        items = new ArrayList<>();
        int entry = Taskbar.entrySize();
        float fit = Math.min(1f, Taskbar.trayRoom() / Math.max(1f, lengthOf(widgets)));
        int along = Taskbar.length() - GAP;
        for (AbstractWidget widget : widgets)
        {
            float scale = scaleOf(widget) * fit;
            float width = widget.getWidth() * scale;
            float height = widget.getHeight() * scale;
            int length = Mth.ceil(Taskbar.isVertical() ? height : width);
            along -= length;
            Area cell = Taskbar.place(along, Taskbar.MARGIN, length, entry);
            items.add(new Item(widget, cell.x() + (cell.width() - width) / 2, cell.y() + (cell.height() - height) / 2, scale));
            along -= GAP;
        }
        if (hasProfileButton) along -= PROFILE_BUTTON_SIZE;
        profileButton = Taskbar.place(along, Taskbar.MARGIN + (entry - PROFILE_BUTTON_SIZE) / 2, PROFILE_BUTTON_SIZE, PROFILE_BUTTON_SIZE);
        if (hasProfileButton) along -= GAP;
        start = along;
        Taskbar.setTrayLength(Taskbar.length() - start);
    }

    private static float scaleOf(AbstractWidget widget)
    {
        float scale = Math.min(Taskbar.entrySize() / (float) widget.getHeight(), Taskbar.textScale());
        return Taskbar.isVertical() ? Math.min(scale, Taskbar.entrySize() / (float) widget.getWidth()) : scale;
    }

    private static float lengthOf(List<AbstractWidget> widgets)
    {
        float length = 0f;
        for (AbstractWidget widget : widgets)
        {
            length += (Taskbar.isVertical() ? widget.getHeight() : widget.getWidth()) * scaleOf(widget) + GAP;
        }
        return length;
    }

    int profileButtonX()
    {
        return profileButton.x();
    }

    int profileButtonY()
    {
        return profileButton.y();
    }

    void render(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial)
    {
        if (!Taskbar.isShown()) return;
        for (Item item : items)
        {
            gg.pose().pushMatrix();
            gg.pose().translate(item.x, item.y);
            gg.pose().scale(item.scale, item.scale);
            gg.pose().translate(-McCompat.widgetX(item.widget), -McCompat.widgetY(item.widget));
            item.widget.extractRenderState(gg, (int) Math.floor(item.localX(mouseX)), (int) Math.floor(item.localY(mouseY)), partial);
            gg.pose().popMatrix();
        }
    }

    boolean contains(double mx, double my)
    {
        return Taskbar.isShown() && Taskbar.place(start, 0, Taskbar.length() - start, Taskbar.size()).contains(mx, my);
    }

    boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)
    {
        double mx = event.x();
        double my = event.y();
        if (!contains(mx, my)) return false;
        for (Item item : items)
        {
            if (item.contains(mx, my) && item.widget.mouseClicked(new MouseButtonEvent(item.localX(mx), item.localY(my), event.buttonInfo()), doubleClick)) return true;
        }
        return false;
    }
}
