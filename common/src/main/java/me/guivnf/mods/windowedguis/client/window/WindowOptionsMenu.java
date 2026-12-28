package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

final class WindowOptionsMenu
{
    private static final int WIDTH = 118;
    private static final int BASE_HEIGHT = 73;
    private static final int PAD = 4;
    private static final int ROW_H = 13;
    private static final int LABEL_W = 22;
    private static final int VALUE_W = 22;
    private static final int NUDGE_LABEL_W = 36;
    private static final int ARROW_W = 8;
    private static final int ARROW_H = 11;
    private static final int PIN_ROW = 1;
    private static final int CLEAR_ROW = 2;
    private static final int CHROME_ROW = 3;
    private static final int COLOR_ROW = 4;
    private static final int TRASH_ROW = 5;
    private static final int SWATCH_W = 10;
    private static final int SWATCH_H = 11;
    private static final int THUMB_W = 4;
    private static final int NOTHING = -1;
    private static final int TEXT_COLOR = 0xFFCCCCCC;
    private static final int VALUE_COLOR = 0xFFAAAAAA;
    private static final int BUTTON_COLOR = 0xFF383848;
    private static final int HOVERED_COLOR = 0xFF606070;
    private static final int NO_TINT = 0xFFFFFFFF;
    private static final int[] TAB_COLORS = {
        NO_TINT, 0xFFFF6868, 0xFFFFA040, 0xFFFFE040, 0xFF80E060, 0xFF40C0E0, 0xFF6580FF, 0xFFC066E0
    };
    private static final WindowIcons.Arrow[] ARROWS = {
        WindowIcons.Arrow.LEFT, WindowIcons.Arrow.RIGHT, WindowIcons.Arrow.UP, WindowIcons.Arrow.DOWN
    };

    private final Window window;
    private boolean open;
    private boolean sliding;
    private int offsetX;
    private int offsetY;

    WindowOptionsMenu(Window window)
    {
        this.window = window;
    }

    boolean isOpen()
    {
        return open;
    }

    void toggle()
    {
        if (open)
        {
            close();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int maxX = mc.getWindow().getGuiScaledWidth() - WIDTH - 1;
        int maxY = mc.getWindow().getGuiScaledHeight() - height() - 1;
        int below = window.y() + Math.round((Window.BTN_MARGIN + Window.BTN) * window.scale()) + 2;
        offsetX = Math.max(0, Math.min(maxX, window.optionsBtnX())) - window.x();
        offsetY = Math.max(0, Math.min(maxY, below)) - window.y();
        open = true;
    }

    void close()
    {
        open = false;
        sliding = false;
    }

    boolean stopSliding()
    {
        boolean wasSliding = sliding;
        sliding = false;
        return wasSliding;
    }

    boolean slideTo(double mx)
    {
        if (sliding) window.setScale(scaleAt((mx - sliderX()) / sliderW()));
        return sliding;
    }

    boolean contains(double mx, double my)
    {
        return open && isOver(mx, my, left(), top(), WIDTH, height());
    }

    boolean mouseClicked(double mx, double my)
    {
        if (!open) return false;
        if (!contains(mx, my))
        {
            if (!window.hitOptionsBtn(mx, my)) close();
            return false;
        }

        int chromeArrow = arrowAt(mx, my, CHROME_ROW);
        int trashArrow = hasTrashRow() ? arrowAt(mx, my, TRASH_ROW) : NOTHING;
        int color = colorAt(mx, my);
        if (isOverSlider(mx, my))
        {
            sliding = true;
            slideTo(mx);
            window.saveState();
        }
        else if (isOverPin(mx, my)) window.togglePinned();
        else if (isOverClear(mx, my))
        {
            window.resetToDefault();
            close();
        }
        else if (chromeArrow != NOTHING) window.nudgeChrome(stepX(chromeArrow), stepY(chromeArrow));
        else if (trashArrow != NOTHING) TrashSlotCompat.nudgeSlot(stepX(trashArrow), stepY(trashArrow));
        else if (color != NOTHING)
        {
            Tab tab = window.activeTab();
            tab.tintColor = TAB_COLORS[color];
            WindowManager.setTabColor(tab.stateKey, tab.tintColor);
        }
        return true;
    }

    void render(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!open) return;
        Font font = Minecraft.getInstance().font;
        gg.pose().pushPose();
        gg.pose().translate(0.0, 0.0, 400.0);
        gg.fill(left(), top(), left() + WIDTH, top() + height(), 0xE8202028);
        gg.fill(left(), top(), left() + WIDTH, top() + 1, 0xFF707080);

        renderSlider(gg, font, mouseX, mouseY);
        renderPin(gg, font, mouseX, mouseY);
        renderClear(gg, font, mouseX, mouseY);

        int divider = rowY(CHROME_ROW) - 2;
        gg.fill(left() + PAD, divider, left() + WIDTH - PAD, divider + 1, 0xFF45454F);
        renderNudgeRow(gg, font, CHROME_ROW, "chrome",
            window.chromeOffsetX() + "," + window.chromeOffsetY(), mouseX, mouseY);
        renderColors(gg, mouseX, mouseY);
        if (hasTrashRow())
        {
            int[] offset = TrashSlotCompat.readSlotOffset();
            String value = offset == null ? text("no_inventory").getString() : offset[0] + "," + offset[1];
            renderNudgeRow(gg, font, TRASH_ROW, "trash", value, mouseX, mouseY);
        }
        gg.pose().popPose();
    }

