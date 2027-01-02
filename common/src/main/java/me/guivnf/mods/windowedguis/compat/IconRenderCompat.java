package me.guivnf.mods.windowedguis.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class IconRenderCompat
{
    private IconRenderCompat() {}

    public static void renderItem(PoseStack pose, ItemStack stack, int x, int y)
    {
        atPose(pose, () -> Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y));
    }

    public static void renderItemDecorations(PoseStack pose, Font font, ItemStack stack, int x, int y)
    {
        atPose(pose, () -> Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y));
    }

    public static boolean renderEntity(PoseStack pose, int x, int y, int scale, LivingEntity entity)
    {
        try
        {
            atPose(pose, () -> InventoryScreen.renderEntityInInventory(x, y, scale, 0f, 0f, entity));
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
}
