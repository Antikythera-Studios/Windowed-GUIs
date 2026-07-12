package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Taskbar
{
    public static final int MIN_HEIGHT = 14;
    public static final int MAX_HEIGHT = 48;
    public static final int DEFAULT_HEIGHT = 22;

    public static int HEIGHT = DEFAULT_HEIGHT;
    public static final int ENTRY_GAP = 1;
    public static final int START_X = 2;

    public static final int DROPDOWN_W_BASE = 150;
    public static final int DROPDOWN_ROW_H_BASE = 16;
    public static final int DROPDOWN_PAD_BASE = 2;
    public static final int DROPDOWN_ROW_ICON_PAD_BASE = 1;

    public static final int PREVIEW_MAX_W = 220;
    public static final int PREVIEW_MAX_H = 160;
    public static final int PREVIEW_GAP = 4;

    public static final int HOVER_PAD = 6;

    public static final int GRIP_W = 16;
    public static final int GRIP_HIT_PAD = 4;
    public static final int GRIP_DOT = 2;
    public static final int GRIP_DOT_GAP = 3;

    public static final int HIDE_THRESHOLD = 6;
    public static final int HIDDEN_HANDLE_W = 20;
    public static final int HIDDEN_HANDLE_H = 4;
    public static final int HIDDEN_HANDLE_HIT_PAD = 4;
    public static final int TAP_DRAG_TOLERANCE = 3;

    public static final int OVF_ARROW_W = 12;
    public static final int OVF_GAP = 2;

    private static Class<?> openGroup = null;
    private static List<Group> lastGroups = new ArrayList<>();
    private static int hoveredRowInOpenGroup = -1;
    private static int scrollIndex = 0;
    private static boolean overflowing = false;

    private static boolean resizing = false;
    private static double resizeStartMouseY = 0;
    private static int resizeStartHeight = DEFAULT_HEIGHT;

    private static boolean hidden = false;

    private static int savedHeight = DEFAULT_HEIGHT;

    public static int entryWidth() { return HEIGHT; }
    public static int iconSize() { return Math.max(6, HEIGHT - 6); }
    public static float iconScale() { return iconSize() / 16f; }
    public static int iconPad() { return (HEIGHT - iconSize()) / 2; }
    public static int xBtnSize() { return Math.max(5, HEIGHT / 4 + 1); }
    public static float textScale() { return Math.max(0.5f, HEIGHT / (float) DEFAULT_HEIGHT); }

    public static int dropdownWidth() { return Math.round(DROPDOWN_W_BASE * textScale()); }
    public static int dropdownRowH() { return Math.round(DROPDOWN_ROW_H_BASE * textScale()); }
    public static int dropdownPad() { return Math.max(1, Math.round(DROPDOWN_PAD_BASE * textScale())); }
    public static int dropdownRowIconSize() { return Math.max(8, dropdownRowH() - 2); }
    public static float dropdownIconScale() { return dropdownRowIconSize() / 16f; }
    public static int dropdownRowIconPad() { return (dropdownRowH() - dropdownRowIconSize()) / 2; }

    private Taskbar() {}

    private static final class Group
    {
        final Class<?> type;
        final List<Window> windows = new ArrayList<>();
        int xOffset;
        Group(Class<?> type) { this.type = type; }
    }

    private static List<Group> computeGroups()
    {
        Map<Class<?>, Group> seen = new LinkedHashMap<>();
        for (Window w : WindowManager.getAllOpenWindows())
        {
            Class<?> c = w.getChild().getClass();
            seen.computeIfAbsent(c, Group::new).windows.add(w);
        }
        return new ArrayList<>(seen.values());
    }

    private static Group groupAt(double mx, double my, List<Group> groups)
    {
        if (my < 0 || my >= HEIGHT) return null;
        for (Group g : groups)
        {
            if (mx >= g.xOffset && mx < g.xOffset + entryWidth()) return g;
        }
        return null;
    }

    private static Group findGroupByType(List<Group> groups, Class<?> type)
    {
        if (type == null) return null;
        for (Group g : groups) if (g.type == type) return g;
        return null;
    }

    private static int dropdownX(Group g)
    {
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int x = g.xOffset;
        if (x + dropdownWidth() > sw - 2) x = sw - 2 - dropdownWidth();
        if (x < 0) x = 0;
        return x;
    }

    private static int dropdownY() { return HEIGHT + 1; }

    private static int dropdownH(Group g)
    {
        return dropdownPad() * 2 + g.windows.size() * dropdownRowH();
    }

    private static int rowIndexAt(Group g, double mx, double my)
    {
        int dx = dropdownX(g);
        int dy = dropdownY();
        if (mx < dx || mx >= dx + dropdownWidth()) return -1;
        int rowTop = dy + dropdownPad();
        int rowBot = rowTop + g.windows.size() * dropdownRowH();
        if (my < rowTop || my >= rowBot) return -1;
        return (int) ((my - rowTop) / dropdownRowH());
    }

    public static boolean wantsMouseAt(double mx, double my)
    {

        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideTaskbar) return false;
        if (resizing) return true;
        if (hidden) return hitHiddenHandle(mx, my);
        if (my < HEIGHT) return true;
        if (hitGrip(mx, my)) return true;
        if (openGroup == null) return false;
        Group g = findGroupByType(lastGroups, openGroup);
        if (g == null) return false;
        int dx = dropdownX(g);
        int dy = dropdownY();
        int dh = dropdownH(g);
        return mx >= dx - HOVER_PAD && mx < dx + dropdownWidth() + HOVER_PAD
            && my >= HEIGHT && my < dy + dh + HOVER_PAD;
    }

    public static boolean isMouseInTaskbar(double mouseY)
    {
        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideTaskbar) return false;
        return !hidden && mouseY < HEIGHT;
    }

    public static boolean isHidden() { return hidden; }

    public static void render(PoseStack ps, int mouseX, int mouseY, float partial)
    {

        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideTaskbar)
        {
            lastGroups = new ArrayList<>();
            openGroup = null;
            hidden = false;
            return;
        }

        List<Group> groups = computeGroups();
        lastGroups = groups;
        if (groups.isEmpty())
        {
            openGroup = null;

            hidden = false;
            return;
        }

        if (hidden)
        {
            renderHiddenHandle(ps, mouseX, mouseY);
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        int screenW = mc.getWindow().getGuiScaledWidth();

        GuiComponent.fill(ps, 0, 0, screenW, HEIGHT, 0xC0202020);
        GuiComponent.fill(ps, 0, HEIGHT, screenW, HEIGHT + 1, 0xFF606060);

        int gearW = HEIGHT;
        int rightReserve = gearW + OVF_GAP;
        int entryStride = entryWidth() + ENTRY_GAP;
        int availFull = screenW - START_X - rightReserve;
        int fitNoArrows = Math.max(1, availFull / entryStride);
        overflowing = groups.size() > fitNoArrows;
        int availForEntries = overflowing
            ? availFull - (2 * OVF_ARROW_W + OVF_GAP)
            : availFull;
        int fitCount = Math.max(1, availForEntries / entryStride);
        int visibleCount = Math.min(groups.size(), fitCount);
        int maxScroll = Math.max(0, groups.size() - visibleCount);
        if (scrollIndex > maxScroll) scrollIndex = maxScroll;
        if (scrollIndex < 0) scrollIndex = 0;

        for (Group g : groups) g.xOffset = Integer.MIN_VALUE / 2;
        int xOffset = START_X;
        for (int i = 0; i < visibleCount; i++)
        {
            Group g = groups.get(scrollIndex + i);
            g.xOffset = xOffset;
            xOffset += entryStride;
        }

        Group entryHover = groupAt(mouseX, mouseY, groups);
        Group keptOpen = findGroupByType(groups, openGroup);
        boolean stillOverOpen = keptOpen != null
            && (entryHover == keptOpen
                || (mouseX >= dropdownX(keptOpen) - HOVER_PAD
                    && mouseX < dropdownX(keptOpen) + dropdownWidth() + HOVER_PAD
                    && mouseY >= HEIGHT
                    && mouseY < dropdownY() + dropdownH(keptOpen) + HOVER_PAD));
        if (entryHover != null && entryHover.windows.size() > 1)
        {
            openGroup = entryHover.type;
        }
        else if (!stillOverOpen)
        {
            openGroup = null;
        }

        for (int i = 0; i < visibleCount; i++)
        {
            renderEntry(ps, groups.get(scrollIndex + i), mouseX, mouseY);
        }

        renderRightChrome(ps, mouseX, mouseY, screenW);

        if (openGroup != null)
        {
            Group g = findGroupByType(groups, openGroup);
            if (g != null && g.windows.size() > 1) renderDropdown(ps, g, mouseX, mouseY);
            else openGroup = null;
        }
        else
        {
            hoveredRowInOpenGroup = -1;
        }

        renderGrip(ps, mouseX, mouseY);

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void renderEntry(PoseStack ps, Group g, int mouseX, int mouseY)
    {
        boolean inEntry = inEntryRect(g.xOffset, mouseX, mouseY);
        boolean allMinimized = true;
        for (Window w : g.windows) if (!w.isMinimized()) { allMinimized = false; break; }

        int bg;
        if (allMinimized) bg = inEntry ? 0x90606080 : 0x60303040;
        else              bg = inEntry ? 0x80FFFFFF : 0x40000000;
        GuiComponent.fill(ps, g.xOffset, 1, g.xOffset + entryWidth(), HEIGHT - 1, bg);

        g.windows.get(0).renderTaskbarIcon(ps, g.xOffset + iconPad(), iconPad(), iconSize());

        boolean anyStacked = false;
        for (Window ww : g.windows) if (ww.hasMultipleTabs()) { anyStacked = true; break; }
        if (anyStacked)
        {
            int cx = g.xOffset + entryWidth() / 2;
            int cy = HEIGHT / 2;

            ps.pushPose();
            ps.translate(0.0, 0.0, 250.0);
            GuiComponent.fill(ps, cx - 2, cy, cx + 3, cy + 1, 0xFF000000);
            GuiComponent.fill(ps, cx, cy - 2, cx + 1, cy + 3, 0xFF000000);
            GuiComponent.fill(ps, cx - 1, cy, cx + 2, cy + 1, 0xFFFFFFFF);
            GuiComponent.fill(ps, cx, cy - 1, cx + 1, cy + 2, 0xFFFFFFFF);
            ps.popPose();
        }

        if (g.windows.size() > 1)
        {
            String n = Integer.toString(g.windows.size());
            Font font = Minecraft.getInstance().font;
            float s = textScale();
            float tw = font.width(n) * s;
            float th = font.lineHeight * s;
            float bx = g.xOffset + entryWidth() - tw - 2;
            float by = HEIGHT - th;

            ps.pushPose();
            ps.translate(bx, by, 200.0);
            ps.scale(s, s, 1.0f);
            font.drawShadow(ps, n, 0, 0, 0xFFFFFF55);
            ps.popPose();
        }

        if (inEntry && g.windows.size() == 1)
        {
            int xx = xBtnX(g.xOffset);
            int xy = xBtnY();
            int bs = xBtnSize();
            boolean xHover = mouseX >= xx && mouseX < xx + bs
                          && mouseY >= xy && mouseY < xy + bs;
            WindowIcons.draw(ps, WindowIcons.CLOSE, xx, xy, bs, bs, xHover);
        }
    }

    private static void renderDropdown(PoseStack ps, Group g, int mouseX, int mouseY)
    {
        int dx = dropdownX(g);
        int dy = dropdownY();
        int dh = dropdownH(g);

        GuiComponent.fill(ps, dx - 1, dy - 1, dx + dropdownWidth() + 1, dy + dh + 1, 0xFF606060);
        GuiComponent.fill(ps, dx, dy, dx + dropdownWidth(), dy + dh, 0xF0181818);

        int hovered = rowIndexAt(g, mouseX, mouseY);
        hoveredRowInOpenGroup = hovered;

        Font font = Minecraft.getInstance().font;
        float ts = textScale();
        int iconSz = dropdownRowIconSize();
        int iconPd = dropdownRowIconPad();
        for (int i = 0; i < g.windows.size(); i++)
        {
            Window w = g.windows.get(i);
            int rowY = dy + dropdownPad() + i * dropdownRowH();
            boolean hov = (i == hovered);
            if (hov) GuiComponent.fill(ps, dx, rowY, dx + dropdownWidth(), rowY + dropdownRowH(), 0xFF3F5F8F);

            w.renderTaskbarIcon(ps, dx + iconPd, rowY + iconPd, iconSz);

            String label = windowLabel(w);
            int textX = dx + iconPd + iconSz + Math.max(3, Math.round(3 * ts));
            int textMax = dx + dropdownWidth() - xBtnSize() - Math.max(4, Math.round(6 * ts));
            float maxLabelW = (textMax - textX) / ts;
            label = truncate(font, label, (int) Math.floor(maxLabelW));
            int color = w.isMinimized() ? 0xFFA0A0A0 : 0xFFFFFFFF;
            float labelY = rowY + (dropdownRowH() - font.lineHeight * ts) / 2f;
            ps.pushPose();
            ps.translate(textX, labelY, 0.0);
            ps.scale(ts, ts, 1.0f);
            font.draw(ps, label, 0, 0, color);
            ps.popPose();

            int bs = xBtnSize();
            int xx = dx + dropdownWidth() - bs - Math.max(2, Math.round(3 * ts));
            int xy = rowY + (dropdownRowH() - bs) / 2;
            boolean xHover = hov
                && mouseX >= xx && mouseX < xx + bs
                && mouseY >= xy && mouseY < xy + bs;
            WindowIcons.draw(ps, WindowIcons.CLOSE, xx, xy, bs, bs, xHover);
        }

        if (hovered >= 0 && hovered < g.windows.size())
        {
            renderPreview(ps, g, hovered);
        }
    }

    private static String windowLabel(Window w)
    {
        AbstractContainerScreen<?> child = w.getChild();
        String t = child.getTitle() != null ? child.getTitle().getString() : null;
        if (t == null || t.isEmpty()) t = child.getClass().getSimpleName();
        Object key = w.getStateKey();
        if (key instanceof net.minecraft.core.BlockPos pos)
        {
            t = t + " @ " + pos.getX() + "," + pos.getY() + "," + pos.getZ();
        }
        return t;
    }

    private static String truncate(Font font, String s, int maxWidth)
    {
        if (maxWidth <= 0) return "";
        if (font.width(s) <= maxWidth) return s;
        String ell = "...";
        int ellW = font.width(ell);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++)
        {
            sb.append(s.charAt(i));
            if (font.width(sb.toString()) + ellW > maxWidth)
            {
                sb.deleteCharAt(sb.length() - 1);
                break;
            }
        }
        sb.append(ell);
        return sb.toString();
    }

    private static void renderPreview(PoseStack ps, Group g, int rowIndex)
    {
        Window w = g.windows.get(rowIndex);
        AbstractContainerScreen<?> child = w.getChild();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) child;
        int natW = acc.windowedguis$getImageWidth();
        int natH = acc.windowedguis$getImageHeight();
        if (natW <= 0 || natH <= 0) return;

        float s = Math.min((float) PREVIEW_MAX_W / natW, (float) PREVIEW_MAX_H / natH);
        if (s > 1.0f) s = 1.0f;
        int actualW = Math.round(natW * s);
        int actualH = Math.round(natH * s);

        Minecraft mc = Minecraft.getInstance();
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        int dx = dropdownX(g);
        int rowY = dropdownY() + dropdownPad() + rowIndex * dropdownRowH();

        int px = dx + dropdownWidth() + PREVIEW_GAP;
        if (px + actualW > screenW - 2)
        {
            px = dx - PREVIEW_GAP - actualW;
        }
        if (px < 2) px = 2;
        int py = rowY;
        if (py + actualH > screenH - 2) py = screenH - 2 - actualH;
        if (py < HEIGHT + 1) py = HEIGHT + 1;

        GuiComponent.fill(ps, px - 1, py - 1, px + actualW + 1, py + actualH + 1, 0xFFAAAAAA);
        GuiComponent.fill(ps, px, py, px + actualW, py + actualH, 0xFF101010);

        com.mojang.blaze3d.systems.RenderSystem.clear(
            org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(px, py, 0.0);
        modelView.scale(s, s, 1.0f);
        RenderSystem.applyModelViewMatrix();

        WindowManager.beginRender();
        try
        {

            child.render(ps, -1, -1, 0f);
        }
        catch (Throwable ignored) {}
        finally
        {
            WindowManager.endRender();
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }

    private static int xBtnX(int xOffset) { return xOffset + entryWidth() - xBtnSize() - 1; }
    private static int xBtnY() { return 1; }

    private static int gripX()
    {
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        return sw / 2 - GRIP_W / 2;
    }

    private static int gripY() { return HEIGHT - 3; }

    private static boolean hitGrip(double mx, double my)
    {
        int gx = gripX();
        int gy = gripY();
        return mx >= gx - GRIP_HIT_PAD
            && mx < gx + GRIP_W + GRIP_HIT_PAD
            && my >= gy - GRIP_HIT_PAD
            && my < HEIGHT + GRIP_HIT_PAD;
    }

    private static void renderGrip(PoseStack ps, int mouseX, int mouseY)
    {
        int gx = gripX();
        int gy = gripY();
        boolean hot = resizing || hitGrip(mouseX, mouseY);
        int color = hot ? 0xFFFFFFFF : 0xFFA0A0A0;
        int dotCount = 3;
        int totalDotsW = dotCount * GRIP_DOT + (dotCount - 1) * GRIP_DOT_GAP;
        int startX = gx + (GRIP_W - totalDotsW) / 2;
        for (int i = 0; i < dotCount; i++)
        {
            int dx = startX + i * (GRIP_DOT + GRIP_DOT_GAP);
            GuiComponent.fill(ps, dx, gy, dx + GRIP_DOT, gy + GRIP_DOT, color);
        }
    }

    private static int gearW() { return HEIGHT; }
    private static int gearX()
    {
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        return sw - gearW() - OVF_GAP;
    }
    private static int leftArrowX() { return gearX() - OVF_ARROW_W - OVF_GAP; }
    private static int rightArrowX() { return gearX() - OVF_ARROW_W; }

    public static boolean hitGear(double mx, double my)
    {
        int gx = gearX();
        return my >= 0 && my < HEIGHT && mx >= gx && mx < gx + gearW();
    }
    public static boolean hitLeftArrow(double mx, double my)
    {
        if (!overflowing) return false;
        int ax = leftArrowX();
        return my >= 0 && my < HEIGHT && mx >= ax && mx < ax + OVF_ARROW_W;
    }
    public static boolean hitRightArrow(double mx, double my)
    {
        if (!overflowing) return false;
        int ax = rightArrowX();
        return my >= 0 && my < HEIGHT && mx >= ax && mx < ax + OVF_ARROW_W;
    }

    private static void renderRightChrome(PoseStack ps, int mouseX, int mouseY, int screenW)
    {
        Font font = Minecraft.getInstance().font;
        if (overflowing)
        {
            renderArrowButton(ps, leftArrowX(),  "<", mouseX, mouseY, scrollIndex > 0, font);
            renderArrowButton(ps, rightArrowX(), ">", mouseX, mouseY,
                              scrollIndex < lastGroups.size() - visibleCountForLayout(screenW), font);
        }
        renderGearButton(ps, gearX(), mouseX, mouseY);
    }

    private static int visibleCountForLayout(int screenW)
    {
        int gearW = HEIGHT;
        int rightReserve = gearW + OVF_GAP;
        int entryStride = entryWidth() + ENTRY_GAP;
        int availForEntries = screenW - START_X - rightReserve
            - (overflowing ? (2 * OVF_ARROW_W + OVF_GAP) : 0);
        int fit = Math.max(1, availForEntries / entryStride);
        return Math.min(lastGroups.size(), fit);
    }

    private static void renderArrowButton(PoseStack ps, int x, String glyph,
                                          int mouseX, int mouseY, boolean enabled, Font font)
    {
        boolean hot = enabled && mouseX >= x && mouseX < x + OVF_ARROW_W
                              && mouseY >= 0 && mouseY < HEIGHT;
        GuiComponent.fill(ps, x, 1, x + OVF_ARROW_W, HEIGHT - 1,
            hot ? 0xFF505060 : 0xFF252530);
        int color = enabled ? 0xFFFFFFFF : 0xFF606068;
        font.drawShadow(ps, glyph,
            x + (OVF_ARROW_W - font.width(glyph)) / 2f,
            (HEIGHT - font.lineHeight) / 2f, color);
    }

    private static void renderGearButton(PoseStack ps, int x, int mouseX, int mouseY)
    {
        boolean hot = hitGear(mouseX, mouseY);
        int bg = hot ? 0x80FFFFFF : 0x40000000;
        GuiComponent.fill(ps, x, 1, x + gearW(), HEIGHT - 1, bg);
        int iconSize = Math.max(8, Math.min(HEIGHT - 4, gearW() - 4));
        int ix = x + (gearW() - iconSize) / 2;
        int iy = (HEIGHT - iconSize) / 2;
        WindowIcons.drawGear(ps, ix, iy, iconSize, hot);
    }

    private static int hiddenHandleX()
    {
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        return sw / 2 - HIDDEN_HANDLE_W / 2;
    }
    private static int hiddenHandleY() { return 0; }

    private static boolean hitHiddenHandle(double mx, double my)
    {
        int hx = hiddenHandleX();
        int hy = hiddenHandleY();
        return mx >= hx - HIDDEN_HANDLE_HIT_PAD
            && mx < hx + HIDDEN_HANDLE_W + HIDDEN_HANDLE_HIT_PAD
            && my >= hy
            && my < hy + HIDDEN_HANDLE_H + HIDDEN_HANDLE_HIT_PAD;
    }

    private static void renderHiddenHandle(PoseStack ps, int mouseX, int mouseY)
    {
        int hx = hiddenHandleX();
        int hy = hiddenHandleY();
        boolean hot = resizing || hitHiddenHandle(mouseX, mouseY);

        GuiComponent.fill(ps, hx, hy, hx + HIDDEN_HANDLE_W, hy + HIDDEN_HANDLE_H,
            hot ? 0xD0606060 : 0xB0303030);
        GuiComponent.fill(ps, hx, hy + HIDDEN_HANDLE_H,
            hx + HIDDEN_HANDLE_W, hy + HIDDEN_HANDLE_H + 1, 0xFF707070);

        int color = hot ? 0xFFFFFFFF : 0xFFA0A0A0;
        int dotCount = 3;
        int totalDotsW = dotCount * GRIP_DOT + (dotCount - 1) * GRIP_DOT_GAP;
        int startX = hx + (HIDDEN_HANDLE_W - totalDotsW) / 2;
        int dotY = hy + (HIDDEN_HANDLE_H - GRIP_DOT) / 2;
        for (int i = 0; i < dotCount; i++)
        {
            int dx = startX + i * (GRIP_DOT + GRIP_DOT_GAP);
            GuiComponent.fill(ps, dx, dotY, dx + GRIP_DOT, dotY + GRIP_DOT, color);
        }
    }

    public static boolean mouseDragged(double mx, double my, int button, double dx, double dy)
    {
        if (!resizing || button != 0) return false;
        int newH = (int) Math.round(resizeStartHeight + (my - resizeStartMouseY));
        if (newH > MAX_HEIGHT) newH = MAX_HEIGHT;

        if (newH >= MIN_HEIGHT)
        {
            if (hidden) hidden = false;
            HEIGHT = newH;
        }
        else if (newH <= MIN_HEIGHT - HIDE_THRESHOLD)
        {
            if (!hidden)
            {

                savedHeight = Math.max(MIN_HEIGHT, resizeStartHeight);
                hidden = true;
            }
        }
        else if (!hidden)
        {
            HEIGHT = MIN_HEIGHT;
        }
        return true;
    }

    public static boolean mouseReleased(double mx, double my, int button)
    {
        if (!resizing) return false;
        if (button == 0)
        {
            boolean tap = Math.abs(my - resizeStartMouseY) < TAP_DRAG_TOLERANCE;
            if (tap && hidden)
            {
                hidden = false;
                HEIGHT = Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, savedHeight));
            }
            resizing = false;
            return true;
        }
        return false;
    }

    public static boolean isResizing() { return resizing; }

    private static boolean inEntryRect(int xOffset, double mouseX, double mouseY)
    {
        return mouseX >= xOffset && mouseX < xOffset + entryWidth()
            && mouseY >= 0 && mouseY < HEIGHT;
    }

    public static boolean mouseClicked(double mx, double my, int button)
    {
        if (button != 0) return false;
        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideTaskbar) return false;

        if (hidden)
        {
            if (hitHiddenHandle(mx, my))
            {
                resizing = true;
                resizeStartMouseY = my;
                resizeStartHeight = 0;
                return true;
            }
            return false;
        }

        if (hitGrip(mx, my))
        {
            resizing = true;
            resizeStartMouseY = my;
            resizeStartHeight = HEIGHT;
            return true;
        }

        if (hitGear(mx, my))
        {
            Minecraft.getInstance().setScreen(
                new ConfigScreen(Minecraft.getInstance().screen));
            return true;
        }
        if (hitLeftArrow(mx, my))
        {
            if (scrollIndex > 0) scrollIndex--;
            return true;
        }
        if (hitRightArrow(mx, my))
        {
            scrollIndex++;
            return true;
        }

        List<Group> groups = lastGroups;
        if (groups.isEmpty()) return false;

        if (openGroup != null)
        {
            Group g = findGroupByType(groups, openGroup);
            if (g != null)
            {
                int row = rowIndexAt(g, mx, my);
                if (row >= 0 && row < g.windows.size())
                {
                    Window w = g.windows.get(row);
                    int bs = xBtnSize();
                    float ts = textScale();
                    int xx = dropdownX(g) + dropdownWidth() - bs - Math.max(2, Math.round(3 * ts));
                    int xy = dropdownY() + dropdownPad() + row * dropdownRowH()
                            + (dropdownRowH() - bs) / 2;
                    if (mx >= xx && mx < xx + bs && my >= xy && my < xy + bs)
                    {
                        w.close();
                    }
                    else
                    {
                        WindowManager.focusOrRestore(w);
                        openGroup = null;
                    }
                    return true;
                }
            }
        }

        if (my >= HEIGHT) return false;

        for (Group g : groups)
        {
            if (!inEntryRect(g.xOffset, mx, my)) continue;

            if (g.windows.size() == 1)
            {
                int xx = xBtnX(g.xOffset);
                int xy = xBtnY();
                if (mx >= xx && mx < xx + xBtnSize() && my >= xy && my < xy + xBtnSize())
                {
                    g.windows.get(0).close();
                }
                else
                {
                    WindowManager.focusOrRestore(g.windows.get(0));
                }
            }
            else
            {

                openGroup = (openGroup == g.type) ? null : g.type;
            }
            return true;
        }
        return true;
    }

    public static void renderTooltip(PoseStack ps, int mouseX, int mouseY)
    {
        if (mouseY >= HEIGHT) return;
        for (Group g : lastGroups)
        {
            if (!inEntryRect(g.xOffset, mouseX, mouseY)) continue;
            if (g.windows.size() != 1) return;
            String text = windowLabel(g.windows.get(0));
            Minecraft mc = Minecraft.getInstance();
            int width = mc.font.width(text) + 6;
            int boxX = mouseX + 8;
            int boxY = mouseY + 8;
            GuiComponent.fill(ps, boxX, boxY, boxX + width, boxY + 12, 0xE0000000);
            mc.font.draw(ps, text, boxX + 3, boxY + 2, 0xFFFFFFFF);
            return;
        }
    }
}
