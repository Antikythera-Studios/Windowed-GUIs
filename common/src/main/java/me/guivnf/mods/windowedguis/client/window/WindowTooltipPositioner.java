package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;
import org.joml.Vector2i;
import org.joml.Vector2ic;

public record WindowTooltipPositioner(ClientTooltipPositioner original, Matrix3x2f frame) implements ClientTooltipPositioner
{
    public static ClientTooltipPositioner wrap(ClientTooltipPositioner positioner, Matrix3x2fc frame)
    {
        return positioner == DefaultTooltipPositioner.INSTANCE || positioner instanceof WindowTooltipPositioner
            ? positioner
            : new WindowTooltipPositioner(positioner, new Matrix3x2f(frame));
    }

    @Override
    public Vector2ic positionTooltip(int screenWidth, int screenHeight, int mouseX, int mouseY, int width, int height)
    {
        Matrix3x2f back = frame.invert(new Matrix3x2f());
        Vector2f mouse = back.transformPosition(new Vector2f(mouseX, mouseY));
        Vector2f end = back.transformPosition(new Vector2f(screenWidth, screenHeight));
        Vector2ic inFrame = original.positionTooltip(Mth.floor(end.x), Mth.floor(end.y), Math.round(mouse.x), Math.round(mouse.y), width, height);
        Vector2f position = frame.transformPosition(new Vector2f(inFrame.x(), inFrame.y()));
        return new Vector2i(Mth.clamp(Math.round(position.x), 4, Math.max(4, screenWidth - width - 4)),
            Mth.clamp(Math.round(position.y), 4, Math.max(4, screenHeight - height - 4)));
    }
}
