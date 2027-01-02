package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TranslatableComponent;
import me.guivnf.mods.windowedguis.config.TaskbarSide;
import me.guivnf.mods.windowedguis.config.WindowedGuisConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import me.guivnf.mods.windowedguis.client.draw.Point;

import java.util.List;

public final class Taskbar
{
    static final int MARGIN = 2;
    static final int GAP = 1;
    private static final int INNER_EDGE = 4;
    private static final int OFF_SCREEN = 4;
    private static final int STANDARD_ENTRY = 18;
    private static final int SECTION_GAP = 4;
    private static final int ENTRIES_KEPT = 2;
    private static final int GRIP_DOTS = 3;
    private static final int GRIP_STEP = 5;
    private static final int GRIP_REACH = 12;
    private static final int TOOLTIP_BORDER = 4;
    private static final int HANDLE_LENGTH = 28;
    private static final int HANDLE_DEPTH = 6;
    private static final int HIDE_THRESHOLD = 6;
    private static final int TAP_TOLERANCE = 3;
    private static final int REVEAL_DEPTH = 3;
    private static final long HIDE_DELAY_MS = 350;
    private static final float SLIDE_MS = 120f;
    private static final float ABOVE_ICONS = 250f;

    private enum Tool
    {
        SETTINGS(Sprite.SETTINGS), SEARCH(Sprite.SEARCH), TIDY(Sprite.TIDY), DEPOSIT(Sprite.DEPOSIT), RESTOCK(Sprite.RESTOCK);

        private final Sprite icon;

        Tool(Sprite icon)
        {
            this.icon = icon;
        }

        Component label()
        {
            return switch (this)
            {
                case SETTINGS -> new TranslatableComponent("windowedguis.config.title");
                case SEARCH -> WindowKeys.describe(WindowKeys.SEARCH);
                case TIDY -> WindowKeys.describe(WindowKeys.TIDY);
                case DEPOSIT -> WindowKeys.describe(WindowKeys.DEPOSIT);
                case RESTOCK -> WindowKeys.describe(WindowKeys.RESTOCK);
            };
        }
    }

    private static List<TaskbarGroup> groups = List.of();
    private static Class<?> openType;
    private static int scroll;
    private static int maxScroll;
    private static boolean overflowing;
    private static int trayLength;

    private static boolean resizing;
    private static double resizeStartDepth;
    private static int resizeStartSize;
    private static boolean putAway;

    private static float shown = 1f;
    private static long lastFrameMs;
    private static long lastWantedMs;

    private Taskbar() {}

    private static TaskbarSide side() { return WindowedGuisConfig.taskbarSide; }
    public static int size() { return WindowedGuisConfig.taskbarSize; }
    static int entrySize() { return size() - MARGIN - INNER_EDGE; }
    static float textScale() { return entrySize() / (float) STANDARD_ENTRY; }
    static int buttonSize() { return entrySize() < 2 * STANDARD_ENTRY ? 9 : 18; }
    static boolean isVertical() { return side().isVertical(); }
    static int length() { return isVertical() ? screenHeight() : screenWidth(); }
    static int screenWidth() { return Minecraft.getInstance().getWindow().getGuiScaledWidth(); }
    static int screenHeight() { return Minecraft.getInstance().getWindow().getGuiScaledHeight(); }
    static boolean isShown() { return shown > 0f && !WindowedGuisConfig.hideTaskbar; }
    public static boolean isResizing() { return resizing; }

    static void setTrayLength(int length)
    {
        trayLength = length;
    }

    static Area place(int along, int depth, int length, int thickness)
    {
        int slidOut = Math.round((1f - (WindowedGuisConfig.hideTaskbar ? 0f : shown)) * (size() + 1));
        return placeFixed(along, depth - slidOut, length, thickness);
    }

    private static Area placeFixed(int along, int depth, int length, int thickness)
    {
        return switch (side())
        {
            case TOP -> new Area(along, depth, length, thickness);
            case BOTTOM -> new Area(along, screenHeight() - depth - thickness, length, thickness);
            case LEFT -> new Area(depth, along, thickness, length);
            case RIGHT -> new Area(screenWidth() - depth - thickness, along, thickness, length);
        };
    }

    private static double depthOf(double mx, double my)
    {
        return switch (side())
        {
            case TOP -> my;
            case BOTTOM -> screenHeight() - my;
            case LEFT -> mx;
            case RIGHT -> screenWidth() - mx;
        };
    }

