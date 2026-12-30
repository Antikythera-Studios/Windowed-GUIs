package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge;
import me.guivnf.mods.windowedguis.compat.trashslot.TrashSlotCompat;
import me.guivnf.mods.windowedguis.config.ScreenBlacklist;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import me.guivnf.mods.windowedguis.server.MenuLink;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class WindowManager
{
    private record TabRef(Window window, int index)
    {
        Tab tab() { return window.getTabs().get(index); }
    }

    private static DesktopScreen desktop;
    private static boolean watchingTextures;
    private static int textureVersion;
    private static LocalPlayer owner;
    private static boolean hideSent;
    private static boolean overDesktop = true;
    private static boolean renderingInWindow;

    private static boolean opening;
    private static final Map<Object, WindowState> SAVED_STATES = new HashMap<>();
    private static final List<Window> HIDDEN = new ArrayList<>();

    private static final List<Window> MINIMIZED = new ArrayList<>();

    public static List<Window> getMinimized() { return MINIMIZED; }

    public static List<Window> getAllOpenWindows()
    {
        List<Window> all = new ArrayList<>();
        if (desktop != null) all.addAll(desktop.getWindows());
        all.addAll(MINIMIZED);
        return all;
    }

    public static void minimizeWindow(Window w)
    {
        if (desktop != null) desktop.getWindows().remove(w);
        if (!MINIMIZED.contains(w)) MINIMIZED.add(w);
    }

    public static void focusOrRestore(Window w)
    {
        if (MINIMIZED.remove(w))
        {
            w.setMinimized(false);
            DesktopScreen d = getOrCreateDesktop();
            d.addWindow(w);
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != d)
            {
                mc.setScreen(d);
            }
        }
        else if (desktop != null && desktop.getWindows().contains(w))
        {
            desktop.focusWindow(w);
        }
    }

    private static final int MAX_INTERACTIONS = 64;
    private static final Map<Integer, Object> INTERACTIONS = new LinkedHashMap<>()
    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Object> eldest)
        {
            return size() > MAX_INTERACTIONS;
        }
    };
    private static final Map<Integer, Object> MENU_ORIGINS = new HashMap<>();
    private static int lastInteractionId;

    private static Window replaceSource;
    private static long replaceSourceAtMs;
    private static final long REPLACE_FRESH_MS = 750L;

    public static void markReplaceSource(Window w)
    {
        replaceSource = w;
        replaceSourceAtMs = System.currentTimeMillis();
    }

    public static Window takeReplaceSource()
    {
        Window w = replaceSource;
        long t = replaceSourceAtMs;
        replaceSource = null;
        replaceSourceAtMs = 0;
        if (w == null) return null;
        if (System.currentTimeMillis() - t > REPLACE_FRESH_MS) return null;
        if (desktop == null || !desktop.getWindows().contains(w)) return null;
        return w;
    }

    private WindowManager() {}

    private static final Map<Object, Integer> TAB_COLORS = new HashMap<>();

    public static int getTabColor(Object key)
    {
        if (key == null) return 0xFFFFFFFF;
        Integer v = TAB_COLORS.get(key);
        return v == null ? 0xFFFFFFFF : v;
    }

    public static void setTabColor(Object key, int color)
    {
        if (key == null) return;
        if (color == 0xFFFFFFFF) TAB_COLORS.remove(key);
        else TAB_COLORS.put(key, color);
        WindowStatePersistence.scheduleSave();
    }

    static Map<Object, WindowState> rawStates() { return SAVED_STATES; }
    static Map<Object, Integer> rawTabColors() { return TAB_COLORS; }

    public static final class WindowState
    {
        public final int x;
        public final int y;
        public final float scale;
        public final boolean pinned;

        public final int nubOffX;
        public final int nubOffY;

        public WindowState(int x, int y, float scale, boolean pinned,
                           int nubOffX, int nubOffY)
        {
            this.x = x;
            this.y = y;
            this.scale = scale;
            this.pinned = pinned;
            this.nubOffX = nubOffX;
            this.nubOffY = nubOffY;
        }
    }

    public static boolean isRenderingInWindow() { return renderingInWindow; }

    static void beginRender(double originX, double originY, float scale)
    {
        beginRender(originX, originY, scale, null);
    }

    static void beginRender(double originX, double originY, float scale, PixelArea visible)
    {
        renderingInWindow = true;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        WindowScissor.begin(originX, originY, scale, visible);
    }

    static void endRender()
    {
        renderingInWindow = false;
        WindowScissor.end();
    }

    private static boolean finalTooltipPass;
    public static boolean isFinalTooltipPass() { return finalTooltipPass; }
    public static void beginFinalTooltipPass() { finalTooltipPass = true; }
    public static void endFinalTooltipPass() { finalTooltipPass = false; }

    private static Window dragSource;
    private static Window dragHoverTarget;
    private static long dragHoverStartMs;
    private static final long HOVER_ARM_MS = 400L;

    public static boolean isDragSource(Window w) { return w == dragSource; }
    public static boolean isDragTarget(Window w) { return w == dragHoverTarget && isDragHoverArmed(); }

    private static boolean isDragHoverArmed()
    {
        return dragHoverTarget != null && System.currentTimeMillis() - dragHoverStartMs >= HOVER_ARM_MS;
    }

    public static void updateDragHover(Window moving, double mx, double my)
    {
        dragSource = moving;
        Window under = desktop == null || moving.isCreativeWindow() ? null : desktop.dropTargetAt(moving, mx, my);
        if (under == dragHoverTarget) return;
        dragHoverTarget = under;
        dragHoverStartMs = System.currentTimeMillis();
    }

    public static void endDragMaybeMerge(Window moving)
    {
        if (isDragHoverArmed())
        {
            Window target = dragHoverTarget;
            for (Tab t : new ArrayList<>(moving.getTabs()))
            {
                target.addTab(t);
            }

            moving.getTabs().clear();
            if (desktop != null) desktop.removeWindow(moving);
            if (desktop != null) desktop.focusWindow(target);
        }
        cancelDrag();
    }

    static void cancelDrag()
    {
        dragSource = null;
        dragHoverTarget = null;
    }

    public static Window detachTab(Window from, int idx, int mx, int my)
    {
        Tab t = from.removeTab(idx);
        if (t == null) return null;
        Window neu = new Window(t);
        if (desktop != null)
        {
            desktop.addWindow(neu);
            Minecraft mc = Minecraft.getInstance();
            neu.initialize(mc);
            neu.setPosition(mx - 20, my + 8);
            desktop.focusWindow(neu);
            desktop.setPressedWindow(neu);
        }
        return neu;
    }

    private static boolean suppressLocalPlayerClose;
    public static boolean isSuppressingClose() { return suppressLocalPlayerClose; }
    public static void beginSuppressClose() { suppressLocalPlayerClose = true; }
    public static void endSuppressClose() { suppressLocalPlayerClose = false; }

    public static void captureInteraction(Object target)
    {
        replaceSource = null;
        INTERACTIONS.put(++lastInteractionId, target);
        WindowedGuisNet.sendInteraction(lastInteractionId);
    }

    public static void setMenuOrigin(int containerId, int interactionId)
    {
        Object target = INTERACTIONS.remove(interactionId);
        if (target == null) MENU_ORIGINS.remove(containerId);
        else MENU_ORIGINS.put(containerId, target);
    }

    public static WindowState getSavedState(Object key)
    {
        return SAVED_STATES.get(key);
    }

    public static void saveState(Object key, int x, int y, float scale, boolean pinned,
                                  int nubOffX, int nubOffY)
    {
        SAVED_STATES.put(key, new WindowState(x, y, scale, pinned, nubOffX, nubOffY));
        WindowStatePersistence.scheduleSave();
    }

    public static DesktopScreen getOrCreateDesktop()
    {
        if (desktop == null)
        {
            watchTextures();
            desktop = new DesktopScreen(Minecraft.getInstance().player);
        }
        return desktop;
    }

    static boolean isSearching()
    {
        return desktop != null && desktop.isSearching();
    }

    static void toggleSearch()
    {
        if (desktop != null) desktop.toggleSearch();
    }

    static void tidy()
    {
        if (desktop != null) WindowPlacement.tidy(desktop.getWindows());
    }

    public static void renderSearchResult(GuiGraphics gg, Slot slot)
    {
        if (desktop != null && renderingInWindow) desktop.renderSearchResult(gg, slot);
    }

    private static void watchTextures()
    {
        if (watchingTextures || !(Minecraft.getInstance().getResourceManager() instanceof ReloadableResourceManager resources)) return;
        watchingTextures = true;
        resources.registerReloadListener((ResourceManagerReloadListener) reloaded -> textureVersion++);
    }

    static int textureVersion()
    {
        return textureVersion;
    }

    public static DesktopScreen getCurrentDesktopOrNull()
    {
        return desktop;
    }

    public static boolean interceptOpen(AbstractContainerScreen<?> screen)
    {
        ScreenContext.leave();
        Minecraft mc = Minecraft.getInstance();
        checkOwner(mc);
        if (mc.player == null || !WindowedGuisNet.isServerSupported()) return false;

        AbstractContainerMenu menu = screen.getMenu();
        MenuLink.link(menu, mc.player.inventoryMenu);

        ScreenBlacklist.markSeen(screen.getClass());
        if (ScreenBlacklist.isBlacklisted(screen.getClass())) return false;

        Screen chosen = ScreenEventBridge.opening(mc.screen, screen);
        if (chosen == null) return true;
        if (chosen != screen)
        {
            mc.setScreen(chosen);
            return true;
        }

        boolean creative = mc.player.getAbilities().instabuild;
        if (screen instanceof InventoryScreen && creative)
        {
            dropTabsOfClass(InventoryScreen.class);
            mc.setScreen(new CreativeModeInventoryScreen(mc.player,
                mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get()));
            return true;
        }
        if (screen instanceof CreativeModeInventoryScreen && !creative)
        {
            dropTabsOfClass(CreativeModeInventoryScreen.class);
            mc.setScreen(new InventoryScreen(mc.player));
            return true;
        }
        if (screen instanceof CreativeModeInventoryScreen) dropTabsOfClass(InventoryScreen.class);
        else if (screen instanceof InventoryScreen) dropTabsOfClass(CreativeModeInventoryScreen.class);

        DesktopScreen d = getOrCreateDesktop();
        restoreHidden(d);

        boolean wasOpening = opening;
        opening = true;
        try
        {
            Window window = placeScreen(mc, d, screen, menu);
            window.initialize(mc);
            if (mc.screen != d) mc.setScreen(d);
            d.focusWindow(window);
            AbstractContainerMenu active = window.getChild().getMenu();
            mc.player.containerMenu = active;
            WindowedGuisNet.sendSetFocus(active.containerId);
            if (active != menu && menu.containerId != 0) WindowedGuisNet.sendCloseWindow(menu.containerId);
        }
        finally
        {
            opening = wasOpening;
        }
        return true;
    }

    private static Window placeScreen(Minecraft mc, DesktopScreen d, AbstractContainerScreen<?> screen,
                                      AbstractContainerMenu menu)
    {
        TabRef wrapped = findTab(t -> t.child == screen);
        if (wrapped != null) return reveal(d, wrapped);

        TabRef sameMenu = menu.containerId == 0 ? null : findTab(t -> t.child.getMenu() == menu);
        if (sameMenu != null) return replace(mc, d, sameMenu, screen);

        Object origin = MENU_ORIGINS.remove(menu.containerId);
        Object key = origin == null ? screen.getClass() : origin;

        Window source = takeReplaceSource();
        if (source != null) return replace(mc, d, new TabRef(source, source.getActiveIndex()), screen);

        TabRef existing = findTab(t -> key.equals(t.stateKey));
        if (existing == null)
        {
            Window window = new Window(screen, key);
            d.addWindow(window);
            return window;
        }
        return isSameScreen(existing.tab(), screen, menu)
            ? reveal(d, existing)
            : replace(mc, d, existing, screen);
    }

    private static boolean isSameScreen(Tab tab, AbstractContainerScreen<?> screen, AbstractContainerMenu menu)
    {
        AbstractContainerMenu old = tab.child.getMenu();
        boolean identifiesContainer = tab.stateKey instanceof BlockPos || tab.stateKey instanceof UUID
            || menu.containerId == 0;
        return identifiesContainer
            && tab.child.getClass() == screen.getClass()
            && old.getClass() == menu.getClass()
            && old.slots.size() == menu.slots.size();
    }

    private static Window reveal(DesktopScreen d, TabRef ref)
    {
        Window window = ref.window();
        if (MINIMIZED.remove(window))
        {
            window.setMinimized(false);
            d.addWindow(window);
        }
        window.setActiveIndex(ref.index());
        return window;
    }

    private static Window replace(Minecraft mc, DesktopScreen d, TabRef ref, AbstractContainerScreen<?> screen)
    {
        Window window = reveal(d, ref);
        window.replaceTab(ref.index(), screen, mc);
        return window;
    }

    private static TabRef findTab(Predicate<Tab> matches)
    {
        for (Window window : allWindowsIncludingHidden())
        {
            List<Tab> tabs = window.getTabs();
            for (int i = 0; i < tabs.size(); i++)
            {
                if (matches.test(tabs.get(i))) return new TabRef(window, i);
            }
        }
        return null;
    }

    public static AbstractContainerScreen<?> findScreen(int containerId)
    {
        Tab tab = findTabByContainerId(containerId);
        return tab == null ? null : tab.child;
    }

    static Tab findTabByContainerId(int containerId)
    {
        TabRef ref = findTab(t -> t.child.getMenu().containerId == containerId);
        return ref == null ? null : ref.tab();
    }

    public static AbstractContainerMenu findMenuByContainerId(int containerId)
    {
        Tab tab = findTabByContainerId(containerId);
        return tab == null ? null : tab.child.getMenu();
    }

    public static AbstractContainerMenu findInactiveMenu(int containerId)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || containerId <= 0 || player.containerMenu.containerId == containerId) return null;
        return findMenuByContainerId(containerId);
    }

    public static void activate(AbstractContainerMenu menu)
    {
        ScreenContext.leave();
        LocalPlayer player = Minecraft.getInstance().player;
        if (desktop != null) desktop.setFrontMenu(menu);
        if (player == null || player.containerMenu == menu) return;
        player.containerMenu = menu;
        WindowedGuisNet.sendSetFocus(menu.containerId);
    }

    static void deactivate(AbstractContainerMenu menu)
    {
        ScreenContext.leave();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.containerMenu != menu) return;
        Window next = desktop == null ? null : desktop.getFocusedWindow();
        activate(next == null || next.getChild() == null || next.getChild().getMenu() == menu
            ? player.inventoryMenu
            : next.getChild().getMenu());
    }

    private static void checkOwner(Minecraft mc)
    {
        if (mc.player == owner) return;
        reset();
        owner = mc.player;
    }

    private static void reset()
    {
        ScreenContext.leave();
        List<Window> stale = allWindowsIncludingHidden();
        MINIMIZED.clear();
        HIDDEN.clear();
        replaceSource = null;
        INTERACTIONS.clear();
        MENU_ORIGINS.clear();
        hideSent = false;
        cancelDrag();
        if (desktop != null) desktop.detachWindows();
        desktop = null;
        for (Window window : stale) window.dispose();
        Taskbar.forgetWindows();
        ShiftTarget.forget();
        TrashSlotCompat.forgetInventory();
    }

    public static void tick(Minecraft mc)
    {
        checkOwner(mc);
        if (mc.player == null) return;
        if (mc.screen != null)
        {
            hideSent = false;
            return;
        }
        AbstractContainerMenu active = mc.player.containerMenu;
        boolean windowActive = active != mc.player.inventoryMenu
            && findTab(t -> t.child.getMenu() == active) != null;
        boolean holding = !mc.player.inventoryMenu.getCarried().isEmpty();
        if (!windowActive && (!holding || hideSent)) return;

        hideSent = true;
        mc.player.containerMenu = mc.player.inventoryMenu;
        if (mc.player.getAbilities().instabuild) mc.player.inventoryMenu.setCarried(ItemStack.EMPTY);
        WindowedGuisNet.sendHideWindows();
    }

    public static boolean closeActiveMenu()
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        AbstractContainerMenu menu = player.containerMenu;
        TabRef ref = findTab(t -> t.child.getMenu() == menu);
        if (ref == null) return false;
        ref.window().closeTab(ref.index());
        return true;
    }

    public static boolean interceptScreenClose()
    {
        Tab tab = ScreenContext.currentTab();
        ScreenContext.leave();
        if (tab == null || opening) return false;
        TabRef ref = findTab(t -> t == tab);
        if (ref != null) ref.window().closeTab(ref.index());
        return desktop != null && !desktop.isEmpty() && Minecraft.getInstance().screen == desktop;
    }

    static void setPointerOverDesktop(boolean value)
    {
        overDesktop = value;
    }

    public static boolean canThrowHeldItem()
    {
        return overDesktop;
    }

    private static void dropTabsOfClass(Class<? extends AbstractContainerScreen<?>> type)
    {
        Class<?> twin = type == InventoryScreen.class ? CreativeModeInventoryScreen.class : InventoryScreen.class;
        for (Window window : allWindowsIncludingHidden())
        {
            for (int i = window.getTabs().size() - 1; i >= 0; i--)
            {
                if (!type.isInstance(window.getTabs().get(i).child)) continue;
                WindowState state = SAVED_STATES.get(type);
                if (state != null) SAVED_STATES.put(twin, state);
                window.discardTab(i);
            }
        }
    }

    private static List<Window> allWindowsIncludingHidden()
    {
        List<Window> all = new ArrayList<>();
        if (desktop != null) all.addAll(desktop.getWindows());
        all.addAll(MINIMIZED);
        all.addAll(HIDDEN);
        return all;
    }

    static void onWindowClosed(Window window)
    {
        if (window == dragSource || window == dragHoverTarget) cancelDrag();
        if (desktop != null) desktop.removeWindow(window);
        MINIMIZED.remove(window);
        HIDDEN.remove(window);

        if (desktop != null && desktop.isEmpty() && MINIMIZED.isEmpty() && !opening)
        {
            Minecraft.getInstance().setScreen(null);
        }
    }

    public static void restoreHidden(DesktopScreen instance)
    {
        if (desktop == null) desktop = instance;
        if (HIDDEN.isEmpty() || desktop == null) return;
        for (Window w : HIDDEN) desktop.addWindow(w);
        HIDDEN.clear();
    }

    public static void stashHidden(Window w)
    {
        HIDDEN.add(w);
    }

    static void onDesktopRemoved(DesktopScreen instance)
    {
        if (desktop == instance)
        {
            desktop = null;
        }
    }

    public static boolean handleServerClose(int containerId)
    {
        ScreenContext.leave();
        TabRef ref = findTab(t -> t.child.getMenu().containerId == containerId);
        if (ref == null) return Minecraft.getInstance().screen instanceof DesktopScreen;
        ref.window().discardTab(ref.index());
        return true;
    }

    public static void hideAll()
    {
        replaceSource = null;
        replaceSourceAtMs = 0;
        if (desktop != null) Minecraft.getInstance().setScreen(null);
    }
}
