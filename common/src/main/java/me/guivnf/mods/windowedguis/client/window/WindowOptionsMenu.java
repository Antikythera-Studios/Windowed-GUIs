package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import me.guivnf.mods.windowedguis.client.draw.Point;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class WindowOptionsMenu
{
    private static final int WIDTH = 150;
    private static final int PAD = 7;
    private static final int ROW_HEIGHT = 14;
    private static final int SEPARATOR_HEIGHT = 6;
    private static final int TEXT_GAP = 4;
    private static final int VALUE_WIDTH = 30;
    private static final int HINT_WIDTH = 150;
    private static final int HINT_GAP = 6;
    private static final int NOTHING = -1;
    private static final int[] TAB_COLORS = {
        Sprite.NO_TINT, 0xFFFF6868, 0xFFFFA040, 0xFFFFE040, 0xFF80E060, 0xFF40C0E0, 0xFF6580FF, 0xFFC066E0
    };

    private enum Row
    {
        SIZE, SETTINGS_END, LOCK, GUARD, TARGET, TRASH, LOCK_TRASH, SWITCHES_END, COLORS, RESET;

        int height()
        {
            return isSeparator() ? SEPARATOR_HEIGHT : ROW_HEIGHT;
        }

        boolean isSeparator()
        {
            return this == SETTINGS_END || this == SWITCHES_END;
        }

        boolean isSwitch()
        {
            return ordinal() >= LOCK.ordinal() && ordinal() <= LOCK_TRASH.ordinal();
        }

        Component text()
        {
            return new TranslatableComponent("windowedguis.window." + name().toLowerCase(Locale.ROOT));
        }

        Component hint()
        {
            return new TranslatableComponent("windowedguis.window." + name().toLowerCase(Locale.ROOT) + ".hint");
        }
    }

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
        offsetX = window.optionsBtnX() - window.x();
        offsetY = window.buttonsBottom() + 1 - window.y();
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
        Area track = track();
        if (sliding) window.setScale(scaleAt((mx - track.x()) / track.width()));
        return sliding;
    }

    private boolean isAvailable(Row row)
    {
        return switch (row)
        {
            case GUARD -> ShiftTarget.isContainer(window);
            case TARGET -> ShiftTarget.canBe(window);
            case TRASH -> TrashDock.canAttach(window);
            case LOCK_TRASH -> TrashDock.isAttached(window);
            default -> true;
        };
    }

    private boolean isOn(Row row)
    {
        return switch (row)
        {
            case LOCK -> window.isPinned();
            case GUARD -> window.isGuarded();
            case TARGET -> ShiftTarget.is(window);
            case TRASH -> TrashDock.isAttached(window);
            case LOCK_TRASH -> TrashDock.isLocked();
            default -> false;
        };
    }

    private void use(Row row, double mx, double my)
    {
        switch (row)
        {
            case SIZE ->
            {
                sliding = track().grown(3).contains(mx, my);
                slideTo(mx);
            }
            case LOCK -> window.togglePinned();
            case GUARD -> window.setGuarded(!window.isGuarded());
            case TARGET -> ShiftTarget.toggle(window);
            case TRASH -> TrashDock.toggle(window);
            case LOCK_TRASH -> TrashDock.toggleLocked();
            case COLORS -> chooseColor(colorAt(mx, my));
            case RESET ->
            {
                window.resetToDefault();
                close();
            }
            default -> {}
        }
    }

    private void chooseColor(int index)
    {
        if (index != NOTHING) window.activeTab().paint(TAB_COLORS[index]);
    }

    private List<Row> rows()
    {
        List<Row> rows = new ArrayList<>();
        for (Row row : Row.values()) if (isAvailable(row)) rows.add(row);
        return rows;
    }

    private int height()
    {
        return 2 * PAD + rows().stream().mapToInt(Row::height).sum() - 1;
    }

    private Area area()
    {
        Area space = Taskbar.workArea();
        int height = height();
        return new Area(Mth.clamp(window.x() + offsetX, space.x() + 1, Math.max(space.x() + 1, space.right() - WIDTH - 1)),
            Mth.clamp(window.y() + offsetY, space.y() + 1, Math.max(space.y() + 1, space.bottom() - height - 1)), WIDTH, height);
    }

    private Area areaOf(Row wanted)
    {
        Area menu = area();
        int y = menu.y() + PAD;
        for (Row row : rows())
        {
            if (row == wanted) return new Area(menu.x() + PAD, y, WIDTH - 2 * PAD, row.height() - 1);
            y += row.height();
        }
        return new Area(0, 0, 0, 0);
    }

    private Row rowAt(double mx, double my)
    {
        for (Row row : rows()) if (!row.isSeparator() && areaOf(row).contains(mx, my)) return row;
        return null;
    }

    boolean contains(double mx, double my)
    {
        return open && area().contains(mx, my);
    }

    boolean mouseClicked(double mx, double my)
    {
        if (!open) return false;
        if (!contains(mx, my))
        {
            if (!window.hitOptionsBtn(mx, my)) close();
            return false;
        }
        Row row = rowAt(mx, my);
        if (row != null) use(row, mx, my);
        return true;
    }

    void render(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!open) return;
        Font font = Minecraft.getInstance().font;
        gg.pose().pushPose();
        gg.pose().translate(0.0, 0.0, 400.0);
        Sprite.PANEL.draw(gg, area());
        Row hovered = rowAt(mouseX, mouseY);
        for (Row row : rows())
        {
            Area area = areaOf(row);
            if (row.isSeparator()) renderSeparator(gg, area);
            else if (row.isSwitch()) renderSwitch(gg, font, row, area, row == hovered);
            else if (row == Row.SIZE) renderSlider(gg, font, area, mouseX, mouseY);
            else if (row == Row.COLORS) renderColors(gg, mouseX, mouseY);
            else renderReset(gg, font, area, row == hovered);
        }
        gg.pose().popPose();
    }

    private static void renderSeparator(GuiGraphics gg, Area area)
    {
        Sprite.SEPARATOR.draw(gg, area.x(), area.y() + 1, area.width(), Sprite.SEPARATOR.height, 0, 0, Sprite.NO_TINT);
    }

    private void renderSwitch(GuiGraphics gg, Font font, Row row, Area area, boolean hovered)
    {
        boolean on = isOn(row);
        if (hovered) Sprite.ROW.draw(gg, area);
        Sprite.MENU_ICONS.draw(gg, area.x() + 2, area.y() + 2, row == Row.LOCK_TRASH ? 0 : row.ordinal() - Row.LOCK.ordinal(), on ? 1 : 0);
        int right = area.right() - Sprite.SWITCH.width - 2;
        Sprite.SWITCH.draw(gg, right, area.y() + 2, hovered ? 1 : 0, on ? 1 : 0);
        int textX = area.x() + 2 + Sprite.MENU_ICONS.width + TEXT_GAP;
        drawFitting(gg, font, row.text(), textX, area.y() + 3, right - 2 - textX);
    }

    private void renderSlider(GuiGraphics gg, Font font, Area area, int mouseX, int mouseY)
    {
        Area track = track();
        int thumb = track.x() + Math.round(positionOf(window.scale()) * (track.width() - Sprite.SLIDER_THUMB.width));
        boolean lit = sliding || track.grown(3).contains(mouseX, mouseY);
        String value = Math.round(window.scale() * 100) + "%";
        drawFitting(gg, font, Row.SIZE.text(), area.x() + 2, area.y() + 3, track.x() - area.x() - 4);
        Sprite.SLIDER_TRACK.draw(gg, track);
        Sprite.SLIDER_THUMB.draw(gg, thumb, area.y() + 2, 0, lit ? 1 : 0);
        gg.drawString(font, value, area.right() - 1 - font.width(value), area.y() + 3, GuiColors.TEXT.argb(), false);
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

    private static void renderReset(GuiGraphics gg, Font font, Area area, boolean hovered)
    {
        String label = font.plainSubstrByWidth(Row.RESET.text().getString(), area.width() - 4);
        Sprite.BUTTON.draw(gg, area, hovered ? 2 : 1);
        gg.drawString(font, label, area.x() + (area.width() - font.width(label)) / 2, area.y() + 3, GuiColors.TEXT_ON_BUTTON.argb(), true);
    }

    private static void drawFitting(GuiGraphics gg, Font font, Component text, int x, int y, int width)
    {
        gg.drawString(font, TaskbarList.fit(font, text.getString(), width), x, y, GuiColors.TEXT.argb(), false);
    }

    boolean renderTooltip(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!contains(mouseX, mouseY)) return false;
        Row row = rowAt(mouseX, mouseY);
        if (row == null || !row.isSwitch()) return true;
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = font.split(row.hint(), HINT_WIDTH);
        Area menu = area();
        int y = areaOf(row).y();
        gg.renderTooltip(font, lines, (screen, x, ignored, width, height) ->
        {
            int right = menu.right() + HINT_GAP;
            int side = right + width + HINT_GAP <= screen.width ? right : Math.max(HINT_GAP, menu.x() - HINT_GAP - width);
            return new Point(side, Mth.clamp(y + 2, HINT_GAP, Math.max(HINT_GAP, screen.height - height - HINT_GAP)));
        }, mouseX, mouseY);
        return true;
    }

    private Area track()
    {
        Area row = areaOf(Row.SIZE);
        int label = Math.min(40, Minecraft.getInstance().font.width(Row.SIZE.text()) + 6);
        return new Area(row.x() + label, row.y() + 5, row.width() - label - VALUE_WIDTH, Sprite.SLIDER_TRACK.height);
    }

    private Area colorArea(int color)
    {
        Area row = areaOf(Row.COLORS);
        int stride = (row.width() - Sprite.SWATCH_FRAME.width) / (TAB_COLORS.length - 1);
        return new Area(row.x() + color * stride, row.y(), Sprite.SWATCH_FRAME.width, Sprite.SWATCH_FRAME.height);
    }

    private int colorAt(double mx, double my)
    {
        for (int i = 0; i < TAB_COLORS.length; i++) if (colorArea(i).contains(mx, my)) return i;
        return NOTHING;
    }

    private static float scaleAt(double position)
    {
        float t = (float) Math.max(0.0, Math.min(1.0, position));
        float scale = t <= 0.5f ? Window.MIN_SCALE + t * 2f * (1f - Window.MIN_SCALE) : 1f + (t - 0.5f) * 2f * (Window.MAX_SCALE - 1f);
        return Math.round(scale * 20f) / 20f;
    }

    private static float positionOf(float scale)
    {
        if (scale <= 1f) return (scale - Window.MIN_SCALE) / (1f - Window.MIN_SCALE) * 0.5f;
        return 0.5f + (scale - 1f) / (Window.MAX_SCALE - 1f) * 0.5f;
    }
}
