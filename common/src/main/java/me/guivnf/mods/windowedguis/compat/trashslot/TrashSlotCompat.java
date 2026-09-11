package me.guivnf.mods.windowedguis.compat.trashslot;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.lang.reflect.Field;

public final class TrashSlotCompat
{
    private static final Field HANDLER_COMPONENT_FIELD;
    private static final Field HANDLER_SETTINGS_FIELD;
    private static final Field HANDLER_TRASH_SLOT_FIELD;
    private static final Field COMPONENT_SCREEN_FIELD;
    private static final Field COMPONENT_SETTINGS_FIELD;
    private static final Field SETTINGS_SLOT_X_FIELD;
    private static final Field SETTINGS_SLOT_Y_FIELD;
    private static final java.lang.reflect.Method SAVE_STATE_METHOD;
    private static final java.lang.reflect.Method CONFIG_GET_DELETION_PROVIDER;
    private static final java.lang.reflect.Method PROVIDER_DELETE_MOUSE;
    private static final java.lang.reflect.Method PROVIDER_UNDELETE_LAST;
    private static final boolean PRESENT;

    public static final int WORKSPACE_PAD_RIGHT  = 80;
    public static final int WORKSPACE_PAD_BOTTOM = 40;

    private static Object cachedInventoryComponent;

    static
    {
        Field hf = null;
        Field hsf = null;
        Field tsf = null;
        Field sf = null;
        Field csf = null;
        Field sxf = null;
        Field syf = null;
        java.lang.reflect.Method saveM = null;
        java.lang.reflect.Method getProvM = null;
        java.lang.reflect.Method delMouseM = null;
        java.lang.reflect.Method undelM = null;
        try
        {
            Class<?> handler = Class.forName(
                "net.blay09.mods.trashslot.client.TrashSlotGuiHandler");
            hf = handler.getDeclaredField("trashSlotComponent");
            hf.setAccessible(true);
            hsf = handler.getDeclaredField("currentContainerSettings");
            hsf.setAccessible(true);
            tsf = handler.getDeclaredField("trashSlot");
            tsf.setAccessible(true);

            Class<?> component = Class.forName(
                "net.blay09.mods.trashslot.client.gui.TrashSlotComponent");
            sf = component.getDeclaredField("screen");
            sf.setAccessible(true);
            csf = component.getDeclaredField("settings");
            csf.setAccessible(true);

            Class<?> settings = Class.forName(
                "net.blay09.mods.trashslot.client.ContainerSettings");
            sxf = settings.getDeclaredField("slotX");
            sxf.setAccessible(true);
            syf = settings.getDeclaredField("slotY");
            syf.setAccessible(true);

            Class<?> saveState = Class.forName(
                "net.blay09.mods.trashslot.TrashSlotSaveState");
            saveM = saveState.getMethod("save");
            saveM.setAccessible(true);

            Class<?> config = Class.forName(
                "net.blay09.mods.trashslot.config.TrashSlotConfig");
            getProvM = config.getMethod("getDeletionProvider");
            getProvM.setAccessible(true);

            Class<?> provider = Class.forName(
                "net.blay09.mods.trashslot.client.deletion.DeletionProvider");
            Class<?> trashSlotCls = Class.forName(
                "net.blay09.mods.trashslot.client.TrashSlotSlot");
            delMouseM = provider.getMethod("deleteMouseItem",
                net.minecraft.world.entity.player.Player.class,
                net.minecraft.world.item.ItemStack.class,
                trashSlotCls,
                boolean.class);
            undelM = provider.getMethod("undeleteLast",
                net.minecraft.world.entity.player.Player.class,
                trashSlotCls,
                boolean.class);
        }
        catch (Throwable ignored)
        {
            hf = null;
            hsf = null;
            tsf = null;
            sf = null;
            csf = null;
            sxf = null;
            syf = null;
            saveM = null;
            getProvM = null;
            delMouseM = null;
            undelM = null;
        }
        HANDLER_COMPONENT_FIELD = hf;
        HANDLER_SETTINGS_FIELD = hsf;
        HANDLER_TRASH_SLOT_FIELD = tsf;
        COMPONENT_SCREEN_FIELD = sf;
        COMPONENT_SETTINGS_FIELD = csf;
        SETTINGS_SLOT_X_FIELD = sxf;
        SETTINGS_SLOT_Y_FIELD = syf;
        SAVE_STATE_METHOD = saveM;
        CONFIG_GET_DELETION_PROVIDER = getProvM;
        PROVIDER_DELETE_MOUSE = delMouseM;
        PROVIDER_UNDELETE_LAST = undelM;
        PRESENT = hf != null && hsf != null && tsf != null
              && sf != null && csf != null
              && sxf != null && syf != null
              && saveM != null && getProvM != null
              && delMouseM != null && undelM != null;
    }

    private TrashSlotCompat() {}

    public static boolean isPresent() { return PRESENT; }

    public static boolean hasInventoryComponent()
    {
        return PRESENT && cachedInventoryComponent != null;
    }

    public static int[] readSlotOffset()
    {
        if (!hasInventoryComponent()) return null;
        try
        {
            Object settings = COMPONENT_SETTINGS_FIELD.get(cachedInventoryComponent);
            if (settings == null) return null;
            return new int[]{
                SETTINGS_SLOT_X_FIELD.getInt(settings),
                SETTINGS_SLOT_Y_FIELD.getInt(settings)
            };
        }
        catch (Throwable t) { return null; }
    }

