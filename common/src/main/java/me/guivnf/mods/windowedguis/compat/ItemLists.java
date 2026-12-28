package me.guivnf.mods.windowedguis.compat;

import dev.architectury.platform.Platform;

import java.lang.reflect.Field;
import java.util.function.BooleanSupplier;

public final class ItemLists
{
    private static final Field EMI_ENABLED = emiEnabledField();
    private static BooleanSupplier jeiShown = () -> false;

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
}
