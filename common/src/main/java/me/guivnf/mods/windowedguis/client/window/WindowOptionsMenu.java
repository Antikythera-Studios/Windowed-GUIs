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
    private static final int WIDTH = 136;
    private static final int PAD = 6;
    private static final int ROW_H = 14;
    private static final int LABEL_W = 24;
    private static final int VALUE_W = 24;
    private static final int NUDGE_LABEL_W = 38;
    private static final int ARROW_SIZE = 11;
    private static final int LOCK_ROW = 1;
    private static final int TARGET_ROW = 2;
    private static final int CHROME_ROW = 3;
    private static final int COLOR_ROW = 4;
    private static final int RESET_ROW = 5;
    private static final int TRASH_ROW = 6;
    private static final int ICON_SIZE = 10;
    private static final int NOTHING = -1;
    private static final int UNLIT = 0xFF8C8C8C;
    private static final int[] TAB_COLORS = {
        Sprite.NO_TINT, 0xFFFF6868, 0xFFFFA040, 0xFFFFE040, 0xFF80E060, 0xFF40C0E0, 0xFF6580FF, 0xFFC066E0
    };
    private static final int[] STEP_X = {-1, 1, 0, 0};
    private static final int[] STEP_Y = {0, 0, -1, 1};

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
        offsetX = Math.max(1, Math.min(maxX, window.optionsBtnX())) - window.x();
        offsetY = Math.max(1, Math.min(maxY, below)) - window.y();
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
        return open && new Area(left(), top(), WIDTH, height()).contains(mx, my);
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
        else if (rowArea(LOCK_ROW).contains(mx, my)) window.togglePinned();
        else if (rowArea(TARGET_ROW).contains(mx, my) && ShiftTarget.canBe(window)) ShiftTarget.toggle(window);
        else if (rowArea(RESET_ROW).contains(mx, my))
        {
            window.resetToDefault();
            close();
        }
        else if (chromeArrow != NOTHING) window.nudgeChrome(STEP_X[chromeArrow], STEP_Y[chromeArrow]);
        else if (trashArrow != NOTHING) TrashSlotCompat.nudgeSlot(STEP_X[trashArrow], STEP_Y[trashArrow]);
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
        Sprite.PANEL.draw(gg, new Area(left(), top(), WIDTH, height()));

        renderSlider(gg, font, mouseX, mouseY);
        Area lock = rowArea(LOCK_ROW);
        if (lock.contains(mouseX, mouseY)) Sprite.ROW.draw(gg, lock);
        WindowButton.PIN.draw(gg, lock.x() + 2, lock.y() + 2, Window.BTN, window.isPinned());
        renderToggle(gg, font, lock, window.isPinned() ? "locked" : "lock", true);
        renderTarget(gg, font, mouseX, mouseY);
        renderNudgeRow(gg, font, CHROME_ROW, "chrome",
            window.chromeOffsetX() + "," + window.chromeOffsetY(), mouseX, mouseY);
        renderColors(gg, mouseX, mouseY);
        renderReset(gg, font, mouseX, mouseY);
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
        int textY = rowY(0) + 3;
        int thumb = sliderX() + Math.round(positionOf(window.scale()) * (sliderW() - Sprite.SLIDER_THUMB.width));
        String value = String.format(Locale.ROOT, "%.1fx", window.scale());
        drawFitting(gg, font, text("size"), left() + PAD + 1, textY, LABEL_W);
        Sprite.SLIDER_TRACK.draw(gg, new Area(sliderX(), sliderY(), sliderW(), Sprite.SLIDER_TRACK.height));
        Sprite.SLIDER_THUMB.draw(gg, thumb, rowY(0) + 2, 0, sliding || isOverSlider(mouseX, mouseY) ? 1 : 0);
        gg.drawString(font, value, left() + WIDTH - PAD - font.width(value), textY, GuiColors.TEXT.argb(), false);
    }

    private void renderTarget(GuiGraphics gg, Font font, int mouseX, int mouseY)
    {
        Area row = rowArea(TARGET_ROW);
        boolean possible = ShiftTarget.canBe(window);
        if (possible && row.contains(mouseX, mouseY)) Sprite.ROW.draw(gg, row);
        Sprite.TARGET.draw(gg, row.x() + 1, row.y() + 1, ICON_SIZE + 1, ICON_SIZE + 1, 0, 0,
            ShiftTarget.is(window) ? Sprite.NO_TINT : UNLIT);
        renderToggle(gg, font, row, ShiftTarget.is(window) ? "is_target" : "target", possible);
    }

    private void renderToggle(GuiGraphics gg, Font font, Area row, String label, boolean enabled)
    {
        int textX = row.x() + ICON_SIZE + 5;
        String fitted = font.plainSubstrByWidth(text(label).getString(), row.right() - textX);
        gg.drawString(font, fitted, textX, row.y() + 3, (enabled ? GuiColors.TEXT : GuiColors.TEXT_DIMMED).argb(), false);
    }

    private void renderReset(GuiGraphics gg, Font font, int mouseX, int mouseY)
    {
        Area button = rowArea(RESET_ROW);
        String label = font.plainSubstrByWidth(text("clear").getString(), button.width() - 4);
        Sprite.BUTTON.draw(gg, button, button.contains(mouseX, mouseY) ? 2 : 1);
        gg.drawString(font, label, button.x() + (button.width() - font.width(label)) / 2, button.y() + 3, GuiColors.TEXT_ON_BUTTON.argb(), true);
    }

    private void renderColors(GuiGraphics gg, int mouseX, int mouseY)
    {
        int hovered = colorAt(mouseX, mouseY);
        for (int i = 0; i < TAB_COLORS.length; i++)
        {
            Area swatch = colorArea(i);
            boolean chosen = TAB_COLORS[i] == window.activeTab().tintColor;
            Sprite.SWATCH.draw(gg, swatch.x() + 1, swatch.y() + 1, Sprite.SWATCH.width, Sprite.SWATCH.height, 0, 0, TAB_COLORS[i]);
            if (TAB_COLORS[i] == Sprite.NO_TINT) Sprite.SWATCH_NONE.draw(gg, swatch.x() + 1, swatch.y() + 1, 0, 0);
            Sprite.SWATCH_FRAME.draw(gg, swatch, chosen ? 2 : i == hovered ? 1 : 0);
        }
    }

    private void renderNudgeRow(GuiGraphics gg, Font font, int row, String label, String value, int mouseX, int mouseY)
    {
        int textY = rowY(row) + 3;
        int hovered = arrowAt(mouseX, mouseY, row);
        drawFitting(gg, font, text(label), left() + PAD + 1, textY, NUDGE_LABEL_W);
        for (int i = 0; i < STEP_X.length; i++)
        {
            Area arrow = arrowArea(i, row);
            Sprite.BUTTON.draw(gg, arrow, i == hovered ? 2 : 1);
            Sprite.ARROWS.draw(gg, arrow.x() + 2, arrow.y() + 2, i, 0);
        }
        gg.drawString(font, value, left() + WIDTH - PAD - font.width(value), textY, GuiColors.TEXT.argb(), false);
    }

    private static void drawFitting(GuiGraphics gg, Font font, Component text, int x, int y, int width)
    {
        gg.drawString(font, font.plainSubstrByWidth(text.getString(), width), x, y, GuiColors.TEXT.argb(), false);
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
    private int height() { return 2 * PAD + (hasTrashRow() ? TRASH_ROW + 1 : TRASH_ROW) * ROW_H; }
    private int rowY(int row) { return top() + PAD + row * ROW_H; }
    private Area rowArea(int row) { return new Area(left() + PAD, rowY(row), WIDTH - 2 * PAD, ROW_H - 1); }
    private int sliderX() { return left() + PAD + LABEL_W; }
    private int sliderY() { return rowY(0) + 5; }
    private int sliderW() { return WIDTH - 2 * PAD - LABEL_W - VALUE_W; }
    private Area arrowArea(int arrow, int row) { return new Area(left() + PAD + NUDGE_LABEL_W + arrow * ARROW_SIZE, rowY(row) + 1, ARROW_SIZE, ARROW_SIZE); }

    private Area colorArea(int color)
    {
        int stride = (WIDTH - 2 * PAD - Sprite.SWATCH_FRAME.width) / (TAB_COLORS.length - 1);
        return new Area(left() + PAD + color * stride, rowY(COLOR_ROW) + 1, Sprite.SWATCH_FRAME.width, Sprite.SWATCH_FRAME.height);
    }

    private boolean isOverSlider(double mx, double my)
    {
        return new Area(sliderX() - 2, rowY(0), sliderW() + 4, ROW_H - 1).contains(mx, my);
    }

    private int colorAt(double mx, double my)
    {
        for (int i = 0; i < TAB_COLORS.length; i++) if (colorArea(i).contains(mx, my)) return i;
        return NOTHING;
    }

    private int arrowAt(double mx, double my, int row)
    {
        for (int i = 0; i < STEP_X.length; i++) if (arrowArea(i, row).contains(mx, my)) return i;
        return NOTHING;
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
