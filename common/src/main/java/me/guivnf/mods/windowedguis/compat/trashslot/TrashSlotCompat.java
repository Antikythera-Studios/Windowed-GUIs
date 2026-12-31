package me.guivnf.mods.windowedguis.compat.trashslot;

import com.mojang.blaze3d.platform.InputConstants;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.function.BooleanSupplier;

public final class TrashSlotCompat
{
    private static final String PACKAGE = "net.blay09.mods.trashslot.";

    private static Field handlerComponent;
    private static Field handlerSettings;
    private static Field handlerHint;
    private static Field handlerMouseDown;
    private static Field handlerIgnoreMouseUp;
    private static Method onMouseClick;
    private static Method runKeyBindings;
    private static Constructor<?> clickEvent;
    private static Method deletionProvider;
    private static Slot trashSlot;

    private static Constructor<?> newComponent;
    private static Field componentLayout;
    private static Field componentSettings;
    private static Method drawBackground;
    private static Method getRectangle;

    private static Object noSettings;
    private static Object settings;
    private static Method isEnabled;
    private static Method isLocked;
    private static Method setEnabled;
    private static Method setLocked;
    private static Field slotX;
    private static Field slotY;
    private static Field anchorX;
    private static Field anchorY;
    private static final boolean PRESENT = resolve();

    private static boolean resolve()
    {
        try
        {
            resolveSettings(Class.forName(PACKAGE + "client.ContainerSettings"));
            resolveComponent(Class.forName(PACKAGE + "client.gui.TrashSlotComponent"));
            resolveHandler(Class.forName(PACKAGE + "client.TrashSlotGuiHandler"));
            deletionProvider = Class.forName(PACKAGE + "config.TrashSlotConfig").getMethod("getDeletionProvider");
            return true;
        }
        catch (ClassNotFoundException e)
        {
            return false;
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError e)
        {
            WindowedGuisMod.LOGGER.warn("This version of TrashSlot is not supported", e);
            return false;
        }
    }

    private static void resolveSettings(Class<?> type) throws ReflectiveOperationException
    {
        noSettings = field(type, "NONE").get(null);
        settings = type.getConstructor(int.class, int.class, float.class, float.class, boolean.class).newInstance(0, 0, 0f, 0f, true);
        isEnabled = type.getMethod("isEnabled");
        isLocked = type.getMethod("isLocked");
        setEnabled = type.getMethod("setEnabled", boolean.class);
        setLocked = type.getMethod("setLocked", boolean.class);
        slotX = field(type, "slotX");
        slotY = field(type, "slotY");
        anchorX = field(type, "anchorX");
        anchorY = field(type, "anchorY");
    }

    private static void resolveComponent(Class<?> type) throws ReflectiveOperationException
    {
        newComponent = type.getConstructors()[0];
        componentLayout = field(type, "layout");
        componentSettings = field(type, "settings");
        drawBackground = type.getMethod("drawBackground", GuiGraphics.class);
        getRectangle = type.getMethod("getRectangle");
    }

