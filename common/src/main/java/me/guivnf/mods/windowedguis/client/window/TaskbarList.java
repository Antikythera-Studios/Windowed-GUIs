package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;

final class TaskbarList
{
    private static final int WIDTH = 150;
    private static final int ROW_HEIGHT = 18;
    private static final int PADDING = 5;
    private static final int TEXT_GAP = 4;
    private static final int REACH = 6;
    private static final int PREVIEW_WIDTH = 220;
    private static final int PREVIEW_HEIGHT = 160;
    private static final int PREVIEW_GAP = 4;
    private static final int NONE = -1;

    private TaskbarList() {}

    private static int rowHeight() { return Math.round(ROW_HEIGHT * Taskbar.textScale()); }

    static Area area(TaskbarGroup group)
    {
        return Taskbar.beside(group.area, Math.round(WIDTH * Taskbar.textScale()) + 2 * PADDING,
            group.windows.size() * rowHeight() + 2 * PADDING, 1);
    }

    static Area reach(TaskbarGroup group)
    {
        return area(group).grown(REACH);
    }

    private static Area row(Area list, int index)
    {
        return new Area(list.x() + PADDING, list.y() + PADDING + index * rowHeight(), list.width() - 2 * PADDING, rowHeight());
    }

    private static Area closeArea(Area row)
    {
        int size = Taskbar.buttonSize();
        return new Area(row.right() - size - 3, row.y() + (row.height() - size) / 2, size, size);
    }

    private static int rowAt(TaskbarGroup group, double mx, double my)
    {
        Area list = area(group);
        for (int i = 0; i < group.windows.size(); i++) if (row(list, i).contains(mx, my)) return i;
        return NONE;
    }

    static Window windowAt(TaskbarGroup group, double mx, double my)
    {
        int index = rowAt(group, mx, my);
        return index == NONE ? null : group.windows.get(index);
    }

    static void render(GuiGraphics gg, TaskbarGroup group, int mouseX, int mouseY)
    {
        Area list = area(group);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        Sprite.PANEL.draw(gg, list);
        int hovered = rowAt(group, mouseX, mouseY);
        for (int i = 0; i < group.windows.size(); i++) renderRow(gg, group.windows.get(i), row(list, i), i == hovered, mouseX, mouseY);
        if (hovered != NONE) renderPreview(gg, group.windows.get(hovered), list, row(list, hovered).y());
    }

    private static void renderRow(GuiGraphics gg, Window window, Area row, boolean hovered, int mouseX, int mouseY)
    {
        int tint = window.activeTab().tintColor;
        if (hovered || tint != Sprite.NO_TINT) Sprite.ROW.draw(gg, row.x(), row.y(), row.width(), row.height(), 0, 0, tint);
        int iconSize = row.height() - 2;
        window.renderTaskbarIcon(gg, row.x() + 1, row.y() + 1, iconSize);

        Area close = closeArea(row);
        WindowButton.CLOSE.draw(gg, close.x(), close.y(), close.width(), close.contains(mouseX, mouseY));

        Font font = Minecraft.getInstance().font;
        float scale = Taskbar.textScale();
        int textX = row.x() + iconSize + TEXT_GAP;
        String label = fit(font, window.label().getString(), (int) ((close.x() - TEXT_GAP - textX) / scale));
        gg.pose().pushPose();
        gg.pose().translate(textX, row.y() + (row.height() - (font.lineHeight - 1) * scale) / 2f, 0f);
        gg.pose().scale(scale, scale, 1f);
        gg.drawString(font, label, 0, 0, (window.isMinimized() ? GuiColors.TEXT_DIMMED : GuiColors.TEXT).argb(), false);
        gg.pose().popPose();
    }

    static String fit(Font font, String text, int width)
    {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    private static void renderPreview(GuiGraphics gg, Window window, Area list, int rowY)
    {
        float scale = Math.min(1f, Math.min((float) PREVIEW_WIDTH / window.naturalW(), (float) PREVIEW_HEIGHT / window.naturalH()));
        int width = Math.round(window.naturalW() * scale);
        int height = Math.round(window.naturalH() * scale);
        int x = list.right() + PREVIEW_GAP;
        if (x + width > Taskbar.screenWidth() - 2) x = Math.max(2, list.x() - PREVIEW_GAP - width);
        Area space = Taskbar.workArea();
        int y = Mth.clamp(rowY, space.y() + 1, Math.max(space.y() + 1, space.bottom() - 2 - height));
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        window.renderPreview(gg, x, y, scale);
    }

    static boolean mouseClicked(TaskbarGroup group, double mx, double my)
    {
        int index = rowAt(group, mx, my);
        if (index == NONE) return false;
        Window window = group.windows.get(index);
        if (closeArea(row(area(group), index)).contains(mx, my))
        {
            window.close();
            return false;
        }
        WindowManager.focusOrRestore(window);
        return true;
    }
}
