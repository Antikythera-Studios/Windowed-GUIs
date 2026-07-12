package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class Window
{
    static final int BTN = 9;
    static final int BTN_MARGIN = 3;
    static final int BTN_GAP = 2;
    static final float MIN_SCALE = 0.5f;
    static final float MAX_SCALE = 3.0f;

    static final int TAB_STRIP_H = 14;
    static final int TAB_MIN_W = 22;
    static final int TAB_GAP = 1;
    static final int DETACH_THRESHOLD = 12;
    static final int TAB_ARROW_W = 10;

    public static int maxVisibleTabs() {
        return me.guivnf.mods.windowedguis.config.WindowedGuisConfig.maxVisibleTabs;
    }

    private static final int DD_W = 90;

    private static final int DD_H_BASE = 60;

    private static final int CHROME_LABEL_W = 26;
    private static final int CHROME_ARROW_W = 8;
    private static final int CHROME_ARROW_H = 11;
    private static final int DD_PAD = 4;
    private static final int DD_ROW_H = 13;
    private static final int DD_LABEL_W = 22;
    private static final int DD_VALUE_W = 22;

    private enum DragMode { NONE, MOVE, TAB_GRAB }

    private final List<Tab> tabs = new ArrayList<>();
    private int activeIndex = 0;

    private int x;
    private int y;
    private float scale = 1.0f;
    private boolean initialized;
    private boolean closed;

    private DragMode dragMode = DragMode.NONE;
    private double dragOffX;
    private double dragOffY;

    private int tabGrabIndex = -1;
    private double tabGrabStartMx;
    private double tabGrabStartMy;

    private boolean pinned;
    private boolean minimized;
    private boolean pendingMove;
    private boolean optionsMenuOpen;
    private int optionsMenuOffX;
    private int optionsMenuOffY;
    private boolean sliderDragging;
    private int tabScrollIndex;

    private int nubOffX = -3;
    private int nubOffY = 0;

    private int previewFramesUntilCapture = 4;

    public Window(AbstractContainerScreen<?> child)
    {
        this(child, null);
    }

    public Window(AbstractContainerScreen<?> child, Object stateKey)
    {
        this.tabs.add(new Tab(child, stateKey));
    }

    Window(Tab firstTab)
    {
        this.tabs.add(firstTab);
    }

    public void replaceActiveTab(AbstractContainerScreen<?> newChild, net.minecraft.client.Minecraft mc)
    {
        Tab old = activeTab();
        if (old == null) return;

        int oldId = -1;
        try
        {
            AbstractContainerMenu oldMenu = old.child.getMenu();
            if (oldMenu != null && oldMenu.containerId > 0
                && oldMenu != net.minecraft.client.Minecraft.getInstance().player.inventoryMenu)
            {
                oldId = oldMenu.containerId;
            }
        }
        catch (Throwable ignored) {}

        Tab fresh = new Tab(newChild, old.stateKey);
        tabs.set(activeIndex, fresh);
        try { fresh.initOnce(mc); }
        catch (Throwable ignored) {}

        if (oldId > 0)
        {
            try
            {
                me.guivnf.mods.windowedguis.net.WindowedGuisNet.sendDropTracked(oldId);
            }
            catch (Throwable ignored) {}
        }
    }

    public Tab activeTab()
    {
        if (tabs.isEmpty()) return null;
        if (activeIndex < 0 || activeIndex >= tabs.size()) activeIndex = tabs.size() - 1;
        return tabs.get(activeIndex);
    }
    public AbstractContainerScreen<?> getChild()
    {
        Tab t = activeTab();
        return t == null ? null : t.child;
    }
    public Object getStateKey()
    {
        Tab t = activeTab();
        return t == null ? null : t.stateKey;
    }
    public List<Tab> getTabs() { return tabs; }
    public int getActiveIndex() { return activeIndex; }
    public boolean hasMultipleTabs() { return tabs.size() > 1; }

    public boolean isCreativeWindow()
    {
        for (Tab t : tabs)
        {
            if (t.child instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
                return true;
        }
        return false;
    }

    private int naturalW() { return activeTab().naturalW; }
    private int naturalH() { return activeTab().naturalH - cropAmount(); }

    private static final int PLAYER_INV_SECTION_H = 83;

    private boolean cropsInventory()
    {
        if (!me.guivnf.mods.windowedguis.config.WindowedGuisConfig.hideInventoryInContainers)
            return false;
        AbstractContainerScreen<?> c = getChild();
        if (c instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) return false;
        if (c instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) return false;
        return true;
    }

    private int cropAmount()
    {
        if (!cropsInventory()) return 0;

        int raw = activeTab().naturalH;
        return Math.min(raw - 40, PLAYER_INV_SECTION_H);
    }

    private boolean windowedguis$enableContentScissor()
    {
        if (!cropsInventory()) return false;
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        int screenH = mc.getWindow().getHeight();
        int physX = (int) Math.floor(contentX() * guiScale);
        int physY = (int) Math.floor(screenH - (contentY() + contentH()) * guiScale);
        int physW = (int) Math.ceil(contentW() * guiScale);
        int physH = (int) Math.ceil(contentH() * guiScale);
        com.mojang.blaze3d.platform.GlStateManager._enableScissorTest();
        com.mojang.blaze3d.platform.GlStateManager._scissorBox(physX, physY, physW, physH);
        return true;
    }

    public void initialize(Minecraft mc)
    {
        for (Tab t : tabs) t.initOnce(mc);

        if (!initialized)
        {
            WindowManager.WindowState saved = WindowManager.getSavedState(activeTab().stateKey);
            if (saved != null)
            {
                x = saved.x;
                y = saved.y;
                scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, saved.scale));
                pinned = saved.pinned;
                nubOffX = saved.nubOffX;
                nubOffY = saved.nubOffY;
            }
            else
            {
                x = (mc.getWindow().getGuiScaledWidth() - outerWidth()) / 2;
                y = (mc.getWindow().getGuiScaledHeight() - outerHeight()) / 2;
            }
            clampToScreen(mc);
            initialized = true;
        }
    }

    public int contentW() { return Math.round(naturalW() * scale); }
    public int contentH() { return Math.round(naturalH() * scale); }
    public int outerWidth() { return contentW(); }
    public int outerHeight() { return contentH(); }
    public int contentX() { return x; }
    public int contentY() { return y; }

    private int extraHitTop()
    {
        int tabH = hasMultipleTabs() ? TAB_STRIP_H : 0;

        int nubExtTop = Math.max(0, -nNubY());

        Tab t = activeTab();
        int widgetExt = (t != null && t.extentTop > 0) ? t.extentTop : 0;
        int total = Math.max(nubExtTop, tabH + widgetExt);
        return Math.round(total * scale);
    }
    private int extraHitBottom()
    {

        int nubExtBottom = Math.max(0, (nNubY() + NUB_H) - naturalH());
        Tab t = activeTab();
        int widgetExt = (t != null && t.extentBottom > 0) ? t.extentBottom : 0;
        return Math.round(Math.max(nubExtBottom, widgetExt) * scale);
    }
    private int extraHitLeft()
    {

        Tab t = activeTab();
        int widgetExt = (t != null && t.extentLeft > 0) ? t.extentLeft : 0;
        int nubExtLeft = Math.max(0, -nNubX());
        return Math.round(Math.max(widgetExt, nubExtLeft) * scale);
    }
    private int extraHitRight()
    {

        Tab t = activeTab();
        int widgetExt = (t != null && t.extentRight > 0) ? t.extentRight : 0;
        int nubExtRight = Math.max(0, (nNubX() + NUB_W) - naturalW());
        return Math.round(Math.max(widgetExt, nubExtRight) * scale);
    }

    private static final int NUB_PAD = 3;
    private static final int NUB_W   = 3 * BTN + 2 * BTN_GAP + 2 * NUB_PAD;
    private static final int NUB_H   = BTN + 2 * NUB_PAD;

    private boolean chromeOnTabRow()
    {
        return hasMultipleTabs()
            && me.guivnf.mods.windowedguis.config.WindowedGuisConfig.chromeOnTabRow;
    }

    private int chromeAttachY()
    {
        return -(hasMultipleTabs() && !chromeOnTabRow() ? TAB_STRIP_H : 0);
    }

    private static final int TAB_STRIP_LEFT_PAD = 3;

    private static final int TAB_STRIP_RIGHT_PAD = 1;

    private int nTabStripLeftEdge() { return TAB_STRIP_LEFT_PAD; }

    private int nTabStripRightEdge()
    {
        return naturalW() - TAB_STRIP_RIGHT_PAD - (chromeOnTabRow() ? NUB_W + 2 : 0);
    }

    private int nNubX() { return naturalW() - NUB_W + nubOffX; }
    private int nNubY() { return chromeAttachY() - NUB_H + nubOffY; }

    private boolean nubMergesDown()
    {
        if (nNubY() + NUB_H != chromeAttachY()) return false;
        int nL = nNubX();
        int nR = nNubX() + NUB_W;

        return nL < naturalW() && nR > 0;
    }

    private int nOptionsBtnX() { return nNubX() + NUB_PAD; }
    private int nOptionsBtnY() { return nNubY() + NUB_PAD; }
    private int nMinBtnX()     { return nNubX() + NUB_PAD + (BTN + BTN_GAP); }
    private int nMinBtnY()     { return nNubY() + NUB_PAD; }
    private int nCloseBtnX()   { return nNubX() + NUB_PAD + 2 * (BTN + BTN_GAP); }
    private int nCloseBtnY()   { return nNubY() + NUB_PAD; }

    private int optionsBtnX() { return x + (int) Math.round(nOptionsBtnX() * scale); }
    private int optionsBtnY() { return y + (int) Math.round(nOptionsBtnY() * scale); }

    public boolean hitMinimizeBtn(double mx, double my)
    {
        if (!me.guivnf.mods.windowedguis.config.WindowedGuisConfig.showMinimizeBtn) return false;
        double mxX = x + nMinBtnX() * scale;
        double myY = y + nMinBtnY() * scale;
        double s = BTN * scale;
        return mx >= mxX && mx < mxX + s && my >= myY && my < myY + s;
    }

    public boolean isMinimized() { return minimized; }
    public void setMinimized(boolean v) { minimized = v; }

    public ItemStack getTaskbarIcon()
    {
        return activeTab().taskbarIcon();
    }

    public void renderTaskbarIcon(com.mojang.blaze3d.vertex.PoseStack ps, int x, int y, int size)
    {
        activeTab().renderIcon(ps, x, y, size);
    }

    public boolean hitCloseBtn(double mx, double my)
    {
        if (!me.guivnf.mods.windowedguis.config.WindowedGuisConfig.showCloseBtn) return false;
        double cx = x + nCloseBtnX() * scale;
        double cy = y + nCloseBtnY() * scale;
        double s = BTN * scale;
        return mx >= cx && mx < cx + s && my >= cy && my < cy + s;
    }

    public boolean hitOptionsBtn(double mx, double my)
    {
        if (!me.guivnf.mods.windowedguis.config.WindowedGuisConfig.showOptionsBtn) return false;
        double rx = x + nOptionsBtnX() * scale;
        double ry = y + nOptionsBtnY() * scale;
        double s = BTN * scale;
        return mx >= rx && mx < rx + s && my >= ry && my < ry + s;
    }

    private int ddX() { return x + optionsMenuOffX; }
    private int ddY() { return y + optionsMenuOffY; }

    private int ddSliderX() { return ddX() + DD_PAD + DD_LABEL_W; }
    private int ddSliderW() { return DD_W - 2 * DD_PAD - DD_LABEL_W - DD_VALUE_W; }
    private int ddSliderY() { return ddY() + DD_PAD + 5; }

    private int ddPinRowY() { return ddY() + DD_PAD + DD_ROW_H; }
    private int ddClearRowY() { return ddY() + DD_PAD + 2 * DD_ROW_H; }

    public boolean hitOptionsMenu(double mx, double my)
    {
        if (!optionsMenuOpen) return false;
        int dx = ddX(), dy = ddY();
        return mx >= dx && mx < dx + DD_W && my >= dy && my < dy + ddH();
    }
    private boolean hitDDSlider(double mx, double my)
    {
        if (!optionsMenuOpen) return false;
        int tx = ddSliderX(), tw = ddSliderW(), ty = ddSliderY();
        return mx >= tx - 2 && mx < tx + tw + 2 && my >= ty - 4 && my < ty + 6;
    }
    private boolean hitDDPin(double mx, double my)
    {
        if (!optionsMenuOpen) return false;
        int px = ddX() + DD_PAD;
        int py = ddPinRowY() + (DD_ROW_H - BTN) / 2;
        return mx >= px && mx < px + DD_W - 2 * DD_PAD
            && my >= py && my < py + BTN;
    }
    private boolean hitDDClear(double mx, double my)
    {
        if (!optionsMenuOpen) return false;
        int cx = ddX() + DD_PAD;
        int cy = ddClearRowY() + 1;
        return mx >= cx && mx < cx + DD_W - 2 * DD_PAD
            && my >= cy && my < cy + 10;
    }

    private boolean hasTrashRow()
    {
        return getChild() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen
            && me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat.isPresent();
    }

    private int ddH()
    {

        return DD_H_BASE + DD_ROW_H + (hasTrashRow() ? DD_ROW_H : 0);
    }

    private int ddChromeRowY(int i) { return ddY() + DD_PAD + (3 + i) * DD_ROW_H; }

    private int ddTabColorRowY() { return ddY() + DD_PAD + 4 * DD_ROW_H; }

    private int ddTrashRowY() { return ddY() + DD_PAD + 5 * DD_ROW_H; }

    private static final int[] TAB_TINT_PALETTE = {
        0xFFFFFFFF,
        0xFFFF6868,
        0xFFFFA040,
        0xFFFFE040,
        0xFF80E060,
        0xFF40C0E0,
        0xFF6580FF,
        0xFFC066E0
    };
    private static final int SWATCH_W      = 10;
    private static final int SWATCH_H      = 11;
    private static final int SWATCH_COUNT  = 8;

    private int ddTabColorSwatchX(int i)
    {
        int totalW = SWATCH_COUNT * SWATCH_W;
        int startX = ddX() + (DD_W - totalW) / 2;
        return startX + i * SWATCH_W;
    }

    private int hitDDTabColorSwatch(double mx, double my)
    {
        if (!optionsMenuOpen) return -1;
        int rowY = ddTabColorRowY();
        int top = rowY + (DD_ROW_H - SWATCH_H) / 2;
        int bot = top + SWATCH_H;
        if (my < top || my >= bot) return -1;
        for (int i = 0; i < SWATCH_COUNT; i++)
        {
            int sx = ddTabColorSwatchX(i);
            if (mx >= sx && mx < sx + SWATCH_W) return i;
        }
        return -1;
    }
    private int ddTrashArrowX(int a)
    {
        return ddX() + DD_PAD + CHROME_LABEL_W + a * CHROME_ARROW_W;
    }
    private int hitDDTrashArrow(double mx, double my)
    {
        if (!optionsMenuOpen || !hasTrashRow()) return -1;
        int rowY = ddTrashRowY();
        int top = rowY + (DD_ROW_H - CHROME_ARROW_H) / 2;
        int bot = top + CHROME_ARROW_H;
        if (my < top || my >= bot) return -1;
        for (int a = 0; a < 4; a++)
        {
            int ax = ddTrashArrowX(a);
            if (mx >= ax && mx < ax + CHROME_ARROW_W) return a;
        }
        return -1;
    }

    private int ddChromeArrowX(int a)
    {
        return ddX() + DD_PAD + CHROME_LABEL_W + a * CHROME_ARROW_W;
    }

    private int hitDDChromeArrow(double mx, double my, int rowIdx)
    {
        if (!optionsMenuOpen) return -1;
        int rowY = ddChromeRowY(rowIdx);
        int top = rowY + (DD_ROW_H - CHROME_ARROW_H) / 2;
        int bot = top + CHROME_ARROW_H;
        if (my < top || my >= bot) return -1;
        for (int a = 0; a < 4; a++)
        {
            int ax = ddChromeArrowX(a);
            if (mx >= ax && mx < ax + CHROME_ARROW_W) return a;
        }
        return -1;
    }

    private boolean tabsOverflow() { return tabs.size() > maxVisibleTabs(); }
    private int visibleTabCount() { return Math.min(tabs.size(), maxVisibleTabs()); }
    private int nReservedArrowW() { return tabsOverflow() ? 2 * TAB_ARROW_W : 0; }

    private void clampTabScroll()
    {
        int max = Math.max(0, tabs.size() - maxVisibleTabs());
        if (tabScrollIndex > max) tabScrollIndex = max;
        if (tabScrollIndex < 0) tabScrollIndex = 0;
    }

    private int nTabLeftArrowX() { return nTabStripRightEdge() - 2 * TAB_ARROW_W; }
    private int nTabRightArrowX() { return nTabStripRightEdge() - TAB_ARROW_W; }

    private boolean hitTabLeftArrow(double mx, double my)
    {
        if (!tabsOverflow()) return false;
        double ax = x + nTabLeftArrowX() * scale;
        double ay = y - TAB_STRIP_H * scale;
        return mx >= ax && mx < ax + TAB_ARROW_W * scale
            && my >= ay && my < ay + TAB_STRIP_H * scale;
    }
    private boolean hitTabRightArrow(double mx, double my)
    {
        if (!tabsOverflow()) return false;
        double ax = x + nTabRightArrowX() * scale;
        double ay = y - TAB_STRIP_H * scale;
        return mx >= ax && mx < ax + TAB_ARROW_W * scale
            && my >= ay && my < ay + TAB_STRIP_H * scale;
    }

    public boolean hitContent(double mx, double my)
    {
        return mx >= contentX() - extraHitLeft() && mx < contentX() + contentW() + extraHitRight()
            && my >= contentY() - extraHitTop() && my < contentY() + contentH() + extraHitBottom();
    }

    public boolean hitNaturalContent(double mx, double my)
    {
        return mx >= contentX() && mx < contentX() + contentW()
            && my >= contentY() && my < contentY() + contentH();
    }

    public boolean hitChrome(double mx, double my)
    {
        if (hitCloseBtn(mx, my) || hitOptionsBtn(mx, my) || hitMinimizeBtn(mx, my)) return true;
        if (optionsMenuOpen && hitOptionsMenu(mx, my)) return true;
        if (hasMultipleTabs())
        {
            if (hitTab(mx, my) >= 0) return true;
            if (hitTabLeftArrow(mx, my) || hitTabRightArrow(mx, my)) return true;
        }
        return false;
    }

    public boolean hitWindow(double mx, double my)
    {
        boolean base = mx >= x - extraHitLeft() && mx < x + outerWidth() + extraHitRight()
            && my >= y - extraHitTop() && my < y + outerHeight() + extraHitBottom();
        if (base) return true;

        if (hitOptionsMenu(mx, my)) return true;

        int near = NEAR_ZONE_PX;
        if (mx >= x - near && mx < x + outerWidth() + near
            && my >= y - near && my < y + outerHeight() + near)
        {
            return childWidgetUnderCursor(mx, my);
        }
        return false;
    }

    private static final int NEAR_ZONE_PX = 64;

    public boolean isActive()
    {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.containerMenu == getChild().getMenu();
    }

    private int tabStripY() { return y - Math.round(TAB_STRIP_H * scale); }

    private double nTabSpan()
    {
        int avail = nTabStripRightEdge() - nTabStripLeftEdge() - nReservedArrowW();
        return avail / (double) Math.max(1, visibleTabCount());
    }

    private int nTabStart(int v) { return nTabStripLeftEdge() + (int) Math.round(v * nTabSpan()); }

    private int nTabWidthAt(int v) { return nTabStart(v + 1) - nTabStart(v); }

    private int tabX(int i)
    {
        int viz = i - tabScrollIndex;
        if (viz < 0 || viz >= visibleTabCount()) return Integer.MIN_VALUE / 2;
        return x + (int) Math.round(nTabStart(viz) * scale);
    }

    private int tabWidthAt(int i)
    {
        int viz = i - tabScrollIndex;
        if (viz < 0 || viz >= visibleTabCount()) return 0;
        return Math.max(1, (int) Math.round(nTabWidthAt(viz) * scale));
    }

    public int hitTab(double mx, double my)
    {
        if (!hasMultipleTabs()) return -1;
        double sy = y - TAB_STRIP_H * scale;
        double sh = TAB_STRIP_H * scale;
        if (my < sy || my >= sy + sh) return -1;
        double xStart = x + nTabStripLeftEdge() * scale;
        double xEnd   = x + (nTabStripRightEdge() - nReservedArrowW()) * scale;
        if (mx < xStart || mx >= xEnd) return -1;
        clampTabScroll();
        int count = visibleTabCount();
        for (int v = 0; v < count; v++)
        {
            double tx0 = x + nTabStart(v) * scale;
            double tx1 = x + nTabStart(v + 1) * scale;
            if (mx >= tx0 && mx < tx1) return tabScrollIndex + v;
        }
        return -1;
    }

    private boolean wouldChildInteract(double mx, double my)
    {
        if (childWidgetUnderCursor(mx, my)) return true;

        return !getChild().getMenu().getCarried().isEmpty();
    }

    public boolean childWidgetUnderCursor(double mx, double my)
    {
        double cmx = (mx - contentX()) / scale;
        double cmy = (my - contentY()) / scale;
        AbstractContainerScreen<?> child = getChild();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) child;
        try
        {
            Slot s = acc.windowedguis$findSlot(cmx, cmy);
            if (s != null) return true;
        }
        catch (Throwable ignored) {}
        if (windowedguis$widgetUnderRecursive(child.children(), cmx, cmy, 0)) return true;
        return false;
    }

    private boolean windowedguis$widgetUnderRecursive(
        java.util.List<? extends GuiEventListener> listeners,
        double cmx, double cmy, int depth)
    {
        if (depth > 4 || listeners == null) return false;
        for (GuiEventListener listener : listeners)
        {
            try
            {
                if (listener.isMouseOver(cmx, cmy)) return true;
            }
            catch (Throwable ignored) {}
            if (listener instanceof net.minecraft.client.gui.components.events.ContainerEventHandler ceh
                && !(listener instanceof net.minecraft.client.gui.screens.Screen))
            {
                try
                {
                    if (windowedguis$widgetUnderRecursive(ceh.children(), cmx, cmy, depth + 1))
                        return true;
                }
                catch (Throwable ignored) {}
            }
        }
        return false;
    }

    public boolean isClosed()
    {
        return closed;
    }

    public void render(PoseStack ps, int mouseX, int mouseY, float partial)
    {
        if (!initialized || closed) return;

        Tab atRef = activeTab();
        if (atRef != null) atRef.recomputeExtents();

        boolean dimAsSource = WindowManager.isDragSource(this);
        boolean highlightAsTarget = WindowManager.isDragTarget(this);

        if (highlightAsTarget)
        {
            GuiComponent.fill(ps,
                x - extraHitLeft() - 2, y - extraHitTop() - 2,
                x + outerWidth() + extraHitRight() + 2, y + outerHeight() + extraHitBottom() + 2,
                0x6033CCFF);
        }

        if (hasMultipleTabs())
        {
            renderTabStrip(ps, mouseX, mouseY);
        }

        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(contentX(), contentY(), 0.0);
        modelView.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();

        int cmx = (int) Math.round((mouseX - contentX()) / scale);
        int cmy = (int) Math.round((mouseY - contentY()) / scale);

        if (dimAsSource) RenderSystem.setShaderColor(1f, 1f, 1f, 0.5f);

        WindowManager.beginRender();

        var trashTok = me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat
            .beforeChildRender(getChild());

        boolean usedScissor = windowedguis$enableContentScissor();
        try
        {

            getChild().render(ps, cmx, cmy, partial);
        }
        finally
        {
            if (usedScissor) com.mojang.blaze3d.platform.GlStateManager._disableScissorTest();
            me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat.afterChildRender(trashTok);
            WindowManager.endRender();
            if (dimAsSource) RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }

        if (previewFramesUntilCapture > 0 && --previewFramesUntilCapture == 0)
        {
            Tab at = activeTab();
            if (at != null && at.child != null)
            {
                me.guivnf.mods.windowedguis.config.PreviewSnapshot
                    .captureIfMissing(at.child.getClass(),
                        contentX(), contentY(), contentW(), contentH());
            }
        }

        renderChromeNub(ps, mouseX, mouseY);

        if (optionsMenuOpen)
        {
            renderOptionsMenu(ps, mouseX, mouseY);
        }
    }

    private void renderChromeNub(PoseStack ps, int mouseX, int mouseY)
    {
        int nx = nNubX();
        int ny = nNubY();
        int nw = NUB_W;
        int nh = NUB_H;
        boolean merge = nubMergesDown();

        boolean optionsHover = hitOptionsBtn(mouseX, mouseY) || optionsMenuOpen;
        boolean minHover     = hitMinimizeBtn(mouseX, mouseY);
        boolean closeHover   = hitCloseBtn(mouseX, mouseY);

        PoseStack chromeMv = RenderSystem.getModelViewStack();
        chromeMv.pushPose();
        chromeMv.translate(x, y, 0.0);
        chromeMv.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();

        if (!me.guivnf.mods.windowedguis.config.WindowedGuisConfig.transparentChromeBg)
        {
            com.mojang.blaze3d.systems.RenderSystem.setShader(
                net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, WindowIcons.CHROME_NUB);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            float v = merge ? WindowIcons.CHROME_NUB_MERGED_V : WindowIcons.CHROME_NUB_FLOATING_V;
            GuiComponent.blit(ps, nx, ny, nw, nh,
                0f, v,
                WindowIcons.CHROME_NUB_W, WindowIcons.CHROME_NUB_H,
                WindowIcons.CHROME_NUB_TEX_W, WindowIcons.CHROME_NUB_TEX_H);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }

        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.showOptionsBtn)
        {
            WindowIcons.draw(ps, WindowIcons.OPTIONS,
                nOptionsBtnX(), nOptionsBtnY(), BTN, BTN, optionsHover);
        }
        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.showMinimizeBtn)
        {
            WindowIcons.draw(ps, WindowIcons.MINIMIZE,
                nMinBtnX(), nMinBtnY(), BTN, BTN, minHover);
        }
        if (me.guivnf.mods.windowedguis.config.WindowedGuisConfig.showCloseBtn)
        {
            WindowIcons.draw(ps, WindowIcons.CLOSE,
                nCloseBtnX(), nCloseBtnY(), BTN, BTN, closeHover);
        }

        chromeMv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private void renderOptionsMenu(PoseStack ps, int mouseX, int mouseY)
    {

        ps.pushPose();
        ps.translate(0.0, 0.0, 400.0);
        try
        {
            windowedguis$renderOptionsMenuBody(ps, mouseX, mouseY);
        }
        finally
        {
            ps.popPose();
        }
    }

    private void windowedguis$renderOptionsMenuBody(PoseStack ps, int mouseX, int mouseY)
    {
        int dx = ddX(), dy = ddY();

        GuiComponent.fill(ps, dx, dy, dx + DD_W, dy + ddH(), 0xE8202028);
        GuiComponent.fill(ps, dx, dy, dx + DD_W, dy + 1, 0xFF707080);

        Font font = Minecraft.getInstance().font;

        int sry = dy + DD_PAD;
        font.draw(ps, "Size", dx + DD_PAD, sry + 3, 0xFFCCCCCC);
        int tx = ddSliderX();
        int tw = ddSliderW();
        int ty = ddSliderY();
        GuiComponent.fill(ps, tx, ty, tx + tw, ty + 2, 0xFF555560);

        int midX = tx + (tw - 1) / 2;
        GuiComponent.fill(ps, midX, ty - 2, midX + 1, ty + 4, 0xFF888896);
        float t = scaleToSliderT(scale);
        int thumbX = tx + Math.round(t * (tw - 4));
        boolean sliderHover = hitDDSlider(mouseX, mouseY) || sliderDragging;
        int thumbColor = sliderHover ? 0xFFFFFFFF : 0xFFE0E0E8;
        GuiComponent.fill(ps, thumbX, ty - 2, thumbX + 4, ty + 5, thumbColor);
        String vs = String.format("%.1fx", scale);
        font.draw(ps, vs,
            dx + DD_W - DD_PAD - font.width(vs), sry + 3, 0xFFAAAAAA);

        int pry = ddPinRowY();
        int piconX = dx + DD_PAD;
        int piconY = pry + (DD_ROW_H - BTN) / 2;
        boolean pinHover = hitDDPin(mouseX, mouseY);
        if (pinHover)
        {
            GuiComponent.fill(ps, dx + DD_PAD - 1, pry, dx + DD_W - DD_PAD + 1, pry + DD_ROW_H, 0x40FFFFFF);
        }
        WindowIcons.draw(ps, WindowIcons.PIN, piconX, piconY, BTN, BTN, pinHover || pinned);
        font.draw(ps, pinned ? "Locked" : "Lock",
            piconX + BTN + 4, piconY + 1, 0xFFCCCCCC);

        int cry = ddClearRowY();
        boolean clearHover = hitDDClear(mouseX, mouseY);
        int clearBg = clearHover ? 0xFF606070 : 0xFF383848;
        GuiComponent.fill(ps,
            dx + DD_PAD, cry + 1, dx + DD_W - DD_PAD, cry + 11, clearBg);
        String ctxt = "Clear";
        int ctw = font.width(ctxt);
        font.draw(ps, ctxt,
            dx + (DD_W - ctw) / 2, cry + 3, 0xFFFFFFFF);

        int divY = ddChromeRowY(0) - 2;
        GuiComponent.fill(ps, dx + DD_PAD, divY, dx + DD_W - DD_PAD, divY + 1, 0xFF45454F);

        windowedguis$renderChromeRow(ps, font, 0, "Chrome", nubOffX, nubOffY, mouseX, mouseY);

        windowedguis$renderTabColorRow(ps, mouseX, mouseY);

        if (hasTrashRow())
        {
            windowedguis$renderTrashRow(ps, font, mouseX, mouseY);
        }
    }

    private void windowedguis$renderTrashRow(PoseStack ps, Font font, int mouseX, int mouseY)
    {
        int dx = ddX();
        int rowY = ddTrashRowY();
        int textY = rowY + (DD_ROW_H - 8) / 2 + 1;
        font.draw(ps, "Trash", dx + DD_PAD, textY, 0xFFCCCCCC);

        int[] off = me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat
            .readSlotOffset();
        int ox = off == null ? 0 : off[0];
        int oy = off == null ? 0 : off[1];

        int hovered = hitDDTrashArrow(mouseX, mouseY);
        WindowIcons.Arrow[] arrows = {
            WindowIcons.Arrow.LEFT, WindowIcons.Arrow.RIGHT,
            WindowIcons.Arrow.UP, WindowIcons.Arrow.DOWN
        };
        for (int a = 0; a < 4; a++)
        {
            int ax = ddTrashArrowX(a);
            int ay = rowY + (DD_ROW_H - CHROME_ARROW_H) / 2;
            int bg = (a == hovered) ? 0xFF606070 : 0xFF383848;
            GuiComponent.fill(ps, ax, ay, ax + CHROME_ARROW_W, ay + CHROME_ARROW_H, bg);
            WindowIcons.drawCoordArrow(ps, arrows[a], ax, ay, a == hovered);
        }

        String summary = off == null ? "(no inv)" : ("(" + ox + "," + oy + ")");
        font.draw(ps, summary,
            ddTrashArrowX(4) + 2, textY,
            off == null ? 0xFF666666 : 0xFFAAAAAA);
    }

    private void windowedguis$renderTabColorRow(PoseStack ps, int mouseX, int mouseY)
    {
        int rowY = ddTabColorRowY();
        int swatchTop = rowY + (DD_ROW_H - SWATCH_H) / 2;
        int hovered = hitDDTabColorSwatch(mouseX, mouseY);

        Tab active = activeTab();
        int currentColor = active == null ? 0xFFFFFFFF : active.tintColor;

        for (int i = 0; i < SWATCH_COUNT; i++)
        {
            int sx = ddTabColorSwatchX(i);
            int sy = swatchTop;
            int color = TAB_TINT_PALETTE[i];
            boolean selected = color == currentColor;

            int borderColor = selected ? 0xFFFFE040
                : (i == hovered ? 0xFFFFFFFF : 0xFF000000);
            GuiComponent.fill(ps, sx, sy, sx + SWATCH_W, sy + SWATCH_H, borderColor);

            GuiComponent.fill(ps, sx + 1, sy + 1, sx + SWATCH_W - 1, sy + SWATCH_H - 1, color);

            if (i == 0)
            {
                int x0 = sx + 1;
                int y0 = sy + 1;
                int span = Math.min(SWATCH_W, SWATCH_H) - 2;
                for (int t = 0; t < span; t++)
                {
                    GuiComponent.fill(ps,
                        x0 + t, y0 + (span - 1 - t),
                        x0 + t + 1, y0 + (span - 1 - t) + 1,
                        0xFFCC4040);
                }
            }
        }
    }

    private void windowedguis$renderChromeRow(PoseStack ps, Font font, int rowIdx,
                                               String label, int offX, int offY,
                                               int mouseX, int mouseY)
    {
        int dx = ddX();
        int rowY = ddChromeRowY(rowIdx);
        int textY = rowY + (DD_ROW_H - 8) / 2 + 1;

        font.draw(ps, label, dx + DD_PAD, textY, 0xFFCCCCCC);

        int hovered = hitDDChromeArrow(mouseX, mouseY, rowIdx);
        WindowIcons.Arrow[] arrows = {
            WindowIcons.Arrow.LEFT, WindowIcons.Arrow.RIGHT,
            WindowIcons.Arrow.UP, WindowIcons.Arrow.DOWN
        };
        for (int a = 0; a < 4; a++)
        {
            int ax = ddChromeArrowX(a);
            int ay = rowY + (DD_ROW_H - CHROME_ARROW_H) / 2;
            int bg = (a == hovered) ? 0xFF606070 : 0xFF383848;
            GuiComponent.fill(ps, ax, ay, ax + CHROME_ARROW_W, ay + CHROME_ARROW_H, bg);
            WindowIcons.drawCoordArrow(ps, arrows[a], ax, ay, a == hovered);
        }

        String summary = "(" + offX + "," + offY + ")";
        font.draw(ps, summary,
            ddChromeArrowX(4) + 2, textY, 0xFFAAAAAA);
    }

    private void renderTabStrip(PoseStack ps, int mouseX, int mouseY)
    {
        clampTabScroll();
        Minecraft mc = Minecraft.getInstance();
        int hovered = hitTab(mouseX, mouseY);
        int count = visibleTabCount();
        boolean leftHover = hitTabLeftArrow(mouseX, mouseY);
        boolean rightHover = hitTabRightArrow(mouseX, mouseY);

        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.translate(x, y - TAB_STRIP_H * (double) scale, 0.0);
        mv.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();

        for (int v = 0; v < count; v++)
        {
            int i = tabScrollIndex + v;
            int tx = nTabStart(v);
            int tw = nTabWidthAt(v);
            boolean active = (i == activeIndex);
            boolean hov = (i == hovered);

            WindowIcons.drawTab(ps, tx, 0, tw, TAB_STRIP_H, true, true,
                tabs.get(i).tintColor);
            if (hov)
            {
                GuiComponent.fill(ps, tx, 0, tx + tw, TAB_STRIP_H, 0x30FFFFFF);
            }
            if (active)
            {
                GuiComponent.fill(ps, tx, 0, tx + tw, TAB_STRIP_H, 0x40FFFFFF);
                GuiComponent.fill(ps, tx, TAB_STRIP_H - 1, tx + tw, TAB_STRIP_H, 0xFF707080);
            }
            int iconBoxSize = TAB_STRIP_H - 2;
            int iconBoxY = (TAB_STRIP_H - iconBoxSize) / 2;
            tabs.get(i).renderIcon(ps, tx + 2, iconBoxY, iconBoxSize);
            if (hov && tabs.size() > 1)
            {
                int closeSize = 5;
                int xx = tx + tw - closeSize - 2;
                int xy = (TAB_STRIP_H - closeSize) / 2;
                WindowIcons.draw(ps, WindowIcons.CLOSE, xx, xy, closeSize, closeSize, true);
            }
        }

        if (tabsOverflow())
        {
            Font font = mc.font;
            int lax = nTabLeftArrowX();
            int rax = nTabRightArrowX();
            boolean leftEnabled = tabScrollIndex > 0;
            boolean rightEnabled = tabScrollIndex < tabs.size() - maxVisibleTabs();
            boolean lh = leftHover && leftEnabled;
            boolean rh = rightHover && rightEnabled;
            GuiComponent.fill(ps, lax, 0, lax + TAB_ARROW_W, TAB_STRIP_H,
                lh ? 0xFF505060 : 0xFF252530);
            GuiComponent.fill(ps, rax, 0, rax + TAB_ARROW_W, TAB_STRIP_H,
                rh ? 0xFF505060 : 0xFF252530);
            int leftColor = leftEnabled ? 0xFFFFFFFF : 0xFF606068;
            int rightColor = rightEnabled ? 0xFFFFFFFF : 0xFF606068;
            String lt = "<", rt = ">";
            int textH = 7;

            font.draw(ps, lt,
                lax + (TAB_ARROW_W - font.width(lt)) / 2f,
                (TAB_STRIP_H - textH) / 2f, leftColor);
            font.draw(ps, rt,
                rax + (TAB_ARROW_W - font.width(rt)) / 2f,
                (TAB_STRIP_H - textH) / 2f, rightColor);
        }

        mv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    public boolean mouseClicked(double mx, double my, int button)
    {
        if (closed || !initialized) return false;

        if (optionsMenuOpen)
        {
            if (hitDDSlider(mx, my))
            {
                sliderDragging = true;
                updateSliderFrom(mx);
                saveState();
                return true;
            }
            if (hitDDPin(mx, my))
            {
                pinned = !pinned;
                saveState();
                return true;
            }
            if (hitDDClear(mx, my))
            {
                resetToDefault();
                optionsMenuOpen = false;
                return true;
            }

            {
                int chromeArrow = hitDDChromeArrow(mx, my, 0);
                if (chromeArrow >= 0)
                {
                    int ddx = (chromeArrow == 0) ? -1 : (chromeArrow == 1 ? 1 : 0);
                    int ddy = (chromeArrow == 2) ? -1 : (chromeArrow == 3 ? 1 : 0);
                    nubOffX += ddx;
                    nubOffY += ddy;
                    saveState();
                    return true;
                }
            }

            {
                int swatch = hitDDTabColorSwatch(mx, my);
                if (swatch >= 0)
                {
                    Tab active = activeTab();
                    if (active != null)
                    {
                        int chosen = TAB_TINT_PALETTE[swatch];
                        active.tintColor = chosen;
                        WindowManager.setTabColor(active.stateKey, chosen);
                    }
                    return true;
                }
            }

            {
                int trashArrow = hitDDTrashArrow(mx, my);
                if (trashArrow >= 0)
                {
                    int ddx = (trashArrow == 0) ? -1 : (trashArrow == 1 ? 1 : 0);
                    int ddy = (trashArrow == 2) ? -1 : (trashArrow == 3 ? 1 : 0);
                    me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat
                        .nudgeSlot(ddx, ddy);
                    return true;
                }
            }
            if (hitOptionsMenu(mx, my)) return true;

            optionsMenuOpen = false;
        }

        if (hitCloseBtn(mx, my))
        {
            close();
            return true;
        }
        if (hitOptionsBtn(mx, my))
        {
            if (optionsMenuOpen) optionsMenuOpen = false;
            else openOptionsMenu();
            return true;
        }
        if (hitMinimizeBtn(mx, my))
        {
            minimized = true;
            WindowManager.minimizeWindow(this);
            return true;
        }

        if (hasMultipleTabs())
        {
            if (hitTabLeftArrow(mx, my))
            {
                if (tabScrollIndex > 0) tabScrollIndex--;
                return true;
            }
            if (hitTabRightArrow(mx, my))
            {
                if (tabScrollIndex < tabs.size() - maxVisibleTabs()) tabScrollIndex++;
                return true;
            }
            int ti = hitTab(mx, my);
            if (ti >= 0)
            {

                int v = ti - tabScrollIndex;
                int xsNative = 5;
                int tabEndNative = nTabStart(v) + nTabWidthAt(v);
                double xx = x + (tabEndNative - xsNative - 2) * scale;
                double xy = y - TAB_STRIP_H * scale
                          + (TAB_STRIP_H - xsNative) / 2.0 * scale;
                double xs = xsNative * scale;
                if (mx >= xx && mx < xx + xs && my >= xy && my < xy + xs)
                {
                    closeTab(ti);
                }
                else
                {
                    setActiveIndex(ti);
                    dragMode = DragMode.TAB_GRAB;
                    tabGrabIndex = ti;
                    tabGrabStartMx = mx;
                    tabGrabStartMy = my;
                }
                return true;
            }
        }

        boolean inContent = hitContent(mx, my);
        boolean widgetOver = childWidgetUnderCursor(mx, my);
        if (inContent || widgetOver)
        {
            promoteToActive();
            double cmx = (mx - contentX()) / scale;
            double cmy = (my - contentY()) / scale;
            AbstractContainerScreen<?> child = getChild();
            AbstractContainerMenu m = child.getMenu();

            if (me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat
                    .tryHandleSlotClick(child, cmx, cmy, button))
            {
                return true;
            }

            String slotInfo;
            try
            {
                AbstractContainerScreenAccessor sa = (AbstractContainerScreenAccessor) child;
                net.minecraft.world.inventory.Slot under = sa.windowedguis$findSlot(cmx, cmy);
                if (under == null) slotInfo = "no-slot";
                else
                {
                    net.minecraft.world.item.ItemStack si = under.getItem();
                    String itemStr = si.isEmpty() ? "EMPTY"
                        : si.getCount() + "x " + net.minecraft.core.Registry.ITEM.getKey(si.getItem()).getPath();
                    boolean mayPickUp = under.mayPickup(Minecraft.getInstance().player);
                    slotInfo = under.getClass().getSimpleName() + " idx=" + under.index
                        + " item=" + itemStr + " mayPickUp=" + mayPickUp;
                }
            }
            catch (Throwable t) { slotInfo = "(probe-failed: " + t + ")"; }

            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-c-CLK] window={} menu.id={} btn={} cmx={} cmy={} carried={} slot=[{}]",
                child.getClass().getSimpleName(),
                m != null ? m.containerId : -1,
                button, (int) cmx, (int) cmy,
                m != null ? windowedguis$itemStr(m.getCarried()) : "?",
                slotInfo);

            boolean wouldInteract = wouldChildInteract(mx, my);

            WindowManager.markReplaceSource(this);

            try { child.mouseClicked(cmx, cmy, button); }
            catch (Throwable ignored) {}

            boolean outsideNaturalRect = cmx < 0 || cmx >= naturalW()
                                       || cmy < 0 || cmy >= naturalH();

            if (wouldInteract || windowedguis$childCapturedDragClick() || pinned
                || outsideNaturalRect)
            {
                pendingMove = false;
            }
            else
            {
                beginMove(mx, my);
            }
            return true;
        }
        return hitWindow(mx, my);
    }

    private boolean windowedguis$childCapturedDragClick()
    {
        if (getChild() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
        {
            try
            {
                return ((me.guivnf.mods.windowedguis.mixin.accessor.CreativeModeInventoryScreenAccessor) getChild())
                    .windowedguis$isScrolling();
            }
            catch (Throwable ignored) {}
        }
        return false;
    }

    private void promoteToActive()
    {
        LocalPlayer p = Minecraft.getInstance().player;
        AbstractContainerMenu myMenu = getChild().getMenu();
        if (p != null && p.containerMenu != myMenu)
        {
            AbstractContainerMenu prev = p.containerMenu;
            p.containerMenu = myMenu;
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-c-PROMO] containerMenu {} -> {}",
                prev != null ? prev.containerId : -1,
                p.containerMenu != null ? p.containerMenu.containerId : -1);

            if (myMenu != null && myMenu.containerId > 0)
            {
                try
                {
                    me.guivnf.mods.windowedguis.net.WindowedGuisNet
                        .sendSetFocus(myMenu.containerId);
                }
                catch (Throwable ignored) {}
            }
        }
    }

    private static String windowedguis$itemStr(net.minecraft.world.item.ItemStack s)
    {
        if (s == null || s.isEmpty()) return "EMPTY";
        return s.getCount() + "x " + net.minecraft.core.Registry.ITEM.getKey(s.getItem()).getPath();
    }

    private void beginMove(double mx, double my)
    {
        dragMode = DragMode.MOVE;
        dragOffX = mx - x;
        dragOffY = my - y;
    }

    public boolean mouseReleased(double mx, double my, int button)
    {
        if (sliderDragging)
        {
            sliderDragging = false;
            saveState();
            return true;
        }
        if (dragMode == DragMode.TAB_GRAB)
        {
            dragMode = DragMode.NONE;
            tabGrabIndex = -1;
            return true;
        }
        if (dragMode == DragMode.MOVE)
        {
            dragMode = DragMode.NONE;
            pendingMove = false;
            saveState();
            WindowManager.endDragMaybeMerge(this);
            return true;
        }
        pendingMove = false;
        double cmx = (mx - contentX()) / scale;
        double cmy = (my - contentY()) / scale;
        return getChild().mouseReleased(cmx, cmy, button);
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy)
    {
        if (sliderDragging)
        {
            updateSliderFrom(mx);
            return true;
        }
        if (dragMode == DragMode.TAB_GRAB)
        {
            double moved = Math.hypot(mx - tabGrabStartMx, my - tabGrabStartMy);
            if (moved >= DETACH_THRESHOLD && tabGrabIndex >= 0 && tabs.size() > 1)
            {
                int idx = tabGrabIndex;
                dragMode = DragMode.NONE;
                tabGrabIndex = -1;
                Window detached = WindowManager.detachTab(this, idx, (int) mx, (int) my);
                if (detached != null)
                {
                    detached.beginMove(mx, my);
                }
            }
            return true;
        }
        if (dragMode == DragMode.MOVE)
        {
            x = (int) Math.round(mx - dragOffX);
            y = (int) Math.round(my - dragOffY);
            clampToScreen(Minecraft.getInstance());
            WindowManager.updateDragHover(this, mx, my);
            return true;
        }
        if (!isActive()) return false;
        double cmx = (mx - contentX()) / scale;
        double cmy = (my - contentY()) / scale;
        try { return getChild().mouseDragged(cmx, cmy, button, dx / scale, dy / scale); }
        catch (Throwable ignored) { return false; }
    }

    public boolean mouseScrolled(double mx, double my, double delta)
    {
        if (hitContent(mx, my))
        {
            double cmx = (mx - contentX()) / scale;
            double cmy = (my - contentY()) / scale;
            return getChild().mouseScrolled(cmx, cmy, delta);
        }
        return false;
    }

    public boolean keyPressed(int key, int scancode, int mods)
    {
        return getChild().keyPressed(key, scancode, mods);
    }

    public boolean keyReleased(int key, int scancode, int mods)
    {
        return getChild().keyReleased(key, scancode, mods);
    }

    public boolean charTyped(char c, int mods)
    {
        return getChild().charTyped(c, mods);
    }

    public void tick()
    {
        if (!initialized || closed) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || player.isRemoved())
        {
            close();
            return;
        }

        AbstractContainerScreen<?> child = getChild();
        AbstractContainerMenu myMenu = child.getMenu();
        AbstractContainerMenu saved = player.containerMenu;
        boolean swap = myMenu != null && saved != myMenu;
        if (swap) player.containerMenu = myMenu;
        try
        {
            child.tick();
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG] child.tick threw for {}", child.getClass().getSimpleName(), t);
        }
        finally
        {
            if (swap) player.containerMenu = saved;
        }
    }

    public void renderTooltipOnly(PoseStack ps, int mouseX, int mouseY)
    {
        if (!initialized || closed) return;
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(contentX(), contentY(), 0.0);
        modelView.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();
        int cmx = (int) Math.round((mouseX - contentX()) / scale);
        int cmy = (int) Math.round((mouseY - contentY()) / scale);
        try
        {
            ((AbstractContainerScreenAccessor) getChild()).windowedguis$invokeRenderTooltip(ps, cmx, cmy);
        }
        catch (Throwable ignored) {}
        finally
        {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    public void close()
    {
        if (closed) return;
        closed = true;
        try { saveState(); } catch (Throwable ignored) {}

        for (Tab t : new ArrayList<>(tabs))
        {
            try { sendCloseToServerFor(t); } catch (Throwable ignored) {}
        }
        try { WindowManager.onWindowClosed(this); } catch (Throwable ignored) {}
        Minecraft mc = Minecraft.getInstance();
        DesktopScreen d = WindowManager.getCurrentDesktopOrNull();
        if ((d == null || d.isEmpty()) && mc.screen != null)
        {
            try { mc.setScreen(null); } catch (Throwable ignored) {}
            if (mc.screen != null)
            {
                mc.screen = null;
                try { mc.mouseHandler.grabMouse(); } catch (Throwable ignored) {}
            }
        }
    }

    public void closeTab(int index)
    {
        if (index < 0 || index >= tabs.size()) return;
        if (tabs.size() == 1)
        {
            close();
            return;
        }
        Tab t = tabs.remove(index);
        if (activeIndex >= tabs.size()) activeIndex = tabs.size() - 1;
        else if (activeIndex > index) activeIndex--;
        try { sendCloseToServerFor(t); } catch (Throwable ignored) {}
    }

    public void setActiveIndex(int idx)
    {
        if (idx < 0 || idx >= tabs.size() || idx == activeIndex) return;
        activeIndex = idx;
        promoteToActive();
    }

    public void addTab(Tab t)
    {
        tabs.add(t);
        activeIndex = tabs.size() - 1;
        promoteToActive();
    }

    public Tab removeTab(int idx)
    {
        if (idx < 0 || idx >= tabs.size()) return null;
        Tab t = tabs.remove(idx);
        if (activeIndex >= tabs.size()) activeIndex = tabs.size() - 1;
        else if (activeIndex > idx) activeIndex--;
        return t;
    }

    private void sendCloseToServerFor(Tab t)
    {
        LocalPlayer p = Minecraft.getInstance().player;
        AbstractContainerMenu myMenu = t.child.getMenu();
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG-client] sendCloseToServer tab.menu.id={} class={}",
            myMenu != null ? myMenu.containerId : -999,
            myMenu != null ? myMenu.getClass().getSimpleName() : "null");

        if (p != null && p.connection != null && myMenu != null && myMenu.containerId != 0)
        {
            try
            {
                p.connection.send(new ServerboundContainerClosePacket(myMenu.containerId));
            }
            catch (Throwable ignored) {}
        }

        if (p != null && myMenu != null && p.containerMenu == myMenu)
        {
            p.containerMenu = p.inventoryMenu;
        }

        WindowManager.beginSuppressClose();
        try { t.child.removed(); } catch (Throwable ignored) {}
        finally { WindowManager.endSuppressClose(); }
    }

    public void discardSilently()
    {
        if (closed) return;

        Tab at = activeTab();
        int menuId = -1;
        String cls = "?";
        try
        {
            if (at != null && at.child != null)
            {
                cls = at.child.getClass().getSimpleName();
                AbstractContainerMenu m = at.child.getMenu();
                if (m != null) menuId = m.containerId;
            }
        }
        catch (Throwable ignored) {}
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG-c-DISCARD] window child={} menu.id={} stateKey={}",
            cls, menuId, at == null ? "null" : at.stateKey,
            new Throwable("discardSilently call site"));
        closed = true;
        saveState();
        WindowManager.onWindowClosed(this);
    }

    private void saveState()
    {
        Tab t = activeTab();
        if (t == null) return;
        Object key = t.stateKey;
        if (initialized && key != null)
        {
            WindowManager.saveState(key, x, y, scale, pinned,
                nubOffX, nubOffY);
        }
    }

    private static float sliderTToScale(double t)
    {
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        if (t <= 0.5)
        {
            return (float) (MIN_SCALE + (t / 0.5) * (1.0 - MIN_SCALE));
        }
        return (float) (1.0 + ((t - 0.5) / 0.5) * (MAX_SCALE - 1.0));
    }
    private static float scaleToSliderT(float s)
    {
        if (s <= 1.0f) return (s - MIN_SCALE) / (1.0f - MIN_SCALE) * 0.5f;
        return 0.5f + (s - 1.0f) / (MAX_SCALE - 1.0f) * 0.5f;
    }

    private void updateSliderFrom(double mx)
    {
        int tx = ddSliderX();
        int tw = ddSliderW();
        double t = (mx - tx) / Math.max(1, tw);
        scale = sliderTToScale(t);
        clampToScreen(Minecraft.getInstance());
    }

    private void resetToDefault()
    {
        Minecraft mc = Minecraft.getInstance();
        scale = 1.0f;
        pinned = false;
        nubOffX = -3;
        nubOffY = 0;
        x = (mc.getWindow().getGuiScaledWidth() - outerWidth()) / 2;
        y = (mc.getWindow().getGuiScaledHeight() - outerHeight()) / 2;
        clampToScreen(mc);
        saveState();
    }

    private void openOptionsMenu()
    {
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int desiredX = optionsBtnX();
        int maxX = sw - DD_W - 1;
        if (desiredX > maxX) desiredX = maxX;
        if (desiredX < 0) desiredX = 0;
        int desiredY = y + (int) Math.round((BTN_MARGIN + BTN) * scale) + 2;
        int maxY = sh - ddH() - 1;
        if (desiredY > maxY) desiredY = maxY;
        if (desiredY < 0) desiredY = 0;
        optionsMenuOffX = desiredX - x;
        optionsMenuOffY = desiredY - y;
        optionsMenuOpen = true;
    }

    public void closeDropdown()
    {
        optionsMenuOpen = false;
        sliderDragging = false;
    }

    public void setPosition(int newX, int newY)
    {
        x = newX;
        y = newY;
        clampToScreen(Minecraft.getInstance());
    }

    private void clampToScreen(Minecraft mc)
    {
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int w = outerWidth();
        int minX = -(w - 40);
        int maxX = sw - 40;
        int minY = 0;
        int maxY = sh - 20;
        x = Math.max(minX, Math.min(maxX, x));
        y = Math.max(minY, Math.min(maxY, y));
    }
}