    private static void resolveHandler(Class<?> type) throws ReflectiveOperationException
    {
        handlerComponent = field(type, "trashSlotComponent");
        handlerSettings = field(type, "currentContainerSettings");
        handlerHint = field(type, "currentHint");
        handlerMouseDown = field(type, "isLeftMouseDown");
        handlerIgnoreMouseUp = field(type, "ignoreMouseUp");
        trashSlot = (Slot) field(type, "trashSlot").get(null);
        onMouseClick = Arrays.stream(type.getDeclaredMethods()).filter(method -> method.getName().equals("onMouseClick")).findFirst().orElseThrow();
        onMouseClick.setAccessible(true);
        clickEvent = onMouseClick.getParameterTypes()[0].getConstructor(Screen.class, double.class, double.class, int.class);
        runKeyBindings = type.getDeclaredMethod("runKeyBindings", Screen.class, InputConstants.Type.class, int.class, int.class, int.class);
        runKeyBindings.setAccessible(true);
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException
    {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private TrashSlotCompat() {}

    private interface Action<T>
    {
        T run() throws ReflectiveOperationException;
    }

    private static <T> T attempt(T fallback, Action<T> action)
    {
        try
        {
            return action.run();
        }
        catch (InvocationTargetException e)
        {
            WindowedGuisMod.LOGGER.error("TrashSlot failed", e.getCause());
        }
        catch (ReflectiveOperationException e)
        {
            WindowedGuisMod.LOGGER.error("TrashSlot failed", e);
        }
        return fallback;
    }

    public static boolean isPresent()
    {
        return PRESENT;
    }

    public static boolean isUsable()
    {
        return PRESENT && attempt(false, () -> deletionProvider.invoke(null) != null);
    }

    public static Slot slot()
    {
        return trashSlot;
    }

    public static boolean isEnabled()
    {
        return isEnabled(settings);
    }

    static boolean isEnabled(Object settings)
    {
        return attempt(false, () -> (boolean) isEnabled.invoke(settings));
    }

    public static boolean isLocked()
    {
        return attempt(false, () -> (boolean) isLocked.invoke(settings));
    }

    public static void setEnabled(boolean value)
    {
        attempt(null, () -> setEnabled.invoke(settings, value));
    }

    public static void setLocked(boolean value)
    {
        attempt(null, () -> setLocked.invoke(settings, value));
    }

    static int[] position(Object settings, int frameWidth, int frameHeight)
    {
        return attempt(new int[2], () -> new int[]{
            slotX.getInt(settings) + (int) (frameWidth * anchorX.getFloat(settings)),
            slotY.getInt(settings) + (int) (frameHeight * anchorY.getFloat(settings))});
    }

    static void place(int x, int y)
    {
        attempt(null, () ->
        {
            slotX.setInt(settings, x);
            slotY.setInt(settings, y);
            return null;
        });
    }

    static void drawBackground(Object component, GuiGraphics gg)
    {
        attempt(null, () -> drawBackground.invoke(component, gg));
    }

    static Rect2i bounds(Object component)
    {
        return attempt(new Rect2i(0, 0, 0, 0), () -> (Rect2i) getRectangle.invoke(component));
    }

    public static TrashSlotView afterInit(AbstractContainerScreen<?> screen)
    {
        if (!PRESENT) return null;
        return attempt(null, () ->
        {
            Object created = handlerComponent.get(null);
            handlerComponent.set(null, null);
            handlerSettings.set(null, noSettings);
            if (!(screen instanceof InventoryScreen)) handlerHint.set(null, null);
            if (created == null) return null;
            Object ownSettings = componentSettings.get(created);
            Object component = newComponent.newInstance(screen, componentLayout.get(created), settings, trashSlot);
            return new TrashSlotView(screen, component, ownSettings);
        });
    }

    static boolean during(Object component, BooleanSupplier action)
    {
        attempt(null, () ->
        {
            handlerComponent.set(null, component);
            handlerSettings.set(null, settings);
            return null;
        });
        try
        {
            return action.getAsBoolean();
        }
        finally
        {
            attempt(null, () ->
            {
                handlerComponent.set(null, null);
                handlerSettings.set(null, noSettings);
                return null;
            });
        }
    }

    static boolean click(Screen screen, double mx, double my, int button)
    {
        return attempt(false, () ->
        {
            onMouseClick.invoke(null, clickEvent.newInstance(screen, mx, my, button));
            handlerMouseDown.setBoolean(null, false);
            handlerIgnoreMouseUp.setBoolean(null, false);
            return true;
        });
    }

    static boolean useKey(Screen screen, InputConstants.Type type, int key)
    {
        return attempt(false, () -> (boolean) runKeyBindings.invoke(null, screen, type, key, 0, 0));
    }

    public static void withoutHint(Runnable action)
    {
        Object hint = PRESENT ? attempt(null, () -> handlerHint.get(null)) : null;
        if (hint != null) setHint(null);
        try
        {
            action.run();
        }
        finally
        {
            if (hint != null) setHint(hint);
        }
    }

    private static void setHint(Object hint)
    {
        attempt(null, () ->
        {
            handlerHint.set(null, hint);
            return null;
        });
    }
}