    static Area bar()
    {
        return place(0, 0, length(), size());
    }

    static Area workArea()
    {
        int taken = reservedSize();
        return switch (side())
        {
            case TOP -> new Area(0, taken, screenWidth(), screenHeight() - taken);
            case BOTTOM -> new Area(0, 0, screenWidth(), screenHeight() - taken);
            case LEFT -> new Area(taken, 0, screenWidth() - taken, screenHeight());
            case RIGHT -> new Area(0, 0, screenWidth() - taken, screenHeight());
        };
    }

    static int reservedSize()
    {
        return WindowedGuisConfig.hideTaskbar || WindowedGuisConfig.autoHideTaskbar || putAway ? 0 : size();
    }

    private static Area entryAt(int along) { return place(along, MARGIN, entrySize(), entrySize()); }
    private static Area toolArea(Tool tool) { return entryAt(MARGIN + tool.ordinal() * (entrySize() + GAP)); }
    private static int entriesStart() { return MARGIN + Tool.values().length * (entrySize() + GAP) + SECTION_GAP; }
    private static int arrowLength() { return Math.max(9, entrySize() / 2); }
    private static int forwardArrowStart() { return length() - trayLength - arrowLength() - GAP; }
    private static Area arrowArea(boolean forward)
    {
        return place(forwardArrowStart() - (forward ? 0 : arrowLength() + GAP), MARGIN, arrowLength(), entrySize());
    }

    private static Area gripArea()
    {
        return place(length() / 2 - GRIP_REACH, size() - INNER_EDGE, 2 * GRIP_REACH, INNER_EDGE);
    }

    private static Area handleArea()
    {
        return placeFixed((length() - HANDLE_LENGTH) / 2, -OFF_SCREEN, HANDLE_LENGTH, HANDLE_DEPTH + OFF_SCREEN);
    }

    private static Tool toolAt(double mx, double my)
    {
        for (Tool tool : Tool.values()) if (toolArea(tool).contains(mx, my)) return tool;
        return null;
    }

    private static TaskbarGroup groupAt(double mx, double my)
    {
        for (TaskbarGroup group : groups) if (group.isAt(mx, my)) return group;
        return null;
    }

    private static TaskbarGroup openGroup()
    {
        for (TaskbarGroup group : groups)
        {
            if (group.type == openType && group.area != null && group.windows.size() > 1) return group;
        }
        return null;
    }

    static int trayRoom()
    {
        return length() - entriesStart() - ENTRIES_KEPT * (entrySize() + GAP) - 2 * (arrowLength() + GAP);
    }

    static Area searchAnchor()
    {
        return isShown() ? toolArea(Tool.SEARCH) : null;
    }

    static Area beside(Area anchor, int width, int height, int gap)
    {
        int alongX = Mth.clamp(anchor.x(), 1, Math.max(1, screenWidth() - 1 - width));
        int alongY = Mth.clamp(anchor.y(), 1, Math.max(1, screenHeight() - 1 - height));
        Area bar = bar();
        return switch (side())
        {
            case TOP -> new Area(alongX, bar.bottom() + gap, width, height);
            case BOTTOM -> new Area(alongX, bar.y() - gap - height, width, height);
            case LEFT -> new Area(bar.right() + gap, alongY, width, height);
            case RIGHT -> new Area(bar.x() - gap - width, alongY, width, height);
        };
    }

    public static boolean wantsMouseAt(double mx, double my)
    {
        if (WindowedGuisConfig.hideTaskbar) return false;
        if (resizing) return true;
        if (!isShown()) return handleArea().contains(mx, my);
        if (gripArea().grown(2).contains(mx, my)) return true;
        if (bar().contains(mx, my)) return !isOverTray(mx, my);
        TaskbarGroup open = openGroup();
        return open != null && TaskbarList.reach(open).contains(mx, my);
    }

    private static boolean isOverTray(double mx, double my)
    {
        return place(length() - trayLength, 0, trayLength, size()).contains(mx, my);
    }

