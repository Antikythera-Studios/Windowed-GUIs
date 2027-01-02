package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class HeldTooltips
{
    private static List<Runnable> held;

    private HeldTooltips() {}

    static List<Runnable> during(Runnable rendering)
    {
        List<Runnable> outer = held;
        List<Runnable> collected = new ArrayList<>();
        held = collected;
        try
        {
            rendering.run();
        }
        finally
        {
            held = outer;
        }
        return collected;
    }

    public static boolean hold(PoseStack pose, Runnable tooltip)
    {
        if (held == null) return false;
        Matrix4f position = new Matrix4f(pose.last().pose());
        held.add(() ->
        {
            pose.pushPose();
            pose.last().pose().set(position);
            tooltip.run();
            pose.popPose();
        });
        return true;
    }
}
