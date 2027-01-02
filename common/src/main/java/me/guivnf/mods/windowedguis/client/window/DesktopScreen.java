package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TextComponent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.compat.ItemLists;
import me.guivnf.mods.windowedguis.compat.inventoryprofiles.InventoryProfilesCompat;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import me.guivnf.mods.windowedguis.mixin.accessor.MouseHandlerAccessor;
import me.guivnf.mods.windowedguis.mixin.accessor.RecipeBookComponentAccessor;
import net.minecraft.client.Minecraft;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

public class DesktopScreen extends AbstractContainerScreen<AbstractContainerMenu>
{
    private static final int NO_BUTTON = -1;
    private static final int FAR_AWAY = -9999;
    private static final int ATTACHMENT_SPACE = 24;

    private final List<Window> windows = new ArrayList<>();
    private final Tray tray = new Tray(this);
    private final SearchPopup search = new SearchPopup();
    private final RenamePopup rename = new RenamePopup();
    private final PeekView peek = new PeekView();
    private final SavedPixels bar = new SavedPixels();
    private Window focused;
    private Window pressed;
    private AbstractContainerMenu frontMenu;
    private boolean pendingHideAll;
    private boolean widgetsMixed;
    private boolean openedByKey;
    private static boolean clearBackground;
    private List<?> profileButtons;
    private int capturedButton = NO_BUTTON;

    public DesktopScreen(LocalPlayer player)
    {
        super(new EmptyMenu(), player.getInventory(), new TextComponent("WindowedGuis Desktop"));
        frontMenu = player.inventoryMenu;
    }

    @Override
    protected void renderBg(PoseStack pose, float partial, int mouseX, int mouseY) {}

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {}

    @Override
    public AbstractContainerMenu getMenu()
    {
        return WindowManager.isRenderingInWindow() ? menu : frontMenu;
    }

    public static boolean skipsBackground()
    {
        boolean skips = clearBackground;
        clearBackground = false;
        return skips;
    }

    void setFrontMenu(AbstractContainerMenu menu)
    {
        frontMenu = menu;
    }

    public Slot findSlotAt(double mx, double my)
    {
        Window window = Taskbar.wantsMouseAt(mx, my) || isOverPopup(mx, my) ? null : topAt(mx, my);
        return window == null ? null : window.findSlotAt(mx, my);
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ClickType type)
    {
        Window target = focused;
        for (Window window : windows)
        {
            if (slot != null && ownsSlot(window, slot)) target = window;
        }
        if (target == null) return;
        focus(target);
        target.promoteToActive();
        ((AbstractContainerScreenAccessor) target.getChild()).windowedguis$slotClicked(slot, slotId, button, type);
    }

    private static boolean ownsSlot(Window window, Slot slot)
    {
        return window.getChild().getMenu().slots.contains(slot)
            || ((AbstractContainerScreenAccessor) window.getChild()).windowedguis$getHoveredSlot() == slot;
    }

    @Override
    public GuiEventListener getFocused()
    {
        if (rename.isTyping()) return rename.box;
        if (search.isTyping()) return search.box;
        GuiEventListener own = super.getFocused();
        if (own != null || focused == null || focused.getChild() == null) return own;
        return hasFocusedTextInput(focused.getChild()) ? focused.getChild().getFocused() : null;
    }

    public List<Rect2i> getReservedAreas()
    {
        List<Rect2i> areas = OverlayWidgets.bounds(this);
        if (Taskbar.reservedSize() > 0) areas.add(Taskbar.bar().toRect());
        return areas;
    }

    boolean isAttached(Rect2i widget)
    {
        return widget.getX() + widget.getWidth() > leftPos && widget.getX() < leftPos + imageWidth
            && widget.getY() + widget.getHeight() > topPos - ATTACHMENT_SPACE
            && widget.getY() < topPos + imageHeight + ATTACHMENT_SPACE;
    }

    @Override
    public void onClose()
    {
        WindowManager.hideAll();
    }

