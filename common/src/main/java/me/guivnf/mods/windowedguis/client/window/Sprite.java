package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.draw.SpriteElement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

final class Sprite
{
    static final Sprite PANEL = new Sprite("panel", 16, 16, 4, 1, 1);
    static final Sprite TASKBAR = new Sprite("taskbar", 16, 16, 4, 1, 1);
    static final Sprite TASKBAR_ENTRY = new Sprite("taskbar_entry", 18, 18, 2, 1, 4);
    static final Sprite BUTTON = new Sprite("button", 20, 20, 3, 1, 3);
    static final Sprite GRIP = new Sprite("grip", 3, 3, 0, 1, 2);
    static final Sprite HANDLE = new Sprite("handle", 12, 12, 4, 1, 2);
    static final Sprite ROW = new Sprite("row", 8, 8, 1, 1, 1);
    static final Sprite SLIDER_TRACK = new Sprite("slider_track", 8, 4, 1, 1, 1);
    static final Sprite SLIDER_THUMB = new Sprite("slider_thumb", 5, 9, 0, 1, 2);
    static final Sprite SWATCH = new Sprite("swatch", 8, 9, 0, 1, 1);
    static final Sprite SWATCH_NONE = new Sprite("swatch_none", 8, 9, 0, 1, 1);
    static final Sprite SWATCH_FRAME = new Sprite("swatch_frame", 10, 11, 0, 1, 3);
    static final Sprite TEXT_FIELD = new Sprite("text_field", 8, 8, 1, 1, 2);
    static final Sprite BADGES = new Sprite("badges", 7, 7, 0, 4, 1);
    static final Sprite PROGRESS = new Sprite("progress", 8, 3, 1, 1, 2);
    static final Sprite GUIDE = new Sprite("guide", 4, 4, 0, 1, 1);
    static final Sprite DROP_TARGET = new Sprite("drop_target", 8, 8, 2, 1, 1);
    static final Sprite SHIFT_TARGET = new Sprite("shift_target", 8, 8, 2, 1, 1);
    static final Sprite SEARCH_MATCH = new Sprite("search_match", 16, 16, 0, 1, 1);
    static final Sprite LANDED = new Sprite("landed", 16, 16, 0, 1, 1);
    static final Sprite SEARCH_OTHER = new Sprite("search_other", 16, 16, 0, 1, 1);
    static final Sprite ARROWS = new Sprite("arrows", 7, 7, 0, 4, 2);
    static final Sprite WINDOW_BUTTONS = new Sprite("window_buttons", 9, 9, 0, 3, 2);
    static final Sprite WINDOW_CHROME = new Sprite("window_chrome", 37, 15, 0, 1, 2);
    static final Sprite TAB = new Sprite("tab", 16, 14, 2, 1, 3);
    static final Sprite MENU_ICONS = new Sprite("menu_icons", 9, 9, 0, 4, 2);
    static final Sprite SWITCH = new Sprite("switch", 16, 9, 0, 2, 2);
    static final Sprite SEPARATOR = new Sprite("separator", 8, 2, 0, 1, 1);
    static final Sprite CHECKBOX = new Sprite("checkbox", 14, 14, 0, 2, 2);
    static final Sprite BLACKLIST_ROW = new Sprite("blacklist_row", 8, 8, 1, 1, 2);
    static final Sprite SCROLLBAR = new Sprite("scrollbar", 6, 8, 1, 1, 2);
    static final Sprite SETTINGS = new Sprite("icon/settings", 16, 16, 0, 1, 1);
    static final Sprite SEARCH = new Sprite("icon/search", 16, 16, 0, 1, 1);
    static final Sprite TIDY = new Sprite("icon/tidy", 16, 16, 0, 1, 1);
    static final Sprite DEPOSIT = new Sprite("icon/deposit", 16, 16, 0, 1, 1);
    static final Sprite RESTOCK = new Sprite("icon/restock", 16, 16, 0, 1, 1);

    static final int NO_TINT = 0xFFFFFFFF;

    final int width;
    final int height;
    private final Identifier texture;
    private final int border;
    private final int columns;
    private final int rows;