    private void renderSlider(GuiGraphics gg, Font font, int mouseX, int mouseY)
    {
        int textY = top() + PAD + 3;
        int x = sliderX();
        int y = sliderY();
        int middle = x + (sliderW() - 1) / 2;
        int thumb = x + Math.round(positionOf(window.scale()) * (sliderW() - THUMB_W));
        boolean active = sliding || isOverSlider(mouseX, mouseY);
        String value = String.format(Locale.ROOT, "%.1fx", window.scale());
        drawFitting(gg, font, text("size"), left() + PAD, textY, LABEL_W);
        gg.fill(x, y, x + sliderW(), y + 2, 0xFF555560);
        gg.fill(middle, y - 2, middle + 1, y + 4, 0xFF888896);
        gg.fill(thumb, y - 2, thumb + THUMB_W, y + 5, active ? 0xFFFFFFFF : 0xFFE0E0E8);
        gg.drawString(font, value, left() + WIDTH - PAD - font.width(value), textY, VALUE_COLOR, false);
    }

    private void renderPin(GuiGraphics gg, Font font, int mouseX, int mouseY)
    {
        int row = rowY(PIN_ROW);
        int iconX = left() + PAD;
        int iconY = row + (ROW_H - Window.BTN) / 2;
        int textX = iconX + Window.BTN + PAD;
        boolean hovered = isOverPin(mouseX, mouseY);
        if (hovered) gg.fill(iconX - 1, row, left() + WIDTH - PAD + 1, row + ROW_H, 0x40FFFFFF);
        WindowIcons.draw(gg, WindowIcons.PIN, iconX, iconY, Window.BTN, Window.BTN, hovered || window.isPinned());
        drawFitting(gg, font, text(window.isPinned() ? "locked" : "lock"), textX, iconY + 1, left() + WIDTH - PAD - textX);
    }

    private void renderClear(GuiGraphics gg, Font font, int mouseX, int mouseY)
    {
        int y = rowY(CLEAR_ROW) + 1;
        String label = font.plainSubstrByWidth(text("clear").getString(), WIDTH - 2 * PAD);
        gg.fill(left() + PAD, y, left() + WIDTH - PAD, y + 10, isOverClear(mouseX, mouseY) ? HOVERED_COLOR : BUTTON_COLOR);
        gg.drawString(font, label, left() + (WIDTH - font.width(label)) / 2, y + 2, 0xFFFFFFFF, false);
    }

    private void renderColors(GuiGraphics gg, int mouseX, int mouseY)
    {
        int y = rowY(COLOR_ROW) + (ROW_H - SWATCH_H) / 2;
        int hovered = colorAt(mouseX, mouseY);
        for (int i = 0; i < TAB_COLORS.length; i++)
        {
            int x = colorX(i);
            int border = TAB_COLORS[i] == window.activeTab().tintColor ? 0xFFFFE040 : i == hovered ? 0xFFFFFFFF : 0xFF000000;
            gg.fill(x, y, x + SWATCH_W, y + SWATCH_H, border);
            gg.fill(x + 1, y + 1, x + SWATCH_W - 1, y + SWATCH_H - 1, TAB_COLORS[i]);
            if (TAB_COLORS[i] == NO_TINT) renderStrike(gg, x + 1, y + 1, Math.min(SWATCH_W, SWATCH_H) - 2);
        }
    }

    private static void renderStrike(GuiGraphics gg, int x, int y, int size)
    {
        for (int i = 0; i < size; i++)
        {
            gg.fill(x + i, y + size - 1 - i, x + i + 1, y + size - i, 0xFFCC4040);
        }
    }