    public List<Window> getWindows()
    {
        return windows;
    }

    public void addWindow(Window w)
    {
        windows.add(w);
        setFocusedWindow(w);
    }

    public Window getFocusedWindow()
    {
        return focused;
    }

    private void setFocusedWindow(Window w)
    {
        focused = w;
        if (w != null) w.promoteToActive();
    }

    public void removeWindow(Window w)
    {
        windows.remove(w);
        w.stopDragging();
        if (focused == w)
        {
            setFocusedWindow(windows.isEmpty() ? null : windows.get(windows.size() - 1));
        }
    }

    public void detachWindows()
    {
        windows.clear();
        focused = null;
    }

    public boolean isEmpty()
    {
        return windows.isEmpty();
    }

    public void focusWindow(Window w)
    {
        if (windows.remove(w))
        {
            windows.add(w);
            setFocusedWindow(w);
        }
    }

    private Window topAt(double mx, double my)
    {
        for (int i = windows.size() - 1; i >= 0; i--)
        {
            Window w = windows.get(i);
            if (w.hitWindow(mx, my)) return w;
        }
        return null;
    }

    Window dropTargetAt(Window moving, double mx, double my)
    {
        for (int i = windows.size() - 1; i >= 0; i--)
        {
            Window w = windows.get(i);
            if (w != moving && w.hitFrame(mx, my)) return w.isCreativeWindow() ? null : w;
        }
        return null;
    }

    public boolean isOverOwnArea(double mx, double my)
    {
        return Taskbar.wantsMouseAt(mx, my) || isOverPopup(mx, my) || topAt(mx, my) != null;
    }

    private boolean isOverPopup(double mx, double my)
    {
        return search.contains(mx, my) || rename.contains(mx, my);
    }

    boolean isSearching()
    {
        return search.isOpen();
    }

    void toggleSearch()
    {
        if (search.isOpen()) search.close();
        else search.open();
    }

    void rename(Window window)
    {
        rename.open(window);
    }

    void renderSearchResult(GuiGraphics gg, Slot slot)
    {
        search.renderSlot(gg, slot);
    }

    public boolean ownsMouse(double mx, double my)
    {
        return isMouseCaptured() || isOverOwnArea(mx, my);
    }

    public boolean isMouseCaptured()
    {
        return capturedButton != NO_BUTTON;
    }

    void setPressedWindow(Window w)
    {
        pressed = w;
    }

    private void focus(Window w)
    {
        if (w == null || focused == w) return;
        Window prev = focused;
        windows.remove(w);
        windows.add(w);
        setFocusedWindow(w);
        if (prev != null) prev.closeDropdown();
    }

    @Override
    protected void init()
    {
        width = Taskbar.workArea().right();
        height = Taskbar.workArea().bottom();
        super.init();
        WindowManager.restoreHidden(this);
        scheduleWidgetSeparation();
    }

    void scheduleWidgetSeparation()
    {
        widgetsMixed = true;
    }

    private void followTaskbar()
    {
        Area space = Taskbar.workArea();
        if (Taskbar.isResizing() || width == space.right() && height == space.bottom()) return;
        resize(minecraft, Taskbar.screenWidth(), Taskbar.screenHeight());
    }

    private void separateWidgets()
    {
        if (!widgetsMixed) return;
        widgetsMixed = false;
        ItemLists.lookAgainSoon();
        OverlayWidgets.removeStacked(this);
        TrashSlotCompat.afterInit(this);
        profileButtons = InventoryProfilesCompat.createDesktopButtons(this);
        OverlayWidgets.rememberBounds(this);
        for (Window window : WindowManager.getAllOpenWindows())
        {
            for (Tab tab : window.getTabs()) OverlayWidgets.separate(this, tab.child);
        }
    }

    private void showProfileButtons(boolean clickable)
    {
        InventoryProfilesCompat.showDesktopButtons(profileButtons, tray.profileButtonX(), tray.profileButtonY(), clickable);
    }