    static void update(int mouseX, int mouseY, boolean needed)
    {
        long now = Util.getMillis();
        float step = Math.min(1f, (now - lastFrameMs) / SLIDE_MS);
        lastFrameMs = now;
        if (groups.isEmpty()) putAway = false;
        if (!WindowedGuisConfig.autoHideTaskbar)
        {
            shown = putAway ? 0f : 1f;
            return;
        }
        boolean near = depthOf(mouseX, mouseY) < REVEAL_DEPTH || shown > 0f && depthOf(mouseX, mouseY) < size();
        if (needed || resizing || near || shown > 0f && wantsMouseAt(mouseX, mouseY)) lastWantedMs = now;
        boolean wanted = !putAway && now - lastWantedMs < HIDE_DELAY_MS;
        shown = Mth.clamp(shown + (wanted ? step : -step), 0f, 1f);
    }

    static void forgetWindows()
    {
        groups = List.of();
        openType = null;
    }

    static void renderBackground(GuiGraphics gg)
    {
        if (!isShown()) return;
        Sprite.TASKBAR.draw(gg, place(-OFF_SCREEN, -OFF_SCREEN, length() + 2 * OFF_SCREEN, size() + OFF_SCREEN));
    }

    public static void render(GuiGraphics gg, int mouseX, int mouseY, Window focused)
    {
        groups = WindowedGuisConfig.hideTaskbar ? List.of() : TaskbarGroup.current();
        if (WindowedGuisConfig.hideTaskbar) return;
        if (!isShown())
        {
            openType = null;
            renderHandle(gg, mouseX, mouseY);
            return;
        }

        layoutEntries();
        updateOpenGroup(mouseX, mouseY);
        for (Tool tool : Tool.values()) renderTool(gg, tool, mouseX, mouseY);
        for (TaskbarGroup group : groups)
        {
            if (group.area != null) renderEntry(gg, group, focused, mouseX, mouseY);
        }
        if (overflowing)
        {
            renderArrow(gg, false, scroll > 0, mouseX, mouseY);
            renderArrow(gg, true, scroll < maxScroll, mouseX, mouseY);
        }
        renderGrip(gg, gripArea(), resizing || gripArea().grown(2).contains(mouseX, mouseY));
        TaskbarGroup open = openGroup();
        if (open != null) TaskbarList.render(gg, open, mouseX, mouseY);
    }

    private static void layoutEntries()
    {
        int stride = entrySize() + GAP;
        int available = length() - trayLength - entriesStart() - GAP;
        overflowing = groups.size() > Math.max(1, available / stride);
        if (overflowing) available -= 2 * (arrowLength() + GAP);
        int visible = Math.min(groups.size(), Math.max(1, available / stride));
        maxScroll = groups.size() - visible;
        scroll = Mth.clamp(scroll, 0, maxScroll);
        for (int i = 0; i < visible; i++) groups.get(scroll + i).area = entryAt(entriesStart() + i * stride);
    }

    private static void updateOpenGroup(int mouseX, int mouseY)
    {
        TaskbarGroup hovered = groupAt(mouseX, mouseY);
        TaskbarGroup open = openGroup();
        if (hovered != null && hovered.windows.size() > 1) openType = hovered.type;
        else if (open == null || !TaskbarList.reach(open).contains(mouseX, mouseY)) openType = null;
    }

    private static void renderTool(GuiGraphics gg, Tool tool, int mouseX, int mouseY)
    {
        Area area = toolArea(tool);
        boolean lit = area.contains(mouseX, mouseY) || tool == Tool.SEARCH && WindowManager.isSearching();
        Sprite.BUTTON.draw(gg, area, lit ? 2 : 1);
        tool.icon.draw(gg, area.x() + 1, area.y() + 1, area.width() - 2, area.height() - 2, 0, 0, Sprite.NO_TINT);
    }

    private static void renderArrow(GuiGraphics gg, boolean forward, boolean enabled, int mouseX, int mouseY)
    {
        Area area = arrowArea(forward);
        Sprite.BUTTON.draw(gg, area, !enabled ? 0 : area.contains(mouseX, mouseY) ? 2 : 1);
        int column = (isVertical() ? 2 : 0) + (forward ? 1 : 0);
        Sprite.ARROWS.draw(gg, area.x() + (area.width() - Sprite.ARROWS.width) / 2,
            area.y() + (area.height() - Sprite.ARROWS.height) / 2, column, enabled ? 0 : 1);
    }