    public static boolean nudgeSlot(int dx, int dy)
    {
        if (!hasInventoryComponent()) return false;
        try
        {
            Object settings = COMPONENT_SETTINGS_FIELD.get(cachedInventoryComponent);
            if (settings == null) return false;
            int newX = SETTINGS_SLOT_X_FIELD.getInt(settings) + dx;
            int newY = SETTINGS_SLOT_Y_FIELD.getInt(settings) + dy;
            SETTINGS_SLOT_X_FIELD.setInt(settings, newX);
            SETTINGS_SLOT_Y_FIELD.setInt(settings, newY);
            SAVE_STATE_METHOD.invoke(null);
            return true;
        }
        catch (Throwable t) { return false; }
    }

    public static boolean tryHandleSlotClick(
        net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> child,
        double cmx, double cmy, int button)
    {
        if (!PRESENT || child == null) return false;
        if (button != 0 && button != 1) return false;
        try
        {
            Object trashSlot = HANDLER_TRASH_SLOT_FIELD.get(null);
            if (!(trashSlot instanceof net.minecraft.world.inventory.Slot slot)) return false;

            if (cmx < slot.x - 1 || cmx >= slot.x + 17
                || cmy < slot.y - 1 || cmy >= slot.y + 17) return false;

            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null || mc.player.containerMenu == null) return false;

            Object provider = CONFIG_GET_DELETION_PROVIDER.invoke(null);
            if (provider == null) return false;

            net.minecraft.world.item.ItemStack carried = mc.player.containerMenu.getCarried();
            boolean isRightClick = (button == 1);
            if (carried.isEmpty())
            {
                PROVIDER_UNDELETE_LAST.invoke(provider, mc.player, trashSlot, isRightClick);
            }
            else
            {
                PROVIDER_DELETE_MOUSE.invoke(provider, mc.player, carried, trashSlot, isRightClick);
            }
            return true;
        }
        catch (Throwable t)
        {
            return false;
        }
    }

    private static long lastLogMs;

    public static Token beforeChildRender(AbstractContainerScreen<?> child)
    {
        if (!PRESENT || child == null) return null;
        try
        {
            Object current = HANDLER_COMPONENT_FIELD.get(null);

            if (current != null)
            {
                Object boundScreen = COMPONENT_SCREEN_FIELD.get(current);
                if (boundScreen instanceof InventoryScreen)
                {
                    cachedInventoryComponent = current;
                }
            }

            if (child instanceof InventoryScreen inv)
            {

                Object useComponent = null;
                String why = "";
                if (cachedInventoryComponent != null
                    && COMPONENT_SCREEN_FIELD.get(cachedInventoryComponent) == inv)
                {
                    useComponent = cachedInventoryComponent;
                    why = "cache-match";
                }
                else if (current != null
                         && COMPONENT_SCREEN_FIELD.get(current) == inv)
                {
                    useComponent = current;
                    why = "current-match";
                }

                long now = System.currentTimeMillis();
                if (now - lastLogMs > 1000)
                {
                    lastLogMs = now;
                    Object cachedScreen = cachedInventoryComponent == null
                        ? null : COMPONENT_SCREEN_FIELD.get(cachedInventoryComponent);
                    Object currentScreen = current == null
                        ? null : COMPONENT_SCREEN_FIELD.get(current);
                    me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                        "[WG-trash] child={}@{} cached.screen={}@{} current.screen={}@{} -> {}",
                        child.getClass().getSimpleName(),
                        System.identityHashCode(child),
                        cachedScreen == null ? "null" : cachedScreen.getClass().getSimpleName(),
                        System.identityHashCode(cachedScreen),
                        currentScreen == null ? "null" : currentScreen.getClass().getSimpleName(),
                        System.identityHashCode(currentScreen),
                        useComponent == null ? "SUPPRESS" : ("DRAW (" + why + ")"));
                }
                Object originalSettings = HANDLER_SETTINGS_FIELD.get(null);
                int savedWidth = inv.width;
                int savedHeight = inv.height;
                if (useComponent == null)
                {
                    HANDLER_COMPONENT_FIELD.set(null, null);
                    return new Token(current, originalSettings, inv, savedWidth, savedHeight);
                }
                HANDLER_COMPONENT_FIELD.set(null, useComponent);

                Object useSettings = COMPONENT_SETTINGS_FIELD.get(useComponent);
                if (useSettings != null)
                {
                    HANDLER_SETTINGS_FIELD.set(null, useSettings);
                }

                inv.width = savedWidth + WORKSPACE_PAD_RIGHT;
                inv.height = savedHeight + WORKSPACE_PAD_BOTTOM;
                return new Token(current, originalSettings, inv, savedWidth, savedHeight);
            }
            else
            {
                Object originalSettings = HANDLER_SETTINGS_FIELD.get(null);

                HANDLER_COMPONENT_FIELD.set(null, null);
                return new Token(current, originalSettings, null, 0, 0);
            }
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    public static void afterChildRender(Token tok)
    {
        if (tok == null || !PRESENT) return;
        try
        {
            HANDLER_COMPONENT_FIELD.set(null, tok.originalStatic);
            HANDLER_SETTINGS_FIELD.set(null, tok.originalSettings);
            if (tok.inv != null)
            {
                tok.inv.width = tok.savedWidth;
                tok.inv.height = tok.savedHeight;
            }
        }
        catch (Throwable ignored) {}
    }

    public static final class Token
    {
        final Object originalStatic;
        final Object originalSettings;
        final InventoryScreen inv;
        final int savedWidth;
        final int savedHeight;

        Token(Object originalStatic, Object originalSettings,
              InventoryScreen inv, int savedWidth, int savedHeight)
        {
            this.originalStatic = originalStatic;
            this.originalSettings = originalSettings;
            this.inv = inv;
            this.savedWidth = savedWidth;
            this.savedHeight = savedHeight;
        }
    }
}
