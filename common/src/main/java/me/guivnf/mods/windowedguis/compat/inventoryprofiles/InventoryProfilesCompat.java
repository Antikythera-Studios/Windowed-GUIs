package me.guivnf.mods.windowedguis.compat.inventoryprofiles;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

public final class InventoryProfilesCompat
{
    private static final String PACKAGE = "org.anti_ad.mc.ipnext.gui.inject.";
    private static final String SETTINGS_BUTTON = "SettingsWidget";
    private static final String EDITOR_BUTTON = "EditorWidget";
    private static final String PROFILE_BAR = "ProfilesUICollectionWidget";
    private static final int PROFILE_BAR_GAP = 3;
    private static final int PROFILE_BAR_HEIGHT = 20;
    private static final int SCROLL_UP = -10000;
    private static final int SCROLL_DOWN = -10001;

    private static Object screenHandler;
    private static Object inputHandler;
    private static Object ignoreAddedWidget;
    private static Method createButtons;
    private static Method getButtons;
    private static Method setButtons;
    private static Method setInputButtons;
    private static Method clickButtons;
    private static Object inputContext;
    private static Object tooltips;
    private static Method renderTooltips;
    private static Constructor<?> renderContext;
    private static Object settings;
    private static Method settingsLeft;
    private static Method settingsTop;
    private static Method isVisible;
    private static Method contains;
    private static Method getParts;
    private static Method getX;
    private static Method getY;
    private static Method getWidth;
    private static Method getHeight;
    private static Object profileLoader;
    private static Method getProfiles;
    private static boolean present = resolve();

    private InventoryProfilesCompat() {}

    private static boolean resolve()
    {
        try
        {
            Class<?> screens = Class.forName(PACKAGE + "ContainerScreenEventHandler");
            screenHandler = screens.getField("INSTANCE").get(null);
            createButtons = method(screens, "onScreenInit");
            getButtons = method(screens, "getCurrentWidgets");
            setButtons = method(screens, "setCurrentWidgets");

            Class<?> input = Class.forName(PACKAGE + "InsertWidgetHandler");
            inputHandler = input.getField("INSTANCE").get(null);
            setInputButtons = method(input, "insertWidget");
            clickButtons = method(input, "mouseClicked");
            inputContext = Class.forName("org.anti_ad.mc.common.gui.NativeInputContext").getMethod("getEMPTY").invoke(null);

            Class<?> tooltipManager = Class.forName("org.anti_ad.mc.common.gui.TooltipsManager");
            tooltips = tooltipManager.getField("INSTANCE").get(null);
            renderTooltips = method(tooltipManager, "renderAll");
            Class<?> context = renderTooltips.getParameterTypes()[0];
            renderContext = Arrays.stream(context.getConstructors())
                .filter(constructor -> !constructor.isSynthetic()).findFirst()
                .orElseThrow(() -> new NoSuchMethodException(context.getName()));

            Class<?> guiSettings = Class.forName("org.anti_ad.mc.ipnext.config.GuiSettings");
            settings = guiSettings.getField("INSTANCE").get(null);
            settingsLeft = method(guiSettings, "getSETTINGS_LEFT");
            settingsTop = method(guiSettings, "getSETTINGS_TOP");

            Class<?> widget = Class.forName("org.anti_ad.mc.common.gui.widgets.Widget");
            isVisible = widget.getMethod("getVisible");
            contains = widget.getMethod("contains", int.class, int.class);
            getParts = method(widget, "getChildren");
            getX = widget.getMethod("getScreenX");
            getY = widget.getMethod("getScreenY");
            getWidth = widget.getMethod("getWidth");
            getHeight = widget.getMethod("getHeight");

            Class<?> profiles = Class.forName("org.anti_ad.mc.ipnext.parser.ProfilesLoader");
            profileLoader = profiles.getField("INSTANCE").get(null);
            getProfiles = method(profiles, "getProfiles");

            Class<?> callback = createButtons.getParameterTypes()[1];
            ignoreAddedWidget = Proxy.newProxyInstance(callback.getClassLoader(), new Class<?>[]{callback},
                (proxy, method, args) -> null);
            return true;
        }
        catch (ClassNotFoundException e)
        {
            return false;
        }
        catch (ReflectiveOperationException | LinkageError e)
        {
            WindowedGuisMod.LOGGER.warn("This version of Inventory Profiles Next is not supported", e);
            return false;
        }
    }

    private static Object newRenderContext(GuiGraphicsExtractor gg) throws ReflectiveOperationException
    {
        Object[] args = new Object[renderContext.getParameterCount()];
        args[0] = gg;
        return renderContext.newInstance(args);
    }

