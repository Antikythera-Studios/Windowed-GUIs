package me.guivnf.mods.windowedguis.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;

public final class IconRenderCompat
{
    private static final Class<?>[] ITEM = {ItemStack.class, int.class, int.class};
    private static final Class<?>[] DECORATIONS = {Font.class, ItemStack.class, int.class, int.class};
    private static final Class<?>[] ENTITY = {int.class, int.class, int.class, float.class, float.class, LivingEntity.class};

    private static final Method OLD_ITEM = find(ItemRenderer.class, Set.of("renderAndDecorateItem", "m_115203_", "method_4023"), ITEM);
    private static final Method OLD_DECORATIONS = find(ItemRenderer.class,
        Set.of("renderGuiItemDecorations", "m_115169_", "method_4025"), DECORATIONS);
    private static final Method OLD_ENTITY = find(InventoryScreen.class,
        Set.of("renderEntityInInventory", "m_98850_", "method_2486"), ENTITY);

    private IconRenderCompat() {}

    public static void renderItem(PoseStack pose, ItemStack stack, int x, int y)
    {
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        if (OLD_ITEM == null) renderer.renderAndDecorateItem(pose, stack, x, y);
        else atPose(pose, () -> invoke(OLD_ITEM, renderer, stack, x, y));
    }

    public static void renderItemDecorations(PoseStack pose, Font font, ItemStack stack, int x, int y)
    {
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        if (OLD_DECORATIONS == null) renderer.renderGuiItemDecorations(pose, font, stack, x, y);
        else atPose(pose, () -> invoke(OLD_DECORATIONS, renderer, font, stack, x, y));
    }

    public static boolean renderEntity(PoseStack pose, int x, int y, int scale, LivingEntity entity)
    {
        try
        {
            if (OLD_ENTITY == null) InventoryScreen.renderEntityInInventoryFollowsMouse(pose, x, y, scale, 0f, 0f, entity);
            else atPose(pose, () -> invoke(OLD_ENTITY, null, x, y, scale, 0f, 0f, entity));
            return true;
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    private static void atPose(PoseStack pose, Runnable rendering)
    {
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.mulPoseMatrix(pose.last().pose());
        RenderSystem.applyModelViewMatrix();
        try
        {
            rendering.run();
        }
        finally
        {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void invoke(Method method, Object owner, Object... arguments)
    {
        try
        {
            method.invoke(owner, arguments);
        }
        catch (InvocationTargetException | IllegalAccessException e)
        {
            throw new IllegalStateException(e.getCause() == null ? e : e.getCause());
        }
    }

    private static Method find(Class<?> owner, Set<String> names, Class<?>[] parameters)
    {
        return Arrays.stream(owner.getMethods())
            .filter(method -> names.contains(method.getName()) && Arrays.equals(method.getParameterTypes(), parameters))
            .findFirst().orElse(null);
    }
}
