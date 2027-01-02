package me.guivnf.mods.windowedguis.client.draw;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;

public record WindowTransform(float scale, float left, float top)
{
    public static WindowTransform current()
    {
        try (MemoryStack stack = MemoryStack.stackPush())
        {
            FloatBuffer values = stack.mallocFloat(16);
            RenderSystem.getModelViewMatrix().store(values);
            return new WindowTransform(values.get(0), values.get(12), values.get(13));
        }
    }
}
