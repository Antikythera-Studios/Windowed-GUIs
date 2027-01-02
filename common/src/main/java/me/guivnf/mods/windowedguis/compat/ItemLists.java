package me.guivnf.mods.windowedguis.compat;

import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.Area;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class ItemLists
{
    @FunctionalInterface
    public interface HitTest
    {
        boolean contains(int x, int y);
    }

    private static final int STEP = 6;
    private static final int FRAMES_TO_SETTLE = 3;
    private static final Field EMI_ENABLED = emiEnabledField();
    private static final Map<String, HitTest> SHOWN = new HashMap<>();
    private static BooleanSupplier jeiShown = () -> false;
    private static List<Area> areas = List.of();
    private static int framesLeft;

    static
    {
        watchEmi();
    }

    private ItemLists() {}

    private static Field emiEnabledField()
    {
        if (!Platform.isModLoaded("emi")) return null;
        try
        {
            return Class.forName("dev.emi.emi.config.EmiConfig").getField("enabled");
        }
        catch (ReflectiveOperationException e)
        {
            return null;
        }
    }

    private static void watchEmi()
    {
        if (!Platform.isModLoaded("emi")) return;
        try
        {
            Method hovered = Class.forName("dev.emi.emi.screen.EmiScreenManager").getMethod("getHoveredPanel", int.class, int.class);
            watch("emi", (x, y) -> isEmiShown() && call(hovered, null, x, y) != null);
        }
        catch (ReflectiveOperationException e)
        {
            WindowedGuisMod.LOGGER.warn("Windows will not avoid the item list of this EMI version", e);
        }
    }

    public static void watchOverlay(String name, Object overlay)
    {
        for (Field field : overlay.getClass().getDeclaredFields())
        {
            Method contains = Arrays.stream(field.getType().getMethods()).filter(ItemLists::isHitTest).findFirst().orElse(null);
            if (contains == null) continue;
            try
            {
                field.setAccessible(true);
                Object contents = field.get(overlay);
                Method shown = overlay.getClass().getMethod("isListDisplayed");
                watch(name, (x, y) -> Boolean.TRUE.equals(call(shown, overlay))
                    && Boolean.TRUE.equals(call(contains, contents, (double) x, (double) y)));
                return;
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                WindowedGuisMod.LOGGER.warn("Windows will not avoid {}", name, e);
            }
        }
    }

    private static boolean isHitTest(Method method)
    {
        return method.getReturnType() == boolean.class && Arrays.equals(method.getParameterTypes(), new Class<?>[]{double.class, double.class});
    }

    private static Object call(Method method, Object on, Object... args)
    {
        try
        {
            return method.invoke(on, args);
        }
        catch (ReflectiveOperationException e)
        {
            return null;
        }
    }

    public static void watch(String name, HitTest list)
    {
        SHOWN.put(name, list);
    }

    public static void unwatch(String name)
    {
        SHOWN.remove(name);
    }

    public static void setJeiShown(BooleanSupplier shown)
    {
        jeiShown = shown;
    }

    public static boolean isReiCovered()
    {
        return isEmiShown() || jeiShown.getAsBoolean();
    }

    private static boolean isEmiShown()
    {
        try
        {
            return EMI_ENABLED != null && EMI_ENABLED.getBoolean(null);
        }
        catch (IllegalAccessException e)
        {
            return false;
        }
    }

    public static void lookAgainSoon()
    {
        framesLeft = FRAMES_TO_SETTLE;
    }

    public static boolean lookAgain(Area screen)
    {
        if (framesLeft == 0 || --framesLeft > 0) return false;
        List<Area> before = areas;
        areas = find(screen);
        return !areas.equals(before);
    }

    public static List<Area> areas()
    {
        return areas;
    }

    public static Area uncovered(Area space)
    {
        int left = space.x();
        int right = space.right();
        int middle = space.x() + space.width() / 2;
        for (Area area : areas)
        {
            if (area.x() >= middle) right = Math.min(right, area.x());
            else if (area.right() <= middle) left = Math.max(left, area.right());
        }
        return new Area(left, space.y(), right - left, space.height());
    }

    private static List<Area> find(Area screen)
    {
        int middle = screen.x() + screen.width() / 2;
        List<Area> found = new ArrayList<>();
        for (HitTest list : SHOWN.values())
        {
            addBounds(found, list, screen.x(), middle, screen);
            addBounds(found, list, middle, screen.right(), screen);
        }
        return found;
    }

    private static void addBounds(List<Area> found, HitTest list, int from, int to, Area screen)
    {
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (int y = screen.y() + STEP / 2; y < screen.bottom(); y += STEP)
        {
            for (int x = from + STEP / 2; x < to; x += STEP)
            {
                if (!list.contains(x, y)) continue;
                left = Math.min(left, x - STEP / 2);
                right = Math.max(right, x + STEP / 2);
                top = Math.min(top, y - STEP / 2);
                bottom = Math.max(bottom, y + STEP / 2);
            }
        }
        if (left < right) found.add(new Area(left, top, right - left, bottom - top));
    }
}