    private static void withCursor(boolean visible, Runnable action)
    {
        MouseHandlerAccessor mouse = (MouseHandlerAccessor) Minecraft.getInstance().mouseHandler;
        double x = mouse.windowedguis$getXpos();
        double y = mouse.windowedguis$getYpos();
        if (!visible)
        {
            mouse.windowedguis$setXpos(FAR_AWAY);
            mouse.windowedguis$setYpos(FAR_AWAY);
        }
        try
        {
            action.run();
        }
        finally
        {
            mouse.windowedguis$setXpos(x);
            mouse.windowedguis$setYpos(y);
        }
    }

    void withFrameOf(AbstractContainerScreen<?> child, Runnable action)
    {
        AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) child;
        int left = leftPos;
        int top = topPos;
        int frameWidth = imageWidth;
        int frameHeight = imageHeight;
        leftPos = frame.windowedguis$getLeftPos();
        topPos = frame.windowedguis$getTopPos();
        imageWidth = frame.windowedguis$getImageWidth();
        imageHeight = frame.windowedguis$getImageHeight();
        try
        {
            action.run();
        }
        finally
        {
            leftPos = left;
            topPos = top;
            imageWidth = frameWidth;
            imageHeight = frameHeight;
        }
    }

    private void withoutFrame(Runnable action)
    {
        int top = topPos;
        topPos = FAR_AWAY;
        try
        {
            action.run();
        }
        finally
        {
            topPos = top;
        }
    }

    private List<PixelArea> coveredBar()
    {
        if (Taskbar.reservedSize() == 0) return List.of();
        Area area = Taskbar.bar();
        boolean covered = peek.isVisible() || windows.stream().anyMatch(window -> window.outerArea().overlap(area) > 0 || trashSlotCovers(window, area));
        return covered ? List.of(PixelArea.of(area)) : List.of();
    }

    private static boolean trashSlotCovers(Window window, Area area)
    {
        Area slot = TrashDock.area(window);
        return slot != null && slot.overlap(area) > 0;
    }

    private static void clearDepth()
    {
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partial)
    {
        GuiGraphics gg = new GuiGraphics(pose);
        followTaskbar();
        separateWidgets();
        peek.captureWorld(gg);
        Taskbar.update(mouseX, mouseY, search.isTyping());
        TrashDock.update(windows);
        tray.layout(profileButtons != null && !profileButtons.isEmpty());

        boolean taskbarCovers = Taskbar.wantsMouseAt(mouseX, mouseY);
        boolean popupCovers = isOverPopup(mouseX, mouseY);
        Window hovered = taskbarCovers || popupCovers || peek.isActive() ? null : topAt(mouseX, mouseY);
        boolean mouseInEmptyDesktop = !taskbarCovers && !popupCovers && !peek.isActive() && hovered == null;
        int overlayMx = mouseInEmptyDesktop ? mouseX : FAR_AWAY;
        int overlayMy = mouseInEmptyDesktop ? mouseY : FAR_AWAY;

        showProfileButtons(mouseInEmptyDesktop);
        withCursor(mouseInEmptyDesktop, () ->
        {
            clearBackground = true;
            renderBackground(pose);
            clearBackground = false;
            if (Taskbar.reservedSize() > 0) Taskbar.renderBackground(gg);
            clearDepth();
            OverlayWidgets.hideDuring(this, () -> withoutFrame(() -> super.render(pose, overlayMx, overlayMy, partial)));
        });
        if (ItemLists.lookAgain(Taskbar.workArea())) windows.forEach(Window::avoidItemLists);
        OverlayWidgets.render(this, gg, overlayMx, overlayMy, partial);
        List<PixelArea> covered = coveredBar();
        gg.flush();
        bar.save(covered);
        clearDepth();

        for (int i = 0; i < windows.size(); i++)
        {
            if (i > 0) clearDepth();
            Window w = windows.get(i);

            boolean canSeeMouse = mouseInEmptyDesktop || w == hovered || w.getChild() instanceof InventoryScreen;
            if (ShiftTarget.is(w)) w.renderShiftTarget(gg);
            int mx = canSeeMouse ? mouseX : FAR_AWAY;
            int my = canSeeMouse ? mouseY : FAR_AWAY;
            w.render(gg, mx, my, partial);
            w.renderRefusal(gg);
        }
        clearDepth();
        TrashDock.renderDragged(gg, mouseX, mouseY);
        showProfileButtons(mouseInEmptyDesktop);
        hoveredSlot = hovered == null
            ? null
            : ((AbstractContainerScreenAccessor) hovered.getChild()).windowedguis$getHoveredSlot();

        for (Window w : windows)
        {
            if (!WindowManager.isDragTarget(w)) continue;
            clearDepth();
            w.renderDropHighlight(gg);
        }

        clearDepth();
        WindowSnap.render(gg);
        peek.renderWorld(gg, gg.guiWidth(), gg.guiHeight());
        gg.flush();
        covered.forEach(bar::restore);

        clearDepth();
        if (Taskbar.reservedSize() == 0) Taskbar.renderBackground(gg);
        Taskbar.render(gg, mouseX, mouseY, focused);
        tray.render(gg, mouseX, mouseY, partial);

        clearDepth();
        search.render(gg, mouseX, mouseY, partial);
        rename.render(gg, mouseX, mouseY, partial);

        clearDepth();
        if (taskbarCovers)
        {
            Taskbar.renderTooltip(gg, mouseX, mouseY);
        }
        else if (hovered != null)
        {
            WindowManager.beginFinalTooltipPass();
            try
            {
                hovered.renderTooltipOnly(gg, mouseX, mouseY);
            }
            finally
            {
                WindowManager.endFinalTooltipPass();
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button)
    {
        pressed = null;
        if (rename.mouseClicked(mx, my, button) || search.mouseClicked(mx, my, button)) return true;
        if (Taskbar.wantsMouseAt(mx, my))
        {
            capturedButton = button;
            if (Taskbar.mouseClicked(mx, my, button)) return true;
        }

        if (tray.mouseClicked(mx, my, button) || peek.isActive()) return true;

        Window onTop = tray.contains(mx, my) ? null : topAt(mx, my);
        if (onTop == null)
        {
            if (OverlayWidgets.mouseClicked(this, mx, my, button)) return true;
            pressed = focused;
            return false;
        }
        capturedButton = button;
        pressed = onTop;
        focus(onTop);
        WindowManager.setPointerOverDesktop(false);
        try { return onTop.mouseClicked(mx, my, button); }
        finally { WindowManager.setPointerOverDesktop(true); }
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button)
    {
        Window target = pressed;
        if (button == capturedButton) capturedButton = NO_BUTTON;
        if (!isMouseCaptured()) pressed = null;
        if (Taskbar.mouseReleased(mx, my, button) || button == 0 && TrashDock.mouseReleased()) return true;
        if (!windows.contains(target)) return false;
        WindowManager.setPointerOverDesktop(!isOverOwnArea(mx, my));
        try
        {
            boolean used = target.mouseReleased(mx, my, button);
            return Taskbar.dropHeldItem(mx, my, button) || used;
        }
        finally
        {
            WindowManager.setPointerOverDesktop(true);
            if (focused != null) focused.promoteToActive();
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy)
    {
        if (Taskbar.isResizing()
            && Taskbar.mouseDragged(mx, my, button)) return true;
        if (TrashDock.mouseDragged(mx, my, windows)) return true;
        return windows.contains(pressed) && pressed.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta)
    {
        Window hit = isOverPopup(mx, my) || peek.isActive() ? null : topAt(mx, my);
        return hit != null && hit.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int mods)
    {
        Minecraft mc = Minecraft.getInstance();
        if (rename.keyPressed(key, scancode, mods) || search.keyPressed(key, scancode, mods)) return true;
        if (!isTypingInWindow() && useKey(key, scancode)) return true;

        if (key == GLFW.GLFW_KEY_ESCAPE)
        {
            WindowedGuisMod.debug("[WG] keyPressed Esc windows={} (deferring hideAll)", windows.size());
            pendingHideAll = true;
            return true;
        }

        if (mc.options.keyInventory.matches(key, scancode))
        {
            if (isTypingInWindow()
                && focused.keyPressed(key, scancode, mods))
            {
                return true;
            }
            WindowedGuisMod.debug("[WG] keyPressed E windows={} (deferring hideAll)", windows.size());
            pendingHideAll = true;
            return true;
        }

        Window target = keyTarget();
        return target != null && target.keyPressed(key, scancode, mods);
    }

    private boolean isTypingInWindow()
    {
        return focused != null && hasFocusedTextInput(focused.getChild());
    }

    private boolean useKey(int key, int scancode)
    {
        if (WindowKeys.PEEK.matches(key, scancode)) peek.setHeld(true);
        else if (WindowKeys.SEARCH.matches(key, scancode))
        {
            openedByKey = true;
            toggleSearch();
        }
        else if (WindowKeys.TIDY.matches(key, scancode)) WindowManager.tidy();
        else if (WindowKeys.DEPOSIT.matches(key, scancode)) Transfers.deposit();
        else if (WindowKeys.RESTOCK.matches(key, scancode)) Transfers.restock();
        else return false;
        return true;
    }

    private Window keyTarget()
    {
        if (isTypingInWindow()) return focused;
        double mx = Window.pointerX();
        double my = Window.pointerY();
        Window hovered = Taskbar.wantsMouseAt(mx, my) ? null : topAt(mx, my);
        return hovered != null ? hovered : focused;
    }

    private static boolean hasFocusedTextInput(AbstractContainerScreen<?> child)
    {
        if (child == null) return false;
        GuiEventListener listener = child.getFocused();
        if (listener instanceof RecipeBookComponentAccessor book)
        {
            if (!((RecipeBookComponent) listener).isVisible()) return false;
            listener = book.windowedguis$getSearchBox();
        }
        return listener instanceof EditBox box && box.isFocused() && box.isVisible();
    }

    @Override
    public boolean keyReleased(int key, int scancode, int mods)
    {
        if (WindowKeys.PEEK.matches(key, scancode)) peek.setHeld(false);
        if (rename.isTyping() || search.isTyping()) return true;
        Window target = keyTarget();
        return target != null && target.keyReleased(key, scancode, mods);
    }

    @Override
    public boolean charTyped(char c, int mods)
    {
        if (openedByKey)
        {
            openedByKey = false;
            return true;
        }
        if (rename.charTyped(c, mods) || search.charTyped(c, mods)) return true;
        return focused != null && focused.charTyped(c, mods);
    }

    @Override
    protected void containerTick()
    {
        if (pendingHideAll)
        {
            pendingHideAll = false;
            WindowedGuisMod.debug("[WG] tick running deferred hideAll");
            WindowManager.hideAll();
            return;
        }
        windows.removeIf(Window::isClosed);
        WindowManager.getMinimized().removeIf(Window::isClosed);
        if (windows.isEmpty()
            && WindowManager.getMinimized().isEmpty()
            && WindowManager.getCurrentDesktopOrNull() == this)
        {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        search.tick();
        rename.tick();
        openedByKey = false;
        for (Window w : new ArrayList<>(windows)) w.tick();

        for (Window w : new ArrayList<>(WindowManager.getMinimized())) w.tick();

        WindowStatePersistence.flushIfDirty();
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    @Override
    public void removed()
    {
        WindowManager.cancelDrag();
        TrashDock.cancelDrag();
        peek.setHeld(false);
        peek.release();
        bar.release();
        List<Window> copy = new ArrayList<>(windows);
        windows.clear();
        focused = null;
        for (Window w : copy)
        {
            w.stopDragging();
            w.closeDropdown();
            WindowManager.stashHidden(w);
        }
        WindowManager.onDesktopRemoved(this);
    }
}