    private void renderNudgeRow(GuiGraphics gg, Font font, int row, String label, String value, int mouseX, int mouseY)
    {
        int textY = rowY(row) + (ROW_H - 8) / 2 + 1;
        int y = rowY(row) + (ROW_H - ARROW_H) / 2;
        int hovered = arrowAt(mouseX, mouseY, row);
        drawFitting(gg, font, text(label), left() + PAD, textY, NUDGE_LABEL_W);
        for (int i = 0; i < ARROWS.length; i++)
        {
            gg.fill(arrowX(i), y, arrowX(i) + ARROW_W, y + ARROW_H, i == hovered ? HOVERED_COLOR : BUTTON_COLOR);
            WindowIcons.drawCoordArrow(gg, ARROWS[i], arrowX(i), y, i == hovered);
        }
        gg.drawString(font, value, arrowX(ARROWS.length) + 2, textY, VALUE_COLOR, false);
    }

    private static void drawFitting(GuiGraphics gg, Font font, Component text, int x, int y, int width)
    {
        gg.drawString(font, font.plainSubstrByWidth(text.getString(), width), x, y, TEXT_COLOR, false);
    }

    private static Component text(String name)
    {
        return Component.translatable("windowedguis.window." + name);
    }

    private boolean hasTrashRow()
    {
        return window.getChild() instanceof InventoryScreen && TrashSlotCompat.isPresent();
    }

    private int left() { return window.x() + offsetX; }
    private int top() { return window.y() + offsetY; }
    private int height() { return BASE_HEIGHT + (hasTrashRow() ? ROW_H : 0); }
    private int rowY(int row) { return top() + PAD + row * ROW_H; }
    private int sliderX() { return left() + PAD + LABEL_W; }
    private int sliderY() { return top() + PAD + 5; }
    private int sliderW() { return WIDTH - 2 * PAD - LABEL_W - VALUE_W; }
    private int arrowX(int arrow) { return left() + PAD + NUDGE_LABEL_W + arrow * ARROW_W; }
    private int colorX(int color) { return left() + (WIDTH - TAB_COLORS.length * SWATCH_W) / 2 + color * SWATCH_W; }

    private boolean isOverSlider(double mx, double my)
    {
        return isOver(mx, my, sliderX() - 2, sliderY() - 4, sliderW() + 4, 10);
    }

    private boolean isOverPin(double mx, double my)
    {
        return isOver(mx, my, left() + PAD, rowY(PIN_ROW) + (ROW_H - Window.BTN) / 2, WIDTH - 2 * PAD, Window.BTN);
    }

    private boolean isOverClear(double mx, double my)
    {
        return isOver(mx, my, left() + PAD, rowY(CLEAR_ROW) + 1, WIDTH - 2 * PAD, 10);
    }

    private int colorAt(double mx, double my)
    {
        for (int i = 0; i < TAB_COLORS.length; i++)
        {
            if (isOver(mx, my, colorX(i), rowY(COLOR_ROW) + (ROW_H - SWATCH_H) / 2, SWATCH_W, SWATCH_H)) return i;
        }
        return NOTHING;
    }

    private int arrowAt(double mx, double my, int row)
    {
        for (int i = 0; i < ARROWS.length; i++)
        {
            if (isOver(mx, my, arrowX(i), rowY(row) + (ROW_H - ARROW_H) / 2, ARROW_W, ARROW_H)) return i;
        }
        return NOTHING;
    }

    private static boolean isOver(double mx, double my, int x, int y, int width, int height)
    {
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    private static int stepX(int arrow)
    {
        return switch (ARROWS[arrow])
        {
            case LEFT -> -1;
            case RIGHT -> 1;
            default -> 0;
        };
    }

    private static int stepY(int arrow)
    {
        return switch (ARROWS[arrow])
        {
            case UP -> -1;
            case DOWN -> 1;
            default -> 0;
        };
    }

    private static float scaleAt(double position)
    {
        float t = (float) Math.max(0.0, Math.min(1.0, position));
        if (t <= 0.5f) return Window.MIN_SCALE + t * 2f * (1f - Window.MIN_SCALE);
        return 1f + (t - 0.5f) * 2f * (Window.MAX_SCALE - 1f);
    }

    private static float positionOf(float scale)
    {
        if (scale <= 1f) return (scale - Window.MIN_SCALE) / (1f - Window.MIN_SCALE) * 0.5f;
        return 0.5f + (scale - 1f) / (Window.MAX_SCALE - 1f) * 0.5f;
    }
}