    private static void renderEntry(GuiGraphics gg, TaskbarGroup group, Window focused, int mouseX, int mouseY)
    {
        Area area = group.area;
        boolean hovered = area.contains(mouseX, mouseY);
        int state = group.contains(focused) ? 2 : hovered ? 1 : group.isMinimized() ? 3 : 0;
        Sprite.TASKBAR_ENTRY.draw(gg, area.x(), area.y(), area.width(), area.height(), 0, state, group.tint());
        group.windows.get(0).renderTaskbarIcon(gg, area.x() + 1, area.y() + 1, area.width() - 2);

        gg.pose().pushPose();
        gg.pose().translate(0f, 0f, ABOVE_ICONS);
        boolean closable = hovered && !Transfers.isHolding() && group.windows.size() == 1;
        ContainerStatus status = group.status();
        int badge = Math.round(Sprite.BADGES.width * Math.max(1f, textScale()));
        if (group.windows.stream().anyMatch(Window::hasMultipleTabs)) renderBadge(gg, area.x(), area.y(), badge, 0);
        if (closable)
        {
            Area close = closeArea(area);
            WindowButton.CLOSE.draw(gg, close.x(), close.y(), close.width(), close.contains(mouseX, mouseY));
        }
        if (group.windows.stream().anyMatch(Window::isGuarded)) renderBadge(gg, area.x(), area.bottom() - badge, badge, 3);
        if (!closable && status.done()) renderBadge(gg, area.right() - badge, area.y(), badge, 1);
        else if (!closable && status.full()) renderBadge(gg, area.right() - badge, area.y(), badge, 2);

        int bottom = area.bottom() - 1;
        if (status.isWorking())
        {
            int thickness = Math.round(Sprite.PROGRESS.height * Math.max(1f, textScale()));
            bottom -= thickness;
            Sprite.PROGRESS.draw(gg, new Area(area.x() + 1, bottom, area.width() - 2, thickness), 0);
            int filled = Math.round((area.width() - 2) * status.progress());
            if (filled > 0) Sprite.PROGRESS.draw(gg, new Area(area.x() + 1, bottom, filled, thickness), 1);
        }
        if (group.windows.size() > 1) renderCount(gg, group.windows.size(), area.right(), bottom + 1);
        gg.pose().popPose();
    }

    private static void renderBadge(GuiGraphics gg, int x, int y, int size, int column)
    {
        Sprite.BADGES.draw(gg, x, y, size, size, column, 0, Sprite.NO_TINT);
    }

    private static void renderCount(GuiGraphics gg, int count, int right, int bottom)
    {
        Font font = Minecraft.getInstance().font;
        String text = Integer.toString(count);
        float scale = textScale();
        gg.pose().pushPose();
        gg.pose().translate(right - font.width(text) * scale, bottom - (font.lineHeight - 1) * scale, 0f);
        gg.pose().scale(scale, scale, 1f);
        gg.drawString(font, text, 0, 0, GuiColors.COUNT.argb(), true);
        gg.pose().popPose();
    }

    private static Area closeArea(Area entry)
    {
        return new Area(entry.right() - buttonSize(), entry.y(), buttonSize(), buttonSize());
    }

    private static void renderGrip(GuiGraphics gg, Area area, boolean lit)
    {
        int middleX = area.x() + (area.width() - Sprite.GRIP.width) / 2;
        int middleY = area.y() + (area.height() - Sprite.GRIP.height) / 2;
        for (int i = 0; i < GRIP_DOTS; i++)
        {
            int offset = (i - GRIP_DOTS / 2) * GRIP_STEP;
            Sprite.GRIP.draw(gg, middleX + (isVertical() ? 0 : offset), middleY + (isVertical() ? offset : 0), 0, lit ? 1 : 0);
        }
    }

    private static void renderHandle(GuiGraphics gg, int mouseX, int mouseY)
    {
        boolean lit = resizing || handleArea().contains(mouseX, mouseY);
        Sprite.HANDLE.draw(gg, handleArea(), lit ? 1 : 0);
        renderGrip(gg, placeFixed((length() - HANDLE_LENGTH) / 2, 0, HANDLE_LENGTH, HANDLE_DEPTH - 2), lit);
    }

