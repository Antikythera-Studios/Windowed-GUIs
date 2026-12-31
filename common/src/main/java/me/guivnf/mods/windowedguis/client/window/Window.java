package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge;
import me.guivnf.mods.windowedguis.compat.inventoryprofiles.InventoryProfilesCompat;
import me.guivnf.mods.windowedguis.config.PreviewSnapshot;
import me.guivnf.mods.windowedguis.config.WindowedGuisConfig;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import me.guivnf.mods.windowedguis.mixin.accessor.CreativeModeInventoryScreenAccessor;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class Window
{
    private static final int MAX_WIDGET_DEPTH = 4;
    private static final int FAR_AWAY = -10000;
    private static final int MAX_CHROME_RISE = 40;
    private static final SavedPixels UNDER_WINDOW = new SavedPixels();
    private static final int MIN_VISIBLE = 40;
    private static final int MIN_VISIBLE_BOTTOM = 20;
    private static final int NOT_SHIFTED = Integer.MIN_VALUE;
    private static final int NUB_REST = -3;
    private static final int NUB_SNAP = 5;
    private static final int NUB_DRAG_START = 3;
    private static final int NUB_DISTANCE = 24;
    private static final long REFUSAL_MS = 350;
    private static final int REFUSAL_TINT = 0xFFFF5A5A;
    static final int BTN = 9;
    static final int BTN_GAP = 2;
    static final float MIN_SCALE = 0.5f;
    static final float MAX_SCALE = 3.0f;

    static final int TAB_STRIP_H = 14;
    static final int DETACH_THRESHOLD = 12;
    static final int TAB_ARROW_W = 10;
    private static final int TAB_CLOSE_MARGIN = 2;
    private static final long DOUBLE_CLICK_MS = 300;

    public static int maxVisibleTabs() {
        return WindowedGuisConfig.maxVisibleTabs;
    }

    private enum DragMode { NONE, MOVE, TAB_GRAB, BUTTONS }

    private final List<Tab> tabs = new ArrayList<>();
    private int activeIndex = 0;

    private int x;
    private int y;
    private int unshiftedX;
    private int shiftedX = NOT_SHIFTED;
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
    private boolean guarded;
    private long refusedAt = Long.MIN_VALUE;
    private boolean buttonsMoved;
    private WindowPlacement.Spot foundSpot;
    private boolean minimized;
    private final WindowOptionsMenu optionsMenu = new WindowOptionsMenu(this);
    private int tabScrollIndex;

    private int nubOffX = NUB_REST;
    private int nubOffY = 0;

    private int previewFramesUntilCapture = 4;

    private long lastClickMs;
    private double lastClickX;
    private double lastClickY;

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

    int naturalW() { return activeTab().naturalW; }
    int naturalH()
    {
        InventoryCrop crop = activeTab().crop();
        return crop == null ? activeTab().naturalH : crop.height();
    }

    public void initialize(Minecraft mc)
    {
        for (Tab t : tabs) t.initOnce(mc);

        if (!initialized)
        {
            WindowState saved = WindowStatePersistence.state(activeTab().savedKey);
            if (saved != null)
            {
                x = saved.x();
                y = saved.y();
                scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, saved.scale()));
                pinned = saved.pinned();
                guarded = saved.guarded();
                nubOffX = saved.nubOffX();
                nubOffY = saved.nubOffY();
            }
            else
            {
                WindowPlacement.Spot spot = WindowPlacement.findSpot(this, WindowManager.getAllOpenWindows());
                x = spot.x();
                y = spot.y();
                foundSpot = spot;
            }
            clampToScreen();
            makeRoomAtLeft();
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

    int optionsBtnX() { return x + (int) Math.round(nOptionsBtnX() * scale); }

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
        return hitFrame(mx, my) || hitNub(mx, my) || optionsMenu.contains(mx, my)
            || TrashDock.contains(this, mx, my) || hitContent(mx, my);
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
        if (activeTab().refit(mc))
        {
            clampToScreen();
            makeRoomAtLeft();
        }
        activeTab().refreshProfileButtons();
        activeTab().updateCrop();

        if (hasMultipleTabs())
        {
            renderTabStrip(gg, mouseX, mouseY);
        }

        renderContent(gg, mouseX, mouseY, partial);

        if (previewFramesUntilCapture > 0 && --previewFramesUntilCapture == 0)
        {
            PreviewSnapshot.captureIfMissing(getChild().getClass(), contentX(), contentY(), contentW(), contentH());
        }

        TrashDock.render(this, gg, mouseX, mouseY);
        renderChromeNub(gg, mouseX, mouseY);
        optionsMenu.render(gg, mouseX, mouseY);
    }

    void renderPreview(GuiGraphics gg, int previewX, int previewY, float previewScale)
    {
        int ownX = x;
        int ownY = y;
        float ownScale = scale;
        x = previewX;
        y = previewY;
        scale = previewScale;
        try
        {
            activeTab().updateCrop();
            renderContent(gg, FAR_AWAY, FAR_AWAY, 0f);
        }
        finally
        {
            x = ownX;
            y = ownY;
            scale = ownScale;
        }
    }

    private void renderContent(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translate(contentX(), contentY(), 0.0f);
        modelView.scale(scale, scale, 1.0f);
        modelView.translate((float) (-activeTab().originX()), 0.0f, 0.0f);
        RenderSystem.applyModelViewMatrix();

        int cmx = (int) Math.round(childX(mouseX));
        int cmy = (int) Math.round(childY(mouseX, mouseY));

        dimAsDragSource();

        InventoryCrop crop = activeTab().crop();
        PixelArea visible = crop == null ? null
            : framePixels(-InventoryCrop.FAR_OUT, crop.cut(), -InventoryCrop.FAR_OUT, InventoryCrop.FAR_OUT);
        List<PixelArea> covered = crop == null ? List.of() : coveredAreas(crop);
        boolean restoring = crop != null && (crop.seeThrough() || WindowManager.isDragSource(this));
        if (restoring) UNDER_WINDOW.save(covered);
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
            modelView.popMatrix();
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
            if (restoring) UNDER_WINDOW.restore(area);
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
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translate((float) originX, (float) originY, 0.0f);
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
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    void renderDropHighlight(GuiGraphics gg)
    {
        Sprite.DROP_TARGET.draw(gg, new Area(x, frameTop(), outerWidth(), y + outerHeight() - frameTop()));
    }

    void renderShiftTarget(GuiGraphics gg)
    {
        Sprite.SHIFT_TARGET.draw(gg, new Area(x, frameTop(), outerWidth(), y + outerHeight() - frameTop()).grown(2));
    }

    private boolean renderButtonsTooltip(GuiGraphics gg, int mouseX, int mouseY)
    {
        if (optionsMenu.isOpen() || !hitOptionsBtn(mouseX, mouseY)) return false;
        if (dragMode == DragMode.BUTTONS) return true;
        gg.renderComponentTooltip(Minecraft.getInstance().font, List.of(Component.translatable("windowedguis.window.options"),
            Component.translatable("windowedguis.window.options.hint").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        return true;
    }

    void refuse()
    {
        refusedAt = Util.getMillis();
    }

    void renderRefusal(GuiGraphics gg)
    {
        if (Util.getMillis() - refusedAt >= REFUSAL_MS || refusedAt == Long.MIN_VALUE) return;
        Area area = new Area(x, frameTop(), outerWidth(), y + outerHeight() - frameTop()).grown(2);
        Sprite.SHIFT_TARGET.draw(gg, area.x(), area.y(), area.width(), area.height(), 0, 0, REFUSAL_TINT);
    }

    private void renderChromeNub(GuiGraphics gg, int mouseX, int mouseY)
    {
        boolean optionsHover = hitOptionsBtn(mouseX, mouseY) || optionsMenu.isOpen();
        boolean minHover     = hitMinimizeBtn(mouseX, mouseY);
        boolean closeHover   = hitCloseBtn(mouseX, mouseY);

        Matrix4fStack chromeMv = RenderSystem.getModelViewStack();
        chromeMv.pushMatrix();
        chromeMv.translate(x, y, 0.0f);
        chromeMv.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();

        if (!WindowedGuisConfig.transparentChromeBg)
        {
            Sprite.WINDOW_CHROME.draw(gg, nNubX(), nNubY(), NUB_W, NUB_H, 0, nubMergesDown() ? 1 : 0, activeTab().tintColor);
        }
        if (WindowedGuisConfig.showOptionsBtn) WindowButton.OPTIONS.draw(gg, nOptionsBtnX(), nOptionsBtnY(), BTN, optionsHover);
        if (WindowedGuisConfig.showMinimizeBtn) WindowButton.MINIMIZE.draw(gg, nMinBtnX(), nMinBtnY(), BTN, minHover);
        if (WindowedGuisConfig.showCloseBtn) WindowButton.CLOSE.draw(gg, nCloseBtnX(), nCloseBtnY(), BTN, closeHover);

        chromeMv.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private boolean hitTabClose(int index, double mx, double my)
    {
        int visible = index - tabScrollIndex;
        double left = x + (nTabStart(visible) + nTabWidthAt(visible) - BTN - TAB_CLOSE_MARGIN) * (double) scale;
        double top = y + ((TAB_STRIP_H - BTN) / 2 - TAB_STRIP_H) * (double) scale;
        return mx >= left && mx < left + BTN * scale && my >= top && my < top + BTN * scale;
    }

    private static void renderTabArrow(GuiGraphics gg, int x, int column, boolean enabled, boolean hovered)
    {
        Sprite.TAB.draw(gg, x, 0, TAB_ARROW_W, TAB_STRIP_H, 0, enabled && hovered ? 1 : 0, Sprite.NO_TINT);
        Sprite.ARROWS.draw(gg, x + (TAB_ARROW_W - Sprite.ARROWS.width) / 2, (TAB_STRIP_H - Sprite.ARROWS.height) / 2, column, enabled ? 0 : 1);
    }

    private void renderTabStrip(GuiGraphics gg, int mouseX, int mouseY)
    {
        clampTabScroll();
        int hovered = hitTab(mouseX, mouseY);
        int count = visibleTabCount();
        boolean leftHover = hitTabLeftArrow(mouseX, mouseY);
        boolean rightHover = hitTabRightArrow(mouseX, mouseY);

        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.translate(x, (float) (y - TAB_STRIP_H * (double) scale), 0.0f);
        mv.scale(scale, scale, 1.0f);
        RenderSystem.applyModelViewMatrix();

        for (int v = 0; v < count; v++)
        {
            int i = tabScrollIndex + v;
            int tx = nTabStart(v);
            int tw = nTabWidthAt(v);
            boolean active = (i == activeIndex);
            boolean hov = (i == hovered);

            Sprite.TAB.draw(gg, tx, 0, tw, TAB_STRIP_H, 0, active ? 2 : hov ? 1 : 0, tabs.get(i).tintColor);
            int iconBoxSize = TAB_STRIP_H - 2;
            int iconBoxY = (TAB_STRIP_H - iconBoxSize) / 2;
            tabs.get(i).renderIcon(gg, tx + 2, iconBoxY, iconBoxSize);
            if (hov && tabs.size() > 1)
            {
                WindowButton.CLOSE.draw(gg, tx + tw - BTN - TAB_CLOSE_MARGIN, (TAB_STRIP_H - BTN) / 2, BTN, hitTabClose(i, mouseX, mouseY));
            }
        }

        if (tabsOverflow())
        {
            renderTabArrow(gg, nTabLeftArrowX(), 0, tabScrollIndex > 0, leftHover);
            renderTabArrow(gg, nTabRightArrowX(), 1, tabScrollIndex < tabs.size() - maxVisibleTabs(), rightHover);
        }

        mv.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    public boolean mouseClicked(double mx, double my, int button)
    {
        if (closed || !initialized) return false;
        stopDragging();

        if (optionsMenu.mouseClicked(mx, my)) return true;

        if (hitCloseBtn(mx, my))
        {
            close();
            return true;
        }
        if (button == 0 && hitOptionsBtn(mx, my))
        {
            grabButtons(mx, my);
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
                if (hitTabClose(ti, mx, my))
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

        if (TrashDock.mouseClicked(this, mx, my, button)) return true;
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

        if (TrashDock.useMouseKey(this, button)) return;
        boolean wouldInteract = wouldChildInteract(mx, my);
        if (((AbstractContainerScreenAccessor) child).windowedguis$findSlot(cmx, cmy) == null)
        {
            WindowManager.markReplaceSource(this);
        }
        withChild(tab, () -> ShiftTarget.whileClicking(() -> ChildInput.mouseClicked(child, cmx, cmy, button)));

        if (closed || activeTab() != tab) return;
        if (childWidgetUnderCursor(mx, my) || isChildScrolling() || !hitNaturalContent(mx, my)) return;
        if (button == 0 && isDoubleClick(mx, my)) WindowManager.getOrCreateDesktop().rename(this);
        else if (!pinned && !wouldInteract) beginMove(mx, my);
    }

    private boolean isDoubleClick(double mx, double my)
    {
        long now = Util.getMillis();
        boolean twice = now - lastClickMs < DOUBLE_CLICK_MS && Math.hypot(mx - lastClickX, my - lastClickY) < 3;
        lastClickMs = twice ? 0 : now;
        lastClickX = mx;
        lastClickY = my;
        return twice;
    }

    private static boolean withChild(Tab tab, BooleanSupplier action)
    {
        boolean[] handled = new boolean[1];
        ScreenContext.run(tab, () ->
        {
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
        optionsMenu.stopSliding();
        WindowSnap.clear();
    }

    private void grabButtons(double mx, double my)
    {
        dragMode = DragMode.BUTTONS;
        buttonsMoved = false;
        dragOffX = frameX(mx) - nubOffX;
        dragOffY = frameY(my) - nubOffY;
    }

    private void moveButtons(double mx, double my)
    {
        int movedX = (int) Math.round(frameX(mx) - dragOffX);
        int movedY = (int) Math.round(frameY(my) - dragOffY);
        if (!buttonsMoved && Math.hypot(movedX - nubOffX, movedY - nubOffY) < NUB_DRAG_START) return;
        buttonsMoved = true;
        optionsMenu.close();
        int leftRest = NUB_W - naturalW() - NUB_REST;
        nubOffX = Mth.clamp(movedX, -naturalW(), NUB_W);
        nubOffY = Mth.clamp(movedY, -NUB_DISTANCE, naturalH() - chromeAttachY() + NUB_H);
        if (Screen.hasShiftDown()) return;
        if (Math.abs(nubOffY) <= NUB_SNAP) nubOffY = 0;
        if (Math.abs(nubOffX - NUB_REST) <= NUB_SNAP) nubOffX = NUB_REST;
        else if (Math.abs(nubOffX - leftRest) <= NUB_SNAP) nubOffX = leftRest;
    }

    int besideButtons(int wanted, int width)
    {
        int left = nNubX() - NUB_PAD;
        int right = nNubX() + NUB_W + NUB_PAD;
        boolean clear = nNubY() >= 0 || nNubY() + NUB_H <= -width || wanted + width <= left || wanted >= right;
        if (clear) return wanted;
        boolean fitsLeft = left - width >= 0;
        boolean fitsRight = right + width <= naturalW();
        if (fitsLeft && (!fitsRight || wanted + width - left <= right - wanted)) return left - width;
        return fitsRight ? right : wanted;
    }

    private void beginMove(double mx, double my)
    {
        dragMode = DragMode.MOVE;
        dragOffX = mx - x;
        dragOffY = my - y;
    }

    public boolean mouseReleased(double mx, double my, int button)
    {
        if (optionsMenu.stopSliding())
        {
            saveState();
            return true;
        }
        if (dragMode == DragMode.TAB_GRAB)
        {
            dragMode = DragMode.NONE;
            grabbedTab = null;
            return true;
        }
        if (dragMode == DragMode.BUTTONS)
        {
            dragMode = DragMode.NONE;
            if (buttonsMoved) saveState();
            else optionsMenu.toggle();
            return true;
        }
        if (dragMode == DragMode.MOVE)
        {
            stopDragging();
            saveState();
            WindowManager.endDragMaybeMerge(this);
            return true;
        }
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        Tab tab = activeTab();
        if (tab == null) return false;
        promoteToActive();
        return withChild(tab, () -> ShiftTarget.whileClicking(() -> ChildInput.mouseReleased(tab.child, cmx, cmy, button)));
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy)
    {
        if (optionsMenu.slideTo(mx)) return true;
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
        if (dragMode == DragMode.BUTTONS)
        {
            if (!pinned) moveButtons(mx, my);
            return true;
        }
        if (dragMode == DragMode.MOVE)
        {
            x = (int) Math.round(mx - dragOffX);
            y = (int) Math.round(my - dragOffY);
            clampToScreen();
            snapToOthers();
            WindowManager.updateDragHover(this, mx, my);
            return true;
        }
        if (!isActive()) return false;
        double cmx = childX(mx);
        double cmy = childY(mx, my);
        Tab tab = activeTab();
        return withChild(tab, () -> ShiftTarget.whileClicking(
            () -> ChildInput.mouseDragged(tab.child, cmx, cmy, button, dx / scale, dy / scale)));
    }

    private void snapToOthers()
    {
        WindowSnap.clear();
        if (!WindowedGuisConfig.snapWindows || Screen.hasAltDown()) return;
        WindowPlacement.Spot spot = WindowSnap.snap(this, x, y, WindowManager.getAllOpenWindows());
        x = spot.x();
        y = spot.y();
    }

    public boolean mouseScrolled(double mx, double my, double dx, double delta)
    {
        if (hitContent(mx, my))
        {
            double cmx = childX(mx);
            double cmy = childY(mx, my);
            Tab tab = activeTab();
            promoteToActive();
            if (withChild(tab, () -> InventoryProfilesCompat.mouseScrolled(cmx, cmy, delta))) return true;
            return withChild(tab, () -> ChildInput.mouseScrolled(tab.child, cmx, cmy, dx, delta));
        }
        return false;
    }

    public boolean keyPressed(int key, int scancode, int mods)
    {
        Tab tab = activeTab();
        if (tab == null) return false;
        promoteToActive();
        return withChild(tab, () -> TrashDock.duringKey(this, pointerX(), pointerY(),
            () -> ScreenEventBridge.keyPressed(tab.child, key, scancode, mods)));
    }

    static double pointerX()
    {
        Minecraft mc = Minecraft.getInstance();
        return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
    }

    static double pointerY()
    {
        Minecraft mc = Minecraft.getInstance();
        return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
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
        if (optionsMenu.renderTooltip(gg, mouseX, mouseY) || renderButtonsTooltip(gg, mouseX, mouseY) || TrashDock.renderTooltip(this, gg, mouseX, mouseY)) return;
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translate(contentX(), contentY(), 0.0f);
        modelView.scale(scale, scale, 1.0f);
        modelView.translate((float) (-activeTab().originX()), (float) (-hiddenRowsAbove(mouseX, mouseY)), 0.0f);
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
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    public void close()
    {
        if (closed) return;
        closed = true;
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
        clampToScreen();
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

    void saveState()
    {
        Tab tab = activeTab();
        if (!initialized || tab == null) return;
        WindowStatePersistence.setState(tab.savedKey, new WindowState(x, y, scale, pinned, guarded, nubOffX, nubOffY));
    }

    void resetToDefault()
    {
        scale = 1.0f;
        pinned = false;
        guarded = false;
        nubOffX = NUB_REST;
        nubOffY = 0;
        activeTab().paint(Sprite.NO_TINT);
        TrashDock.forgetSpot(this);
        WindowStatePersistence.forgetState(activeTab().savedKey);
        WindowPlacement.Spot spot = WindowPlacement.findSpot(this, WindowManager.getAllOpenWindows());
        setPosition(spot.x(), spot.y());
    }

    public void closeDropdown()
    {
        optionsMenu.close();
    }

    void avoidItemLists()
    {
        boolean untouched = foundSpot != null && x == foundSpot.x() && y == foundSpot.y() && dragMode == DragMode.NONE;
        if (!untouched) return;
        foundSpot = WindowPlacement.findSpot(this, WindowManager.getAllOpenWindows());
        setPosition(foundSpot.x(), foundSpot.y());
    }

    int x() { return x; }
    int y() { return y; }
    float scale() { return scale; }
    boolean isPinned() { return pinned; }
    boolean isGuarded() { return guarded; }
    double frameX(double mx) { return (mx - x) / scale; }
    double frameY(double my) { return (my - y) / scale; }
    int buttonsBottom() { return y + Math.round((nNubY() + NUB_H) * scale); }

    void setScale(float value)
    {
        scale = value;
        clampToScreen();
    }

    void togglePinned()
    {
        pinned = !pinned;
        saveState();
    }

    void setGuarded(boolean value)
    {
        if (guarded == value) return;
        guarded = value;
        if (guarded && ShiftTarget.is(this)) ShiftTarget.toggle(this);
        saveState();
    }

    public void setPosition(int newX, int newY)
    {
        x = newX;
        y = newY;
        clampToScreen();
    }

    int chromeRise()
    {
        return Math.round(Math.min(MAX_CHROME_RISE, Math.max(0, -nNubY())) * scale);
    }

    int topRise()
    {
        return Math.max(chromeRise(), y - frameTop());
    }

    int leftReach()
    {
        return Math.round(activeTab().originX() * scale);
    }

    Area outerArea()
    {
        return new Area(x, y - topRise(), outerWidth(), outerHeight() + topRise());
    }

    Area reachedArea()
    {
        return new Area(x - leftReach(), y - topRise(), leftReach() + outerWidth(), outerHeight() + topRise());
    }

    Component label()
    {
        return activeTab().label();
    }

    void moveTo(int newX, int newY)
    {
        shiftedX = NOT_SHIFTED;
        setPosition(newX, newY);
        saveState();
    }

    boolean isPlaced()
    {
        return initialized && !closed;
    }

    private void makeRoomAtLeft()
    {
        if (x == shiftedX) x = unshiftedX;
        shiftedX = NOT_SHIFTED;
        int needed = Math.round(activeTab().originX() * scale);
        Area space = Taskbar.workArea();
        int room = Math.min(space.x() + needed, space.right() - outerWidth());
        if (needed == 0 || x >= room) return;
        unshiftedX = x;
        shiftedX = room;
        x = room;
    }

    private void clampToScreen()
    {
        Area space = Taskbar.workArea();
        int minY = space.y() + chromeRise();
        x = Mth.clamp(x, space.x() + MIN_VISIBLE - outerWidth(), space.right() - MIN_VISIBLE);
        y = Math.max(minY, Math.min(space.bottom() - MIN_VISIBLE_BOTTOM, y));
    }
}
