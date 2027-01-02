package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;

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
        Matrix4f position = pose.last().pose().copy();
        held.add(() ->
        {
            pose.pushPose();
            pose.last().pose().load(position);
            tooltip.run();
            pose.popPose();
        });
        return true;
    }
}
