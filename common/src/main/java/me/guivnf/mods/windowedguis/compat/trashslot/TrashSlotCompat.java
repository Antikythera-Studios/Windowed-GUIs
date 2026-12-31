package me.guivnf.mods.windowedguis.compat.trashslot;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Optional;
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
    private static Method deletionProvider;
    private static Slot trashSlot;

    private static Constructor<?> newComponent;
    private static Field componentLayout;
    private static Field componentSettings;
    private static Method drawBackground;
    private static Method getRectangle;

    private static Object settings;
    private static Method isEnabled;
    private static Method isLocked;
    private static Method setEnabled;
    private static Method setLocked;
    private static Field slotX;
    private static Field slotY;
    private static Field settingsSnap;
    private static Object anySnap;
    private static Constructor<?> newSnap;
    private static Class<?> visuals;
    private static Class<?> layoutType;
    private static Object shownSnap;
    private static final boolean PRESENT = resolve();

    private static boolean resolve()
    {
        try
        {
            resolveSettings(Class.forName(PACKAGE + "client.ContainerSettings"));
            resolveLayout();
            resolveComponent(Class.forName(PACKAGE + "client.gui.TrashSlotComponent"));
            resolveHandler(Class.forName(PACKAGE + "client.TrashSlotGuiHandler"));
            deletionProvider = Class.forName(PACKAGE + "TrashSlotConfig").getMethod("getDeletionProvider");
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
        settings = type.getConstructors()[0].newInstance(null, 0, 0, true, false);
        anySnap = Identifier.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "trash_slot");
        settingsSnap = field(type, "snap");
        settingsSnap.set(settings, anySnap);
        isEnabled = type.getMethod("isEnabled");
        isLocked = type.getMethod("isLocked");
        setEnabled = type.getMethod("setEnabled", boolean.class);
        setLocked = type.getMethod("setLocked", boolean.class);
        slotX = field(type, "slotX");
        slotY = field(type, "slotY");
    }

    private static void resolveLayout() throws ReflectiveOperationException
    {
        layoutType = Class.forName(PACKAGE + "api.layout.TrashContainerLayout");
        visuals = Class.forName(PACKAGE + "api.layout.SlotVisual");
        newSnap = Class.forName(PACKAGE + "api.layout.Snap").getConstructors()[0];
    }

    private static void resolveComponent(Class<?> type) throws ReflectiveOperationException
    {
        newComponent = type.getConstructors()[0];
        componentLayout = field(type, "layout");
        componentSettings = field(type, "settings");
        drawBackground = type.getMethod("drawBackground", GuiGraphicsExtractor.class);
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
        runKeyBindings = type.getDeclaredMethod("runKeyBindings", Screen.class, InputWithModifiers.class);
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

    static int[] position(Object settings)
    {
        return attempt(new int[2], () -> new int[]{slotX.getInt(settings), slotY.getInt(settings)});
    }

    static void place(int x, int y, String visual)
    {
        attempt(null, () ->
        {
            slotX.setInt(settings, x);
            slotY.setInt(settings, y);
            shownSnap = newSnap.newInstance(Optional.empty(), Optional.empty(), visuals.getField(visual).get(null));
            return null;
        });
    }

    private static Object layoutLike(Object layout)
    {
        return Proxy.newProxyInstance(layoutType.getClassLoader(), new Class<?>[]{layoutType},
            (proxy, method, args) -> method.getName().equals("getSnap") ? Optional.ofNullable(shownSnap) : method.invoke(layout, args));
    }

    static void drawBackground(Object component, GuiGraphicsExtractor gg)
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
            handlerSettings.set(null, null);
            if (!(screen instanceof InventoryScreen)) handlerHint.set(null, null);
            if (created == null) return null;
            Object ownSettings = componentSettings.get(created);
            Object component = newComponent.newInstance(screen, layoutLike(componentLayout.get(created)), settings, trashSlot);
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
                handlerSettings.set(null, null);
                return null;
            });
        }
    }

    static boolean click(Screen screen, double mx, double my, int button)
    {
        return attempt(false, () ->
        {
            onMouseClick.invoke(null, screen, mouseButton(mx, my, button));
            handlerMouseDown.setBoolean(null, false);
            handlerIgnoreMouseUp.setBoolean(null, false);
            return true;
        });
    }

    static boolean useMouseKey(Screen screen, int button)
    {
        return attempt(false, () -> (boolean) runKeyBindings.invoke(null, screen, mouseButton(0, 0, button)));
    }

    private static MouseButtonEvent mouseButton(double mx, double my, int button)
    {
        return new MouseButtonEvent(mx, my, new MouseButtonInfo(button, 0));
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
