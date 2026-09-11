package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WindowManager
{
    private static DesktopScreen desktop;
    private static boolean renderingInWindow;

    private static boolean opening;
    private static final Map<Object, WindowState> SAVED_STATES = new HashMap<>();
    private static final List<Window> HIDDEN = new ArrayList<>();

    private static final List<Window> MINIMIZED = new ArrayList<>();

    public static List<Window> getMinimized() { return MINIMIZED; }

    public static java.util.List<Window> getAllOpenWindows()
    {
        java.util.List<Window> all = new java.util.ArrayList<>();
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

    private static Object lastInteractionKey;
    private static long lastInteractionMs;
    private static final long INTERACTION_FRESH_MS = 1500L;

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

    private static int renderOffsetX;
    private static int renderOffsetY;
    private static float renderScale = 1.0f;

    static void beginRender(int offsetX, int offsetY, float scale)
    {
        renderingInWindow = true;
        renderOffsetX = offsetX;
        renderOffsetY = offsetY;
        renderScale = scale;
    }

    static void endRender()
    {
        renderingInWindow = false;
        renderOffsetX = 0;
        renderOffsetY = 0;
        renderScale = 1.0f;
    }

    public static net.minecraft.client.gui.navigation.ScreenRectangle mapScissorToScreen(
        net.minecraft.client.gui.navigation.ScreenRectangle rect)
    {
        if (rect == null || !renderingInWindow) return rect;
        int x = renderOffsetX + Math.round(rect.left() * renderScale);
        int y = renderOffsetY + Math.round(rect.top() * renderScale);
        int w = Math.max(0, Math.round(rect.width() * renderScale));
        int h = Math.max(0, Math.round(rect.height() * renderScale));
        return new net.minecraft.client.gui.navigation.ScreenRectangle(x, y, w, h);
    }

    private static boolean finalTooltipPass;
    public static boolean isFinalTooltipPass() { return finalTooltipPass; }
    public static void beginFinalTooltipPass() { finalTooltipPass = true; }
    public static void endFinalTooltipPass() { finalTooltipPass = false; }

    private static Window dragSource;
    private static Window dragHoverTarget;
    private static long dragHoverStartMs;
    private static boolean dragHoverArmed;
    private static final long HOVER_ARM_MS = 400L;

    public static boolean isDragSource(Window w) { return w == dragSource; }
    public static boolean isDragTarget(Window w) { return dragHoverArmed && w == dragHoverTarget; }

    public static void updateDragHover(Window moving, double mx, double my)
    {
        dragSource = moving;
        if (desktop == null) { dragHoverTarget = null; dragHoverArmed = false; return; }

        if (moving.isCreativeWindow())
        {
            dragHoverTarget = null;
            dragHoverArmed = false;
            return;
        }
        Window under = null;
        for (Window w : desktop.getWindows())
        {
            if (w == moving) continue;
            if (w.isCreativeWindow()) continue;
            if (w.hitWindow(mx, my)) { under = w; break; }
        }
        if (under == null)
        {
            dragHoverTarget = null;
            dragHoverArmed = false;
            return;
        }
        if (under != dragHoverTarget)
        {
            dragHoverTarget = under;
            dragHoverStartMs = System.currentTimeMillis();
            dragHoverArmed = false;
        }
        else if (!dragHoverArmed
                 && System.currentTimeMillis() - dragHoverStartMs >= HOVER_ARM_MS)
        {
            dragHoverArmed = true;
        }
    }

    public static void endDragMaybeMerge(Window moving)
    {
        if (dragHoverArmed && dragHoverTarget != null && dragHoverTarget != moving
            && !moving.isCreativeWindow() && !dragHoverTarget.isCreativeWindow())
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
        dragSource = null;
        dragHoverTarget = null;
        dragHoverArmed = false;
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
        }
        return neu;
    }

    private static boolean suppressLocalPlayerClose;
    public static boolean isSuppressingClose() { return suppressLocalPlayerClose; }
    public static void beginSuppressClose() { suppressLocalPlayerClose = true; }
    public static void endSuppressClose() { suppressLocalPlayerClose = false; }

    public static void captureInteractionPos(BlockPos pos)
    {
        lastInteractionKey = pos.immutable();
        lastInteractionMs = System.currentTimeMillis();
    }

    public static void captureInteractionEntity(java.util.UUID uuid)
    {
        if (uuid == null) return;
        lastInteractionKey = uuid;
        lastInteractionMs = System.currentTimeMillis();
    }

    public static void captureInteractionItem(net.minecraft.world.item.Item item)
    {
        if (item == null) return;
        lastInteractionKey = item;
        lastInteractionMs = System.currentTimeMillis();
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG-cap] item={}",
            McCompat.itemKey(item));
    }

    private static boolean isInteractionFresh()
    {
        return lastInteractionKey != null
            && System.currentTimeMillis() - lastInteractionMs < INTERACTION_FRESH_MS;
    }

    public static Object stateKeyFor(Screen child)
    {
        if (isInteractionFresh())
        {
            Object key = lastInteractionKey;
            lastInteractionKey = null;
            return key;
        }
        return child.getClass();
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
            desktop = new DesktopScreen();
        }
        return desktop;
    }

    public static DesktopScreen getCurrentDesktopOrNull()
    {
        return desktop;
    }

    public static boolean interceptOpen(AbstractContainerScreen<?> containerScreen)
    {
        Minecraft mc = Minecraft.getInstance();

        me.guivnf.mods.windowedguis.config.ScreenBlacklist.markSeen(
            containerScreen.getClass());
        if (me.guivnf.mods.windowedguis.config.ScreenBlacklist.isBlacklisted(
                containerScreen.getClass()))
        {
            DesktopScreen blD = getCurrentDesktopOrNull();
            if (blD != null)
            {
                for (Window w : new ArrayList<>(blD.getWindows()))
                {
                    HIDDEN.add(w);
                }
                blD.detachWindows();
                onDesktopRemoved(blD);
            }
            return false;
        }

        DesktopScreen d = getOrCreateDesktop();
        AbstractContainerMenu menu = containerScreen.getMenu();
        int slotCount = (menu == null || menu.slots == null) ? -1 : menu.slots.size();
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG] interceptOpen {} menu={} id={} slots={} (hidden={}, existing-windows={})",
            containerScreen.getClass().getSimpleName(),
            menu == null ? "null" : menu.getClass().getSimpleName(),
            menu == null ? -1 : menu.containerId,
            slotCount,
            HIDDEN.size(), d.getWindows().size());

        if (menu != null && menu.slots != null)
        {
            StringBuilder sb = new StringBuilder();
            int n = Math.min(menu.slots.size(), 10);
            for (int i = 0; i < n; i++)
            {
                net.minecraft.world.item.ItemStack s = menu.slots.get(i).getItem();
                sb.append(i).append(':');
                if (s.isEmpty()) sb.append("EMPTY");
                else sb.append(s.getCount()).append('x').append(
                    McCompat.itemPath(s));
                sb.append(' ');
            }
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG] interceptOpen id={} slot-sample: {}",
                menu == null ? -1 : menu.containerId, sb);
        }

        boolean playerCreative = mc.player != null && mc.player.getAbilities().instabuild;
        if (containerScreen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen
            && !(containerScreen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
            && playerCreative)
        {
            dropTabsOfClass(net.minecraft.client.gui.screens.inventory.InventoryScreen.class);
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get()));
            return true;
        }
        if (containerScreen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
            && !playerCreative)
        {
            dropTabsOfClass(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class);
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            return true;
        }

        if (containerScreen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
        {
            dropTabsOfClass(net.minecraft.client.gui.screens.inventory.InventoryScreen.class);
        }
        else if (containerScreen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)
        {
            dropTabsOfClass(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class);
        }

        if (!HIDDEN.isEmpty())
        {
            for (Window w : HIDDEN) d.addWindow(w);
            HIDDEN.clear();
        }

        Window alreadyWrapped = d.findWindowFor(containerScreen);
        if (alreadyWrapped == null)
        {

            for (Window w : d.getWindows())
            {
                for (Tab t : w.getTabs())
                {
                    if (t.child == containerScreen) { alreadyWrapped = w; break; }
                }
                if (alreadyWrapped != null) break;
            }
        }
        if (alreadyWrapped != null)
        {

            d.focusWindow(alreadyWrapped);
            if (mc.screen != d)
            {
                mc.setScreen(d);
            }
            return true;
        }

        Window repl = takeReplaceSource();
        if (repl != null)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG] interceptOpen -> replacing source window's active tab with {} (in-place update)",
                containerScreen.getClass().getSimpleName());
            repl.replaceActiveTab(containerScreen, mc);
            d.focusWindow(repl);
            if (mc.screen != d) mc.setScreen(d);
            return true;
        }

        boolean wasOpening = opening;
        opening = true;
        try
        {

            boolean menuIsClassKeyed = containerScreen.getMenu() == null
                                       || containerScreen.getMenu().containerId == 0;
            boolean fresh = isInteractionFresh();
            long ageMs = lastInteractionKey == null
                ? -1L
                : System.currentTimeMillis() - lastInteractionMs;
            boolean targetBased = fresh && !menuIsClassKeyed;
            Object newKey;
            if (targetBased)
            {
                newKey = lastInteractionKey;
                lastInteractionKey = null;
            }
            else
            {
                newKey = containerScreen.getClass();
            }
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-key] target-based={} key={} (lastKey={} ageMs={} classKeyed={})",
                targetBased,
                newKey instanceof Class<?> cls ? cls.getSimpleName() : String.valueOf(newKey),
                lastInteractionKey,
                ageMs,
                menuIsClassKeyed);

            if (newKey != null)
            {
                Window match = null;
                int matchIdx = -1;
                boolean fromMinimized = false;
                outer:
                for (Window w : d.getWindows())
                {
                    for (int i = 0; i < w.getTabs().size(); i++)
                    {
                        if (newKey.equals(w.getTabs().get(i).stateKey))
                        {
                            match = w; matchIdx = i;
                            break outer;
                        }
                    }
                }
                if (match == null)
                {
                    outer2:
                    for (Window w : MINIMIZED)
                    {
                        for (int i = 0; i < w.getTabs().size(); i++)
                        {
                            if (newKey.equals(w.getTabs().get(i).stateKey))
                            {
                                match = w; matchIdx = i;
                                fromMinimized = true;
                                break outer2;
                            }
                        }
                    }
                }
                if (match != null)
                {
                    if (fromMinimized)
                    {
                        MINIMIZED.remove(match);
                        match.setMinimized(false);
                        d.addWindow(match);
                    }
                    match.setActiveIndex(matchIdx);
                    d.focusWindow(match);

                    AbstractContainerMenu newMenu = containerScreen.getMenu();
                    AbstractContainerMenu existingMenu = match.getTabs().get(matchIdx).child.getMenu();
                    if (newMenu != null && newMenu != existingMenu
                        && newMenu.containerId != 0
                        && mc.player != null && mc.player.connection != null)
                    {
                        try
                        {
                            mc.player.connection.send(
                                new ServerboundContainerClosePacket(newMenu.containerId));
                        }
                        catch (Throwable ignored) {}
                    }
                    if (mc.player != null && mc.player.containerMenu == newMenu)
                    {
                        mc.player.containerMenu = existingMenu;
                    }
                    if (mc.screen != d)
                    {
                        mc.setScreen(d);
                    }
                    return true;
                }
            }

            Window window = new Window(containerScreen, newKey);
            d.addWindow(window);

            if (mc.screen != d)
            {
                mc.setScreen(d);
            }

            window.initialize(mc);
        }
        finally
        {
            opening = wasOpening;
        }
        return true;
    }

    public static AbstractContainerMenu findMenuByContainerId(int containerId)
    {
        for (Window w : allWindowsIncludingHidden())
        {
            for (Tab t : w.getTabs())
            {
                try
                {
                    AbstractContainerMenu m = t.child.getMenu();
                    if (m.containerId == containerId) return m;
                }
                catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static void dropTabsOfClass(Class<? extends AbstractContainerScreen> cls)
    {

        Class<?> twin = null;
        if (cls == net.minecraft.client.gui.screens.inventory.InventoryScreen.class)
            twin = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class;
        else if (cls == net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class)
            twin = net.minecraft.client.gui.screens.inventory.InventoryScreen.class;

        for (Window w : allWindowsIncludingHidden())
        {
            for (int i = w.getTabs().size() - 1; i >= 0; i--)
            {
                if (cls.isInstance(w.getTabs().get(i).child))
                {
                    if (twin != null)
                    {

                        WindowState s = SAVED_STATES.get(cls);
                        if (s != null) SAVED_STATES.put(twin, s);
                    }
                    if (w.getTabs().size() == 1)
                    {

                        if (desktop != null) desktop.removeWindow(w);
                        MINIMIZED.remove(w);
                        HIDDEN.remove(w);
                        w.getTabs().clear();
                    }
                    else
                    {
                        w.removeTab(i);
                    }
                }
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

    public static void broadcastCarriedToAll(ItemStack stack)
    {
        StringBuilder ids = new StringBuilder();
        for (Window w : allWindowsIncludingHidden())
        {
            for (Tab t : w.getTabs())
            {
                try
                {
                    t.child.getMenu().setCarried(stack);
                    ids.append(t.child.getMenu().containerId).append(',');
                }
                catch (Throwable ignored) {}
            }
        }
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG-c-CARRY-SYNC] menus=[{}] item={}",
            ids,
            stack == null || stack.isEmpty() ? "EMPTY" : stack.getCount() + "x " + McCompat.itemPath(stack));
    }

    static void onWindowClosed(Window window)
    {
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

    public static void handleServerClose(int containerId)
    {
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG-c-SRV-CLOSE] id={} (desktop-windows={} minimized={} hidden={})",
            containerId,
            desktop == null ? -1 : desktop.getWindows().size(),
            MINIMIZED.size(), HIDDEN.size());
        for (Window w : allWindowsIncludingHidden())
        {
            for (int i = 0; i < w.getTabs().size(); i++)
            {
                try
                {
                    if (w.getTabs().get(i).child.getMenu().containerId != containerId) continue;
                }
                catch (Throwable t) { continue; }
                me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                    "[WG-c-SRV-CLOSE] match id={} child={} stateKey={} tabs={} - {}",
                    containerId,
                    w.getTabs().get(i).child.getClass().getSimpleName(),
                    w.getTabs().get(i).stateKey,
                    w.getTabs().size(),
                    w.getTabs().size() == 1 ? "discarding whole window" : "removing tab only");

                if (w.getTabs().size() == 1)
                {
                    MINIMIZED.remove(w);
                    HIDDEN.remove(w);
                    w.discardSilently();
                }
                else
                {
                    w.removeTab(i);
                }
                return;
            }
        }
    }

    public static void hideAll()
    {

        replaceSource = null;
        replaceSourceAtMs = 0;
        if (desktop == null) return;
        DesktopScreen d = desktop;
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG] hideAll start, windows={}", d.getWindows().size());
        for (Window w : new ArrayList<>(d.getWindows()))
        {
            HIDDEN.add(w);
        }
        d.detachWindows();
        Minecraft mc = Minecraft.getInstance();
        try { mc.setScreen(null); } catch (Throwable ignored) {}
        if (mc.screen != null)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG] setScreen(null) didn't stick - mc.screen={} - forcing", mc.screen);
            try { mc.screen.removed(); } catch (Throwable ignored) {}
            mc.screen = null;
            try { mc.mouseHandler.grabMouse(); } catch (Throwable ignored) {}
        }
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG] hideAll done, mc.screen={}, hidden={}", mc.screen, HIDDEN.size());
    }
}
