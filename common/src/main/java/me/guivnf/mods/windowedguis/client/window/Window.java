package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge;
import me.guivnf.mods.windowedguis.compat.inventoryprofiles.InventoryProfilesCompat;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat;
import me.guivnf.mods.windowedguis.config.PreviewSnapshot;
import me.guivnf.mods.windowedguis.config.WindowedGuisConfig;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import me.guivnf.mods.windowedguis.mixin.accessor.CreativeModeInventoryScreenAccessor;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class Window
{
    private static final int MAX_WIDGET_DEPTH = 4;
    private static final int FAR_AWAY = -10000;
    private static final int MAX_CHROME_RISE = 40;
    static final int BTN = 9;
    static final int BTN_MARGIN = 3;
    static final int BTN_GAP = 2;
    static final float MIN_SCALE = 0.5f;
    static final float MAX_SCALE = 3.0f;

    static final int TAB_STRIP_H = 14;
    static final int DETACH_THRESHOLD = 12;
    static final int TAB_ARROW_W = 10;

    public static int maxVisibleTabs() {
        return WindowedGuisConfig.maxVisibleTabs;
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
    private static final int PIN_ROW = 1;
    private static final int CLEAR_ROW = 2;
    private static final int CHROME_ROW = 3;
    private static final int TAB_COLOR_ROW = 4;
    private static final int TRASH_ROW = 5;
    private static final WindowIcons.Arrow[] NUDGE_ARROWS = {
        WindowIcons.Arrow.LEFT, WindowIcons.Arrow.RIGHT, WindowIcons.Arrow.UP, WindowIcons.Arrow.DOWN
    };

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

    private Tab grabbedTab;
    private double tabGrabStartMx;
    private double tabGrabStartMy;

    private boolean pinned;
    private boolean minimized;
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

    void replaceTab(int index, AbstractContainerScreen<?> newChild, Minecraft mc)
    {
        Tab old = tabs.get(index);
        Tab fresh = new Tab(newChild, old.stateKey);
        tabs.set(index, fresh);
        fresh.initOnce(mc);

        AbstractContainerMenu oldMenu = old.child.getMenu();
        boolean menuReplaced = oldMenu != newChild.getMenu();
        old.removeChild();
        if (menuReplaced && oldMenu.containerId != 0) WindowedGuisNet.sendCloseWindow(oldMenu.containerId);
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
            if (t.child instanceof CreativeModeInventoryScreen)
                return true;
        }
        return false;
    }

    private int naturalW() { return activeTab().naturalW; }
    private int naturalH()
    {
        InventoryCrop crop = activeTab().crop();
        return crop == null ? activeTab().naturalH : crop.height();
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

    private double childX(double mx) { return (mx - contentX()) / scale + activeTab().originX(); }

    private int hiddenRowsAbove(double mx, double my)
    {
        double childY = childY(mx, my);
        return childY == FAR_AWAY ? 0 : (int) Math.round(childY - (my - contentY()) / scale);
    }

    private double childY(double mx, double my)
    {
        double childY = (my - contentY()) / scale;
        InventoryCrop crop = activeTab().crop();
        if (crop == null) return childY;
        double frameX = (mx - contentX()) / scale;
        for (RaisedTabs tabs : activeTab().raisedTabs)
        {
            if (tabs.showsAt(frameX, childY)) return childY + tabs.distance();
            if (tabs.covers(frameX, childY)) return FAR_AWAY;
        }
        if (!crop.spansColumn(frameX, naturalW())) return crop.hidesControlAt(childX(mx), childY) ? FAR_AWAY : childY;
        if (crop.coversLabel(frameX, childY)) return crop.resume();
        return childY >= crop.cut() ? childY + crop.removed() : childY;
    }

    private static final int NUB_PAD = 3;
    private static final int NUB_W   = 3 * BTN + 2 * BTN_GAP + 2 * NUB_PAD;
    private static final int NUB_H   = BTN + 2 * NUB_PAD;

    private boolean chromeOnTabRow()
    {
        return hasMultipleTabs()
            && WindowedGuisConfig.chromeOnTabRow;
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

    public boolean hitMinimizeBtn(double mx, double my)
    {
        if (!WindowedGuisConfig.showMinimizeBtn) return false;
        double mxX = x + nMinBtnX() * scale;
        double myY = y + nMinBtnY() * scale;
        double s = BTN * scale;
        return mx >= mxX && mx < mxX + s && my >= myY && my < myY + s;
    }

    public boolean isMinimized() { return minimized; }
    public void setMinimized(boolean v) { minimized = v; }

    public void renderTaskbarIcon(GuiGraphics gg, int x, int y, int size)
    {
        activeTab().renderIcon(gg, x, y, size);
    }

    public boolean hitCloseBtn(double mx, double my)
    {
        if (!WindowedGuisConfig.showCloseBtn) return false;
        double cx = x + nCloseBtnX() * scale;
        double cy = y + nCloseBtnY() * scale;
        double s = BTN * scale;
        return mx >= cx && mx < cx + s && my >= cy && my < cy + s;
    }

    public boolean hitOptionsBtn(double mx, double my)
    {
        if (!WindowedGuisConfig.showOptionsBtn) return false;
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

    private int ddRowY(int row) { return ddY() + DD_PAD + row * DD_ROW_H; }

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
        int py = ddRowY(PIN_ROW) + (DD_ROW_H - BTN) / 2;
        return mx >= px && mx < px + DD_W - 2 * DD_PAD
            && my >= py && my < py + BTN;
    }
    private boolean hitDDClear(double mx, double my)
    {
        if (!optionsMenuOpen) return false;
        int cx = ddX() + DD_PAD;
        int cy = ddRowY(CLEAR_ROW) + 1;
        return mx >= cx && mx < cx + DD_W - 2 * DD_PAD
            && my >= cy && my < cy + 10;
    }

    private boolean hasTrashRow()
    {
        return getChild() instanceof InventoryScreen
            && TrashSlotCompat.isPresent();
    }

    private int ddH()
    {
        return DD_H_BASE + DD_ROW_H + (hasTrashRow() ? DD_ROW_H : 0);
    }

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
        int rowY = ddRowY(TAB_COLOR_ROW);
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
    private int ddArrowX(int a)
    {
        return ddX() + DD_PAD + CHROME_LABEL_W + a * CHROME_ARROW_W;
    }

    private int hitDDArrow(double mx, double my, int row)
    {
        if (!optionsMenuOpen) return -1;
        int rowY = ddRowY(row);
        int top = rowY + (DD_ROW_H - CHROME_ARROW_H) / 2;
        int bot = top + CHROME_ARROW_H;
        if (my < top || my >= bot) return -1;
        for (int a = 0; a < 4; a++)
        {
            int ax = ddArrowX(a);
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
        if (hitNaturalContent(mx, my)) return true;
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        Tab tab = activeTab();
        InventoryCrop crop = tab.crop();
        boolean belowFrame = my >= contentY() + contentH() && crop != null && crop.spansColumn((mx - contentX()) / scale, naturalW());
        if (belowFrame) return false;
        return tab.ownsOutside(cmx, cmy) || childWidgetUnderCursor(mx, my);
    }

    boolean hitFrame(double mx, double my)
    {
        return mx >= x && mx < x + outerWidth() && my >= frameTop() && my < y + outerHeight();
    }

    private int frameTop()
    {
        return hasMultipleTabs() ? tabStripY() : y;
    }

    private boolean hitNub(double mx, double my)
    {
        double nx = x + nNubX() * scale;
        double ny = y + nNubY() * scale;
        return mx >= nx && mx < nx + NUB_W * scale && my >= ny && my < ny + NUB_H * scale;
    }

    public boolean hitNaturalContent(double mx, double my)
    {
        return mx >= contentX() && mx < contentX() + contentW()
            && my >= contentY() && my < contentY() + contentH();
    }

    public boolean hitWindow(double mx, double my)
    {
        return hitFrame(mx, my) || hitNub(mx, my) || hitOptionsMenu(mx, my) || hitContent(mx, my);
    }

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
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        AbstractContainerScreen<?> child = getChild();
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) child;
        return acc.windowedguis$findSlot(cmx, cmy) != null || isWidgetUnder(child.children(), cmx, cmy, 0);
    }

    private static boolean isWidgetUnder(List<? extends GuiEventListener> listeners, double cmx, double cmy, int depth)
    {
        if (depth > MAX_WIDGET_DEPTH) return false;
        for (GuiEventListener listener : listeners)
        {
            if (listener.isMouseOver(cmx, cmy)) return true;
            if (listener instanceof ContainerEventHandler group && !(listener instanceof Screen)
                && isWidgetUnder(group.children(), cmx, cmy, depth + 1)) return true;
        }
        return false;
    }

    public boolean isClosed()
    {
        return closed;
    }

    public void render(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        if (!initialized || closed) return;

        Minecraft mc = Minecraft.getInstance();
        if (activeTab().refit(mc)) clampToScreen(mc);
        activeTab().refreshProfileButtons();
        activeTab().updateCrop();

        if (hasMultipleTabs())
        {
            renderTabStrip(gg, mouseX, mouseY);
        }

        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(contentX(), contentY(), 0.0);
        modelView.scale(scale, scale, 1.0f);
        modelView.translate(-activeTab().originX(), 0.0, 0.0);
        RenderSystem.applyModelViewMatrix();

        int cmx = (int) Math.round(childX(mouseX));
        int cmy = (int) Math.round(childY(mouseX, mouseY));

        dimAsDragSource();

        InventoryCrop crop = activeTab().crop();
        PixelArea visible = crop == null ? null
            : framePixels(-InventoryCrop.FAR_OUT, crop.cut(), -InventoryCrop.FAR_OUT, InventoryCrop.FAR_OUT);
        List<PixelArea> covered = crop == null ? List.of() : coveredAreas(crop);
        boolean restoring = crop != null && (crop.seeThrough() || WindowManager.isDragSource(this));
        if (restoring) SavedPixels.save(covered);
        WindowManager.beginRender(contentX() - activeTab().originX() * (double) scale, contentY(), scale, visible);

        List<Runnable> tooltips = List.of();
        try
        {
            if (crop == null) activeTab().render(gg, cmx, cmy, partial);
            else tooltips = HeldTooltips.during(() -> activeTab().render(gg, cmx, cmy, partial));
        }
        finally
        {
            gg.flush();
            WindowManager.endRender();
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }

        if (crop != null)
        {
            renderFrameParts(gg, crop, covered, restoring, partial);
            renderSides(gg, crop, () -> HeldTooltips.during(() -> activeTab().render(gg, cmx, cmy, partial)));
        }
        if (!tooltips.isEmpty())
        {
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            List<Runnable> held = tooltips;
            renderPart(gg, null, 0, hiddenRowsAbove(mouseX, mouseY), () -> held.forEach(Runnable::run));
        }

        if (previewFramesUntilCapture > 0 && --previewFramesUntilCapture == 0)
        {
            Tab at = activeTab();
            if (at != null && at.child != null)
            {
                PreviewSnapshot
                    .captureIfMissing(at.child.getClass(),
                        contentX(), contentY(), contentW(), contentH());
            }
        }

        renderChromeNub(gg, mouseX, mouseY);

        if (optionsMenuOpen)
        {
            renderOptionsMenu(gg, mouseX, mouseY);
        }
    }

    private void dimAsDragSource()
    {
        if (WindowManager.isDragSource(this)) RenderSystem.setShaderColor(1f, 1f, 1f, 0.5f);
    }

    private PixelArea framePixels(int top, int bottom, int left, int right)
    {
        double pixels = Minecraft.getInstance().getWindow().getGuiScale();
        double perUnit = pixels * scale;
        return new PixelArea((int) Math.round(contentX() * pixels + left * perUnit), (int) Math.round(contentY() * pixels + top * perUnit),
            (int) Math.round(contentX() * pixels + right * perUnit), (int) Math.round(contentY() * pixels + bottom * perUnit));
    }

    private void renderSides(GuiGraphics gg, InventoryCrop crop, Runnable child)
    {
        for (SideArea area : activeTab().sideAreas)
        {
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            renderPart(gg, framePixels(area.top(), area.bottom(), area.left(), area.right()), 0, 0, child);
        }
        for (RaisedTabs tabs : activeTab().raisedTabs)
        {
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            PixelArea shown = framePixels(tabs.top() - tabs.distance(), tabs.bottom() - tabs.distance(), tabs.left(), tabs.right());
            renderPart(gg, shown, 0, tabs.distance(), child);
        }
    }

    private List<PixelArea> coveredAreas(InventoryCrop crop)
    {
        List<Rect2i> covered = new ArrayList<>(crop.labelAreas());
        for (Rect2i button : InventoryProfilesCompat.partsOf(activeTab().profileButtons))
        {
            if (crop.cutsThrough(button)) covered.add(button);
        }
        return covered.stream().map(area -> framePixels(area.getY(), Math.min(crop.cut(), area.getY() + area.getHeight()),
            area.getX(), area.getX() + area.getWidth())).toList();
    }

    private void renderBackground(GuiGraphics gg, InventoryCrop crop, float partial)
    {
        if (crop.drawnWhole()) HeldTooltips.during(() -> activeTab().render(gg, FAR_AWAY, FAR_AWAY, partial));
        else ScreenContext.runMenuOnly(activeTab(), () ->
            ((AbstractContainerScreenAccessor) getChild()).windowedguis$renderBg(gg, partial, FAR_AWAY, FAR_AWAY));
    }

    private void renderFrameParts(GuiGraphics gg, InventoryCrop crop, List<PixelArea> covered, boolean restoring, float partial)
    {
        Runnable background = () -> renderBackground(gg, crop, partial);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        for (PixelArea area : covered)
        {
            if (restoring) SavedPixels.restore(area);
            renderPart(gg, area, 0, 0, background);
        }
        if (!crop.hasOwnEdge()) return;
        boolean stretched = crop.leftShift() != crop.rightShift();
        int right = Math.max(naturalW(), crop.frame().end());
        int split = stretched ? crop.split() : right;
        int left = Math.min(0, crop.frame().start());
        renderPart(gg, framePixels(crop.cut(), crop.height(), left, split), crop.leftShift(), crop.removed(), background);
        if (!stretched) return;
        renderPart(gg, framePixels(crop.cut(), crop.height(), split, right), crop.rightShift(), crop.removed(), background);
    }

    private void renderPart(GuiGraphics gg, PixelArea visible, int shift, int raise, Runnable content)
    {
        double originX = contentX() + (shift - activeTab().originX()) * (double) scale;
        double originY = contentY() - raise * (double) scale;
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(originX, originY, 0.0);
        modelView.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();
        WindowManager.beginRender(originX, originY, scale, visible);
        dimAsDragSource();
        try
        {
            content.run();
        }
        finally
        {
            gg.flush();
            WindowManager.endRender();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    void renderDropHighlight(GuiGraphics gg)
    {
        gg.fill(x, frameTop(), x + outerWidth(), y + outerHeight(), 0x5033CCFF);
        gg.renderOutline(x, frameTop(), outerWidth(), y + outerHeight() - frameTop(), 0xFF33CCFF);
    }

    private void renderChromeNub(GuiGraphics gg, int mouseX, int mouseY)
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

        if (!WindowedGuisConfig.transparentChromeBg)
        {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.enableBlend();
            float v = merge ? WindowIcons.CHROME_NUB_MERGED_V : WindowIcons.CHROME_NUB_FLOATING_V;
            gg.blit(WindowIcons.CHROME_NUB, nx, ny, nw, nh,
                0f, v,
                WindowIcons.CHROME_NUB_W, WindowIcons.CHROME_NUB_H,
                WindowIcons.CHROME_NUB_TEX_W, WindowIcons.CHROME_NUB_TEX_H);
            RenderSystem.disableBlend();
        }

        if (WindowedGuisConfig.showOptionsBtn)
        {
            WindowIcons.draw(gg, WindowIcons.OPTIONS,
                nOptionsBtnX(), nOptionsBtnY(), BTN, BTN, optionsHover);
        }
        if (WindowedGuisConfig.showMinimizeBtn)
        {
            WindowIcons.draw(gg, WindowIcons.MINIMIZE,
                nMinBtnX(), nMinBtnY(), BTN, BTN, minHover);
        }
        if (WindowedGuisConfig.showCloseBtn)
        {
            WindowIcons.draw(gg, WindowIcons.CLOSE,
                nCloseBtnX(), nCloseBtnY(), BTN, BTN, closeHover);
        }

        chromeMv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private void renderOptionsMenu(GuiGraphics gg, int mouseX, int mouseY)
    {
        gg.pose().pushPose();
        gg.pose().translate(0.0, 0.0, 400.0);
        try
        {
            renderOptionsMenuBody(gg, mouseX, mouseY);
        }
        finally
        {
            gg.pose().popPose();
        }
    }

    private void renderOptionsMenuBody(GuiGraphics gg, int mouseX, int mouseY)
    {
        int dx = ddX(), dy = ddY();

        gg.fill(dx, dy, dx + DD_W, dy + ddH(), 0xE8202028);
        gg.fill(dx, dy, dx + DD_W, dy + 1, 0xFF707080);

        Font font = Minecraft.getInstance().font;

        int sry = dy + DD_PAD;
        gg.drawString(font, "Size", dx + DD_PAD, sry + 3, 0xFFCCCCCC, false);
        int tx = ddSliderX();
        int tw = ddSliderW();
        int ty = ddSliderY();
        gg.fill(tx, ty, tx + tw, ty + 2, 0xFF555560);

        int midX = tx + (tw - 1) / 2;
        gg.fill(midX, ty - 2, midX + 1, ty + 4, 0xFF888896);
        float t = scaleToSliderT(scale);
        int thumbX = tx + Math.round(t * (tw - 4));
        boolean sliderHover = hitDDSlider(mouseX, mouseY) || sliderDragging;
        int thumbColor = sliderHover ? 0xFFFFFFFF : 0xFFE0E0E8;
        gg.fill(thumbX, ty - 2, thumbX + 4, ty + 5, thumbColor);
        String vs = String.format("%.1fx", scale);
        gg.drawString(font, vs, dx + DD_W - DD_PAD - font.width(vs), sry + 3, 0xFFAAAAAA, false);

        int pry = ddRowY(PIN_ROW);
        int piconX = dx + DD_PAD;
        int piconY = pry + (DD_ROW_H - BTN) / 2;
        boolean pinHover = hitDDPin(mouseX, mouseY);
        if (pinHover)
        {
            gg.fill(dx + DD_PAD - 1, pry, dx + DD_W - DD_PAD + 1, pry + DD_ROW_H, 0x40FFFFFF);
        }
        WindowIcons.draw(gg, WindowIcons.PIN, piconX, piconY, BTN, BTN, pinHover || pinned);
        gg.drawString(font, pinned ? "Locked" : "Lock", piconX + BTN + 4, piconY + 1, 0xFFCCCCCC, false);

        int cry = ddRowY(CLEAR_ROW);
        boolean clearHover = hitDDClear(mouseX, mouseY);
        int clearBg = clearHover ? 0xFF606070 : 0xFF383848;
        gg.fill(
            dx + DD_PAD, cry + 1, dx + DD_W - DD_PAD, cry + 11, clearBg);
        String ctxt = "Clear";
        int ctw = font.width(ctxt);
        gg.drawString(font, ctxt, dx + (DD_W - ctw) / 2, cry + 3, 0xFFFFFFFF, false);

        int divY = ddRowY(CHROME_ROW) - 2;
        gg.fill(dx + DD_PAD, divY, dx + DD_W - DD_PAD, divY + 1, 0xFF45454F);

        renderNudgeRow(gg, font, CHROME_ROW, "Chrome", "(" + nubOffX + "," + nubOffY + ")", mouseX, mouseY);

        renderTabColorRow(gg, mouseX, mouseY);

        if (hasTrashRow())
        {
            int[] offset = TrashSlotCompat.readSlotOffset();
            String summary = offset == null ? "(no inv)" : "(" + offset[0] + "," + offset[1] + ")";
            renderNudgeRow(gg, font, TRASH_ROW, "Trash", summary, mouseX, mouseY);
        }
    }

    private void renderTabColorRow(GuiGraphics gg, int mouseX, int mouseY)
    {
        int rowY = ddRowY(TAB_COLOR_ROW);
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
            gg.fill(sx, sy, sx + SWATCH_W, sy + SWATCH_H, borderColor);

            gg.fill(sx + 1, sy + 1, sx + SWATCH_W - 1, sy + SWATCH_H - 1, color);

            if (i == 0)
            {
                int x0 = sx + 1;
                int y0 = sy + 1;
                int span = Math.min(SWATCH_W, SWATCH_H) - 2;
                for (int t = 0; t < span; t++)
                {
                    gg.fill(
                        x0 + t, y0 + (span - 1 - t),
                        x0 + t + 1, y0 + (span - 1 - t) + 1,
                        0xFFCC4040);
                }
            }
        }
    }

    private void renderNudgeRow(GuiGraphics gg, Font font, int row, String label, String summary,
                                int mouseX, int mouseY)
    {
        int rowY = ddRowY(row);
        int textY = rowY + (DD_ROW_H - 8) / 2 + 1;
        gg.drawString(font, label, ddX() + DD_PAD, textY, 0xFFCCCCCC, false);

        int hovered = hitDDArrow(mouseX, mouseY, row);
        for (int a = 0; a < NUDGE_ARROWS.length; a++)
        {
            int ax = ddArrowX(a);
            int ay = rowY + (DD_ROW_H - CHROME_ARROW_H) / 2;
            gg.fill(ax, ay, ax + CHROME_ARROW_W, ay + CHROME_ARROW_H, a == hovered ? 0xFF606070 : 0xFF383848);
            WindowIcons.drawCoordArrow(gg, NUDGE_ARROWS[a], ax, ay, a == hovered);
        }
        gg.drawString(font, summary, ddArrowX(NUDGE_ARROWS.length) + 2, textY, 0xFFAAAAAA, false);
    }

    private void renderTabStrip(GuiGraphics gg, int mouseX, int mouseY)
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

            WindowIcons.drawTab(gg, tx, 0, tw, TAB_STRIP_H, true, true,
                tabs.get(i).tintColor);
            if (hov)
            {
                gg.fill(tx, 0, tx + tw, TAB_STRIP_H, 0x30FFFFFF);
            }
            if (active)
            {
                gg.fill(tx, 0, tx + tw, TAB_STRIP_H, 0x40FFFFFF);
                gg.fill(tx, TAB_STRIP_H - 1, tx + tw, TAB_STRIP_H, 0xFF707080);
            }
            int iconBoxSize = TAB_STRIP_H - 2;
            int iconBoxY = (TAB_STRIP_H - iconBoxSize) / 2;
            tabs.get(i).renderIcon(gg, tx + 2, iconBoxY, iconBoxSize);
            if (hov && tabs.size() > 1)
            {
                int closeSize = 5;
                int xx = tx + tw - closeSize - 2;
                int xy = (TAB_STRIP_H - closeSize) / 2;
                WindowIcons.draw(gg, WindowIcons.CLOSE, xx, xy, closeSize, closeSize, true);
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
            gg.fill(lax, 0, lax + TAB_ARROW_W, TAB_STRIP_H,
                lh ? 0xFF505060 : 0xFF252530);
            gg.fill(rax, 0, rax + TAB_ARROW_W, TAB_STRIP_H,
                rh ? 0xFF505060 : 0xFF252530);
            int leftColor = leftEnabled ? 0xFFFFFFFF : 0xFF606068;
            int rightColor = rightEnabled ? 0xFFFFFFFF : 0xFF606068;
            String lt = "<", rt = ">";
            int textH = 7;

            gg.drawString(font, lt, (int) (lax + (TAB_ARROW_W - font.width(lt)) / 2f), (int) ((TAB_STRIP_H - textH) / 2f), leftColor, false);
            gg.drawString(font, rt, (int) (rax + (TAB_ARROW_W - font.width(rt)) / 2f), (int) ((TAB_STRIP_H - textH) / 2f), rightColor, false);
        }

        mv.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private static int nudgeX(int arrow) { return arrow == 0 ? -1 : arrow == 1 ? 1 : 0; }
    private static int nudgeY(int arrow) { return arrow == 2 ? -1 : arrow == 3 ? 1 : 0; }

    public boolean mouseClicked(double mx, double my, int button)
    {
        if (closed || !initialized) return false;
        stopDragging();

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

            int chromeArrow = hitDDArrow(mx, my, CHROME_ROW);
            if (chromeArrow >= 0)
            {
                nubOffX += nudgeX(chromeArrow);
                nubOffY += nudgeY(chromeArrow);
                saveState();
                return true;
            }

            int swatch = hitDDTabColorSwatch(mx, my);
            if (swatch >= 0)
            {
                Tab active = activeTab();
                active.tintColor = TAB_TINT_PALETTE[swatch];
                WindowManager.setTabColor(active.stateKey, active.tintColor);
                return true;
            }

            int trashArrow = hasTrashRow() ? hitDDArrow(mx, my, TRASH_ROW) : -1;
            if (trashArrow >= 0)
            {
                TrashSlotCompat.nudgeSlot(nudgeX(trashArrow), nudgeY(trashArrow));
                return true;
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
                    grabbedTab = tabs.get(ti);
                    tabGrabStartMx = mx;
                    tabGrabStartMy = my;
                }
                return true;
            }
        }

        if (hitContent(mx, my))
        {
            clickContent(mx, my, button);
            return true;
        }
        return hitWindow(mx, my);
    }

    private void clickContent(double mx, double my, int button)
    {
        promoteToActive();
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        Tab tab = activeTab();
        AbstractContainerScreen<?> child = tab.child;

        if (withChild(tab, () -> InventoryProfilesCompat.mouseClicked(cmx, cmy, button))) return;

        boolean onTrashSlot = TrashSlotCompat.isOver(child, cmx, cmy);
        boolean wouldInteract = onTrashSlot || wouldChildInteract(mx, my);
        if (!onTrashSlot && ((AbstractContainerScreenAccessor) child).windowedguis$findSlot(cmx, cmy) == null)
        {
            WindowManager.markReplaceSource(this);
        }
        withChild(tab, () -> ChildInput.mouseClicked(child, cmx, cmy, button));

        if (closed || activeTab() != tab) return;
        if (!wouldInteract && !isChildScrolling() && !pinned && hitNaturalContent(mx, my))
        {
            beginMove(mx, my);
        }
    }

    private static boolean withChild(Tab tab, BooleanSupplier action)
    {
        boolean[] handled = new boolean[1];
        ScreenContext.run(tab, () ->
        {
            TrashSlotCompat.Token trashSlot = TrashSlotCompat.enter(tab.child);
            InventoryProfilesCompat.showButtons(tab.profileButtons);
            try
            {
                handled[0] = action.getAsBoolean();
            }
            catch (RuntimeException e)
            {
                WindowedGuisMod.LOGGER.error("{} failed", tab.child.getClass().getName(), e);
            }
            finally
            {
                InventoryProfilesCompat.showButtons(null);
                TrashSlotCompat.exit(trashSlot);
            }
        });
        return handled[0];
    }

    private boolean isChildScrolling()
    {
        return getChild() instanceof CreativeModeInventoryScreenAccessor creative && creative.windowedguis$isScrolling();
    }

    void promoteToActive()
    {
        AbstractContainerScreen<?> child = getChild();
        if (child != null) WindowManager.activate(child.getMenu());
    }

    Slot findSlotAt(double mx, double my)
    {
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        return ((AbstractContainerScreenAccessor) getChild()).windowedguis$findSlot(cmx, cmy);
    }

    void stopDragging()
    {
        dragMode = DragMode.NONE;
        grabbedTab = null;
        sliderDragging = false;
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
            grabbedTab = null;
            return true;
        }
        if (dragMode == DragMode.MOVE)
        {
            dragMode = DragMode.NONE;
            saveState();
            WindowManager.endDragMaybeMerge(this);
            return true;
        }
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        Tab tab = activeTab();
        if (tab == null) return false;
        promoteToActive();
        return withChild(tab, () -> ChildInput.mouseReleased(tab.child, cmx, cmy, button));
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
            if (moved >= DETACH_THRESHOLD && tabs.size() > 1)
            {
                int idx = tabs.indexOf(grabbedTab);
                dragMode = DragMode.NONE;
                grabbedTab = null;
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
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        Tab tab = activeTab();
        return withChild(tab, () -> ChildInput.mouseDragged(tab.child, cmx, cmy, button, dx / scale, dy / scale));
    }

    public boolean mouseScrolled(double mx, double my, double delta)
    {
        if (hitContent(mx, my))
        {
            double cmx = childX(mx);
            double cmy = childY(mx, my);
            Tab tab = activeTab();
            promoteToActive();
            if (withChild(tab, () -> InventoryProfilesCompat.mouseScrolled(cmx, cmy, delta))) return true;
            return withChild(tab, () -> ChildInput.mouseScrolled(tab.child, cmx, cmy, delta));
        }
        return false;
    }

    public boolean keyPressed(int key, int scancode, int mods)
    {
        Tab tab = activeTab();
        if (tab == null) return false;
        promoteToActive();
        return withChild(tab, () -> ScreenEventBridge.keyPressed(tab.child, key, scancode, mods));
    }

    public boolean keyReleased(int key, int scancode, int mods)
    {
        Tab tab = activeTab();
        return tab != null && withChild(tab, () -> ScreenEventBridge.keyReleased(tab.child, key, scancode, mods));
    }

    public boolean charTyped(char c, int mods)
    {
        Tab tab = activeTab();
        return tab != null && withChild(tab, () -> ScreenEventBridge.charTyped(tab.child, c, mods));
    }

    public void tick()
    {
        if (!initialized || closed) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || player.isRemoved()) return;

        Tab tab = activeTab();
        withChild(tab, () ->
        {
            tab.child.tick();
            return true;
        });
    }

    public void renderTooltipOnly(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (!initialized || closed) return;
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(contentX(), contentY(), 0.0);
        modelView.scale(scale, scale, 1.0f);
        modelView.translate(-activeTab().originX(), -hiddenRowsAbove(mouseX, mouseY), 0.0);
        RenderSystem.applyModelViewMatrix();
        int cmx = (int) Math.round(childX(mouseX));
        int cmy = (int) Math.round(childY(mouseX, mouseY));
        Tab tab = activeTab();
        try
        {
            withChild(tab, () ->
            {
                ((AbstractContainerScreenAccessor) tab.child).windowedguis$invokeRenderTooltip(gg, cmx, cmy);
                InventoryProfilesCompat.renderTooltips(gg);
                return true;
            });
        }
        finally
        {
            gg.flush();
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    public void close()
    {
        if (closed) return;
        closed = true;
        saveState();
        List<Tab> closing = new ArrayList<>(tabs);
        WindowManager.onWindowClosed(this);
        for (Tab t : closing) closeOnServer(t);
    }

    public void closeTab(int index)
    {
        if (index < 0 || index >= tabs.size()) return;
        if (tabs.size() == 1)
        {
            close();
            return;
        }
        closeOnServer(removeTab(index));
    }

    void discardTab(int index)
    {
        if (tabs.size() > 1)
        {
            Tab t = removeTab(index);
            WindowManager.deactivate(t.child.getMenu());
            t.removeChild();
            return;
        }
        if (closed) return;
        closed = true;
        saveState();
        WindowManager.onWindowClosed(this);
        dispose();
    }

    void dispose()
    {
        closed = true;
        for (Tab t : tabs)
        {
            WindowManager.deactivate(t.child.getMenu());
            t.removeChild();
        }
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
        clampToScreen(Minecraft.getInstance());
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

    private static void closeOnServer(Tab t)
    {
        AbstractContainerMenu menu = t.child.getMenu();
        WindowManager.deactivate(menu);
        WindowedGuisNet.sendCloseWindow(menu.containerId);
        t.removeChild();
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
        int minY = Taskbar.visibleHeight() + Math.round(Math.min(MAX_CHROME_RISE, Math.max(0, -nNubY())) * scale);
        int maxY = sh - 20;
        x = Math.max(minX, Math.min(maxX, x));
        y = Math.max(minY, Math.min(maxY, y));
    }
}
