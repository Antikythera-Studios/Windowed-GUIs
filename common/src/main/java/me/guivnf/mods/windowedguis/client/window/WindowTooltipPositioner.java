package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector2i;
import org.joml.Vector2ic;

public record WindowTooltipPositioner(ClientTooltipPositioner original) implements ClientTooltipPositioner
{
    public static ClientTooltipPositioner wrap(ClientTooltipPositioner positioner)
    {
        return positioner instanceof WindowTooltipPositioner ? positioner : new WindowTooltipPositioner(positioner);
    }

    @Override
    public Vector2ic positionTooltip(int screenWidth, int screenHeight, int mouseX, int mouseY, int width, int height)
    {
        Matrix4f window = RenderSystem.getModelViewMatrix();
        float scale = window.m00();
        float left = window.m30();
        float top = window.m31();
        if (scale <= 0f || scale == 1f && left == 0f && top == 0f)
        {
            return original.positionTooltip(screenWidth, screenHeight, mouseX, mouseY, width, height);
        }
        Vector2ic onScreen = original.positionTooltip(screenWidth, screenHeight, Math.round(left + mouseX * scale),
            Math.round(top + mouseY * scale), Mth.ceil(width * scale), Mth.ceil(height * scale));
        return new Vector2i(Math.round((onScreen.x() - left) / scale), Math.round((onScreen.y() - top) / scale));
    }
}
