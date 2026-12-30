package me.guivnf.mods.windowedguis.compat.trashslot;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class TrashSlotCompat
{
    public static final int WORKSPACE_PAD_RIGHT  = 80;
    public static final int WORKSPACE_PAD_BOTTOM = 40;

    public static final int SLOT_SIZE = 18;
    public static final int NOT_SHOWN = Integer.MIN_VALUE;

    private static final String PACKAGE = "net.blay09.mods.trashslot.";

    private static Field handlerComponent;
    private static Field handlerSettings;
    private static Field handlerTrashSlot;
    private static Field handlerHint;
    private static Field componentScreen;
    private static Field componentSettings;
    private static Method settingsEnabled;
    private static Field slotX;
    private static Field slotY;
    private static Object noSettings;
    private static Method saveState;
    private static Object inventoryComponent;
    private static final boolean PRESENT = resolve();

    private static boolean resolve()
    {
        try
        {
            Class<?> handler = Class.forName(PACKAGE + "client.TrashSlotGuiHandler");
            handlerComponent = field(handler, "trashSlotComponent");
            handlerSettings = field(handler, "currentContainerSettings");
            handlerTrashSlot = field(handler, "trashSlot");
            handlerHint = field(handler, "currentHint");

            Class<?> component = Class.forName(PACKAGE + "client.gui.TrashSlotComponent");
            componentScreen = field(component, "screen");
            componentSettings = field(component, "settings");

            Class<?> settings = Class.forName(PACKAGE + "client.ContainerSettings");
            noSettings = field(settings, "NONE").get(null);
            settingsEnabled = settings.getMethod("isEnabled");
            slotX = field(settings, "slotX");
            slotY = field(settings, "slotY");

            saveState = Class.forName(PACKAGE + "TrashSlotSaveState").getMethod("save");
            return true;
        }
        catch (ClassNotFoundException e)
        {
            return false;
        }
        catch (ReflectiveOperationException | LinkageError e)
        {
            WindowedGuisMod.LOGGER.warn("This version of TrashSlot is not supported", e);
            return false;
        }
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException
    {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private TrashSlotCompat() {}

    public static boolean isPresent() { return PRESENT; }

    public static void forgetInventory()
    {
        inventoryComponent = null;
    }

    private static boolean showsTrashSlot(AbstractContainerScreen<?> child)
    {
        try
        {
            return child instanceof InventoryScreen && inventoryComponent != null
                && componentScreen.get(inventoryComponent) == child;
        }
        catch (IllegalAccessException e)
        {
            return failed(e, false);
        }
    }

    private static boolean isEnabled() throws ReflectiveOperationException
    {
        Object settings = inventorySettings();
        return settings != null && (boolean) settingsEnabled.invoke(settings);
    }

    private static Object inventorySettings() throws IllegalAccessException
    {
        return inventoryComponent == null ? null : componentSettings.get(inventoryComponent);
    }

    public static int[] readSlotOffset()
    {
        if (!PRESENT) return null;
        try
        {
            Object settings = inventorySettings();
            return settings == null ? null : new int[]{slotX.getInt(settings), slotY.getInt(settings)};
        }
        catch (ReflectiveOperationException e)
        {
            return failed(e, null);
        }
    }

    public static void nudgeSlot(int dx, int dy)
    {
        if (!PRESENT) return;
        try
        {
            Object settings = inventorySettings();
            if (settings == null) return;
            slotX.setInt(settings, slotX.getInt(settings) + dx);
            slotY.setInt(settings, slotY.getInt(settings) + dy);
            saveState.invoke(null);
        }
        catch (ReflectiveOperationException e)
        {
            failed(e, null);
        }
    }

    private static <T> T failed(ReflectiveOperationException e, T fallback)
    {
        WindowedGuisMod.LOGGER.error("TrashSlot failed", e);
        return fallback;
    }

    public static void afterInit(AbstractContainerScreen<?> child)
    {
        if (!PRESENT) return;
        try
        {
            if (child instanceof InventoryScreen)
            {
                Object current = handlerComponent.get(null);
                inventoryComponent = current != null && componentScreen.get(current) == child ? current : null;
            }
            else
            {
                handlerHint.set(null, null);
            }
            handlerComponent.set(null, null);
            handlerSettings.set(null, noSettings);
        }
        catch (ReflectiveOperationException e)
        {
            failed(e, null);
        }
    }

    public static int slotY(AbstractContainerScreen<?> child)
    {
        if (!PRESENT) return NOT_SHOWN;
        try
        {
            return showsTrashSlot(child) && isEnabled() && handlerTrashSlot.get(null) instanceof Slot slot ? slot.y : NOT_SHOWN;
        }
        catch (ReflectiveOperationException e)
        {
            return failed(e, NOT_SHOWN);
        }
    }

    public static boolean isOver(AbstractContainerScreen<?> child, double x, double y)
    {
        if (!PRESENT) return false;
        try
        {
            return showsTrashSlot(child) && isEnabled() && handlerTrashSlot.get(null) instanceof Slot slot
                && x >= slot.x - 1 && x < slot.x + 17 && y >= slot.y - 1 && y < slot.y + 17;
        }
        catch (ReflectiveOperationException e)
        {
            return failed(e, false);
        }
    }

    public static Token enter(AbstractContainerScreen<?> child)
    {
        if (!PRESENT) return null;
        try
        {
            Token token = new Token(handlerComponent.get(null), handlerSettings.get(null), handlerHint.get(null));
            handlerHint.set(null, null);
            boolean shown = showsTrashSlot(child);
            handlerComponent.set(null, shown ? inventoryComponent : null);
            handlerSettings.set(null, shown ? inventorySettings() : noSettings);
            return token;
        }
        catch (ReflectiveOperationException e)
        {
            return failed(e, null);
        }
    }

    public static void exit(Token token)
    {
        if (token == null) return;
        try
        {
            handlerComponent.set(null, token.component);
            handlerSettings.set(null, token.settings);
            if (handlerHint.get(null) == null) handlerHint.set(null, token.hint);
        }
        catch (ReflectiveOperationException e)
        {
            failed(e, null);
        }
    }

    public static void render(AbstractContainerScreen<?> child, Runnable action)
    {
        Token token = enter(child);
        int width = child.width;
        int height = child.height;
        try
        {
            if (PRESENT && showsTrashSlot(child))
            {
                child.width += WORKSPACE_PAD_RIGHT;
                child.height += WORKSPACE_PAD_BOTTOM;
            }
            action.run();
        }
        finally
        {
            child.width = width;
            child.height = height;
            exit(token);
        }
    }

    public record Token(Object component, Object settings, Object hint) {}
}
