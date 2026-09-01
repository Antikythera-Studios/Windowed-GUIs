package me.guivnf.mods.windowedguis.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;

public final class IconRenderCompat
{
    private static final Set<String> ITEM_NAMES =
        Set.of("renderAndDecorateItem", "m_115203_", "method_4023");
    private static final Set<String> ENTITY_NAMES =
        Set.of("renderEntityInInventory", "m_98850_", "method_2486");

    private static final boolean MODERN_ITEM = hasMethod(
        ItemRenderer.class, PoseStack.class, ItemStack.class, int.class, int.class);
    private static final boolean MODERN_ENTITY = hasMethod(
        InventoryScreen.class, PoseStack.class, int.class, int.class, int.class,
        float.class, float.class, LivingEntity.class);

    private static final MethodHandle LEGACY_ITEM = MODERN_ITEM ? null : resolve(
        ItemRenderer.class, ITEM_NAMES, ItemStack.class, int.class, int.class);
    private static final MethodHandle LEGACY_ENTITY = MODERN_ENTITY ? null : resolve(
        InventoryScreen.class, ENTITY_NAMES, int.class, int.class, int.class,
        float.class, float.class, LivingEntity.class);

    private IconRenderCompat() {}

    public static void renderItem(PoseStack ps, ItemStack stack, int x, int y)
    {
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        if (MODERN_ITEM)
        {
            renderer.renderAndDecorateItem(ps, stack, x, y);
            return;
        }
        if (LEGACY_ITEM == null) return;
        try { LEGACY_ITEM.invoke(renderer, stack, x, y); }
        catch (Throwable ignored) { }
    }

    public static boolean renderEntity(PoseStack ps, int x, int y, int scale, LivingEntity entity)
    {
        try
        {
            if (MODERN_ENTITY)
            {
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                    ps, x, y, scale, 0.0f, 0.0f, entity);
                return true;
            }
            if (LEGACY_ENTITY == null) return false;
            LEGACY_ENTITY.invoke(x, y, scale, 0.0f, 0.0f, entity);
            return true;
        }
        catch (Throwable ignored) { return false; }
    }

    private static boolean hasMethod(Class<?> owner, Class<?>... params)
    {
        return find(owner, null, params) != null;
    }

    private static MethodHandle resolve(Class<?> owner, Set<String> names, Class<?>... params)
    {
        Method m = find(owner, names, params);
        if (m == null) return null;
        try
        {
            m.setAccessible(true);
            return MethodHandles.lookup().unreflect(m);
        }
        catch (Throwable ignored) { return null; }
    }

    private static Method find(Class<?> owner, Set<String> names, Class<?>... params)
    {
        Method fallback = null;
        for (Method m : owner.getMethods())
        {
            if (!Arrays.equals(m.getParameterTypes(), params)) continue;
            if (names == null) return m;
            if (names.contains(m.getName())) return m;
            fallback = fallback == null ? m : fallback;
        }
        return names == null ? null : fallback;
    }
}