    static void renderTooltip(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!isShown() || resizing) return;
        Tool tool = toolAt(mouseX, mouseY);
        TaskbarGroup group = groupAt(mouseX, mouseY);
        if (tool == Tool.SEARCH && WindowManager.isSearching()) return;
        if (tool != null) renderTooltip(gg, tool.label(), toolArea(tool));
        else if (group != null && group.windows.size() == 1)
        {
            Component name = group.windows.get(0).label();
            renderTooltip(gg, Transfers.isHolding() ? new TranslatableComponent("windowedguis.taskbar.put_in", name) : name, group.area);
        }
    }

    private static void renderTooltip(GuiGraphics gg, Component text, Area anchor)
    {
        gg.renderTooltip(Minecraft.getInstance().font, List.of(text.getVisualOrderText()), (screen, x, y, width, height) ->
        {
            Area box = beside(anchor, width + 2 * TOOLTIP_BORDER, height + 2 * TOOLTIP_BORDER, 1);
            return new Point(box.x() + TOOLTIP_BORDER, box.y() + TOOLTIP_BORDER);
        }, anchor.x(), anchor.y());
    }

    public static boolean mouseClicked(double mx, double my, int button)
    {
        if (WindowedGuisConfig.hideTaskbar) return false;
        if (dropHeldItem(mx, my, button)) return true;
        if (button != 0) return false;
        if (!isShown())
        {
            if (!handleArea().contains(mx, my)) return false;
            beginResize(mx, my, 0);
            return true;
        }
        if (gripArea().grown(2).contains(mx, my))
        {
            beginResize(mx, my, size());
            return true;
        }
        Tool tool = toolAt(mx, my);
        if (tool != null) use(tool);
        else if (overflowing && arrowArea(false).contains(mx, my)) scroll--;
        else if (overflowing && arrowArea(true).contains(mx, my)) scroll++;
        else clickEntry(mx, my);
        return true;
    }

    static boolean dropHeldItem(double mx, double my, int button)
    {
        if (button > 1 || !Transfers.isHolding() || !wantsMouseAt(mx, my)) return false;
        Window window = windowAt(mx, my);
        if (window == null) return false;
        Transfers.drop(window, button);
        return true;
    }

    private static Window windowAt(double mx, double my)
    {
        TaskbarGroup group = groupAt(mx, my);
        if (group != null) return group.windows.size() == 1 ? group.windows.get(0) : null;
        TaskbarGroup open = openGroup();
        return open == null ? null : TaskbarList.windowAt(open, mx, my);
    }

    private static void use(Tool tool)
    {
        Minecraft mc = Minecraft.getInstance();
        switch (tool)
        {
            case SETTINGS -> mc.setScreen(new ConfigScreen(mc.screen));
            case SEARCH -> WindowManager.toggleSearch();
            case TIDY -> WindowManager.tidy();
            case DEPOSIT -> Transfers.deposit();
            case RESTOCK -> Transfers.restock();
        }
    }

    private static void clickEntry(double mx, double my)
    {
        TaskbarGroup open = openGroup();
        TaskbarGroup clicked = groupAt(mx, my);
        if (clicked == null)
        {
            if (open != null && TaskbarList.mouseClicked(open, mx, my)) openType = null;
            return;
        }
        if (clicked.windows.size() > 1)
        {
            openType = clicked.type;
            return;
        }
        Window window = clicked.windows.get(0);
        if (closeArea(clicked.area).contains(mx, my)) window.close();
        else WindowManager.focusOrRestore(window);
    }

    private static void beginResize(double mx, double my, int from)
    {
        resizing = true;
        resizeStartDepth = depthOf(mx, my);
        resizeStartSize = from;
    }

    public static boolean mouseDragged(double mx, double my, int button)
    {
        if (!resizing || button != 0) return false;
        int wanted = (int) Math.round(resizeStartSize + depthOf(mx, my) - resizeStartDepth);
        putAway = wanted <= WindowedGuisConfig.MIN_TASKBAR_SIZE - HIDE_THRESHOLD;
        if (!putAway) WindowedGuisConfig.taskbarSize = Mth.clamp(wanted, WindowedGuisConfig.MIN_TASKBAR_SIZE, WindowedGuisConfig.MAX_TASKBAR_SIZE);
        return true;
    }

    public static boolean mouseReleased(double mx, double my, int button)
    {
        if (!resizing || button != 0) return false;
        resizing = false;
        if (Math.abs(depthOf(mx, my) - resizeStartDepth) < TAP_TOLERANCE) putAway = false;
        WindowedGuisConfig.save();
        return true;
    }
}