    private static Method method(Class<?> owner, String name) throws NoSuchMethodException
    {
        for (Method method : owner.getMethods())
        {
            if (method.getName().equals(name)) return method;
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }

    private static Object invoke(Method method, Object owner, Object... args)
    {
        try
        {
            return method.invoke(owner, args);
        }
        catch (ReflectiveOperationException | IllegalArgumentException e)
        {
            failed(e);
            return null;
        }
    }

    private static void failed(Exception e)
    {
        WindowedGuisMod.LOGGER.error("Inventory Profiles Next failed", e);
        present = false;
    }

    public static List<?> createWindowButtons(AbstractContainerScreen<?> child, int frameHeight, int blockedFrom, int blockedTo)
    {
        boolean hasProfiles = present && invoke(getProfiles, profileLoader) instanceof List<?> profiles && !profiles.isEmpty();
        List<?> buttons = createButtons(child, name -> !name.equals(SETTINGS_BUTTON) && !name.equals(EDITOR_BUTTON)
            && (hasProfiles || !name.equals(PROFILE_BAR)));
        if (buttons == null) return null;
        for (Object button : buttons)
        {
            if (button.getClass().getSimpleName().equals(PROFILE_BAR))
            {
                moveProfileBar(button, frameHeight + PROFILE_BAR_GAP, blockedFrom, blockedTo);
            }
        }
        return buttons;
    }

    private static void moveProfileBar(Object bar, int top, int blockedFrom, int blockedTo)
    {
        try
        {
            Object position = method(bar.getClass(), "getHints").invoke(bar);
            Class<?> type = position.getClass();
            int bottom = (int) method(type, "getBottom").invoke(position);
            if (blockedFrom >= top + bottom + PROFILE_BAR_HEIGHT || blockedTo <= top + bottom) return;
            Object moved = method(type, "copy").invoke(position, method(type, "getHorizontalOffset").invoke(position),
                method(type, "getTop").invoke(position), blockedTo - top, method(type, "getHide").invoke(position));
            method(bar.getClass(), "setHints").invoke(bar, moved);
        }
        catch (ReflectiveOperationException e)
        {
            failed(e);
        }
    }

    public static boolean isOver(List<?> buttons, double x, double y)
    {
        if (!present || buttons == null) return false;
        try
        {
            for (Object button : buttons)
            {
                if ((boolean) isVisible.invoke(button) && (boolean) contains.invoke(button, (int) x, (int) y)) return true;
            }
            return false;
        }
        catch (ReflectiveOperationException e)
        {
            failed(e);
            return false;
        }
    }

    public static List<Rect2i> partsOf(List<?> buttons)
    {
        if (!present || buttons == null) return List.of();
        List<Rect2i> areas = new ArrayList<>();
        try
        {
            for (Object button : buttons)
            {
                if (!(boolean) isVisible.invoke(button)) continue;
                for (Object part : (Iterable<?>) getParts.invoke(button))
                {
                    if (!(boolean) isVisible.invoke(part)) continue;
                    areas.add(new Rect2i((int) getX.invoke(part), (int) getY.invoke(part), (int) getWidth.invoke(part), (int) getHeight.invoke(part)));
                }
            }
        }
        catch (ReflectiveOperationException e)
        {
            failed(e);
        }
        return areas;
    }

    public static List<?> createDesktopButtons(AbstractContainerScreen<?> desktop)
    {
        return createButtons(desktop, SETTINGS_BUTTON::equals);
    }

    private static List<?> createButtons(AbstractContainerScreen<?> child, Predicate<String> wanted)
    {
        if (!present) return null;
        Minecraft mc = Minecraft.getInstance();
        Screen shown = mc.screen;
        mc.screen = child;
        try
        {
            showButtons(null);
            invoke(createButtons, screenHandler, child, ignoreAddedWidget);
            List<?> buttons = (List<?>) invoke(getButtons, screenHandler);
            return buttons == null ? null
                : new ArrayList<>(buttons.stream().filter(button -> wanted.test(button.getClass().getSimpleName())).toList());
        }
        finally
        {
            mc.screen = shown;
            showButtons(null);
        }
    }

    public static void showButtons(List<?> buttons)
    {
        if (!present) return;
        invoke(setButtons, screenHandler, buttons);
        invoke(setInputButtons, inputHandler, buttons);
    }

    public static void showDesktopButtons(List<?> buttons, int x, int y, boolean clickable)
    {
        if (!present || buttons == null) return;
        for (Object button : buttons) move(button, x, y);
        if (!present) return;
        showButtons(buttons);
        if (!clickable) invoke(setInputButtons, inputHandler, (Object) null);
    }

    private static void move(Object button, int x, int y)
    {
        try
        {
            Object position = method(button.getClass(), "getHints").invoke(button);
            method(position.getClass(), "setHorizontalOffset").invoke(position, x - number(settingsLeft));
            method(position.getClass(), "setTop").invoke(position, y - number(settingsTop));
        }
        catch (ReflectiveOperationException e)
        {
            failed(e);
        }
    }

    private static int number(Method setting) throws ReflectiveOperationException
    {
        Object option = setting.invoke(settings);
        return (int) method(option.getClass(), "getIntegerValue").invoke(option);
    }

    public static void renderTooltips(GuiGraphicsExtractor gg)
    {
        if (!present) return;
        try
        {
            renderTooltips.invoke(tooltips, newRenderContext(gg));
        }
        catch (ReflectiveOperationException e)
        {
            failed(e);
        }
    }

    public static boolean mouseClicked(double x, double y, int button)
    {
        return present && Boolean.TRUE.equals(invoke(clickButtons, inputHandler, inputContext, x, y, button));
    }

    public static boolean mouseScrolled(double x, double y, double delta)
    {
        return mouseClicked(x, y, delta > 0 ? SCROLL_UP : SCROLL_DOWN);
    }
}