    private Sprite(String name, int width, int height, int border, int columns, int rows)
    {
        this.texture = Identifier.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "textures/gui/" + name + ".png");
        this.width = width;
        this.height = height;
        this.border = border;
        this.columns = columns;
        this.rows = rows;
    }

    void draw(GuiGraphicsExtractor gg, Area area)
    {
        draw(gg, area, 0);
    }

    void draw(GuiGraphicsExtractor gg, Area area, int row)
    {
        draw(gg, area.x(), area.y(), area.width(), area.height(), 0, row, NO_TINT);
    }

    void draw(GuiGraphicsExtractor gg, int x, int y, int column, int row)
    {
        draw(gg, x, y, width, height, column, row, NO_TINT);
    }

    void drawFaded(GuiGraphicsExtractor gg, int x, int y, float opacity)
    {
        draw(gg, x, y, width, height, 0, 0, Math.round(opacity * 255) << 24 | NO_TINT & 0xFFFFFF);
    }

    void draw(GuiGraphicsExtractor gg, int x, int y, int drawnWidth, int drawnHeight, int column, int row, int tint)
    {
        if (drawnWidth <= 0 || drawnHeight <= 0) return;
        int u = column * width;
        int v = row * height;
        List<SpriteElement.Part> parts = new ArrayList<>();
        if (border == 0) add(parts, x, y, drawnWidth, drawnHeight, u, v, width, height);
        else addSliced(parts, x, y, drawnWidth, drawnHeight, u, v);
        SpriteElement.add(gg, texture, x, y, drawnWidth, drawnHeight, parts, tint);
    }

    private void addSliced(List<SpriteElement.Part> parts, int x, int y, int drawnWidth, int drawnHeight, int u, int v)
    {
        int edgeX = Math.min(border, drawnWidth / 2);
        int edgeY = Math.min(border, drawnHeight / 2);
        int innerWidth = drawnWidth - 2 * edgeX;
        int innerHeight = drawnHeight - 2 * edgeY;
        int right = x + drawnWidth - edgeX;
        int bottom = y + drawnHeight - edgeY;
        int uRight = u + width - edgeX;
        int vBottom = v + height - edgeY;
        add(parts, x, y, edgeX, edgeY, u, v, edgeX, edgeY);
        add(parts, right, y, edgeX, edgeY, uRight, v, edgeX, edgeY);
        add(parts, x, bottom, edgeX, edgeY, u, vBottom, edgeX, edgeY);
        add(parts, right, bottom, edgeX, edgeY, uRight, vBottom, edgeX, edgeY);
        tile(parts, x + edgeX, y, innerWidth, edgeY, u + border, v, width - 2 * border, edgeY);
        tile(parts, x + edgeX, bottom, innerWidth, edgeY, u + border, vBottom, width - 2 * border, edgeY);
        tile(parts, x, y + edgeY, edgeX, innerHeight, u, v + border, edgeX, height - 2 * border);
        tile(parts, right, y + edgeY, edgeX, innerHeight, uRight, v + border, edgeX, height - 2 * border);
        tile(parts, x + edgeX, y + edgeY, innerWidth, innerHeight, u + border, v + border, width - 2 * border, height - 2 * border);
    }

    private void tile(List<SpriteElement.Part> parts, int x, int y, int drawnWidth, int drawnHeight, int u, int v, int tileWidth, int tileHeight)
    {
        for (int dy = 0; dy < drawnHeight; dy += tileHeight)
        {
            for (int dx = 0; dx < drawnWidth; dx += tileWidth)
            {
                int partWidth = Math.min(tileWidth, drawnWidth - dx);
                int partHeight = Math.min(tileHeight, drawnHeight - dy);
                add(parts, x + dx, y + dy, partWidth, partHeight, u, v, partWidth, partHeight);
            }
        }
    }

    private void add(List<SpriteElement.Part> parts, int x, int y, int drawnWidth, int drawnHeight, int u, int v, int partWidth, int partHeight)
    {
        if (drawnWidth <= 0 || drawnHeight <= 0) return;
        float textureWidth = columns * width;
        float textureHeight = rows * height;
        parts.add(new SpriteElement.Part(x, y, drawnWidth, drawnHeight, u / textureWidth, v / textureHeight,
            (u + partWidth) / textureWidth, (v + partHeight) / textureHeight));
    }
}
