package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.util.Mth;
import net.minecraft.util.Util;

final class PeekView
{
    private static final float FADE_MS = 120f;
    private static final float WORLD_STRENGTH = 0.88f;

    private boolean held;
    private float amount;
    private long lastFrameMs;

    void setHeld(boolean value)
    {
        held = value;
    }

    boolean isActive()
    {
        return held;
    }

    void update()
    {
        long now = Util.getMillis();
        float step = Math.min(1f, (now - lastFrameMs) / FADE_MS);
        lastFrameMs = now;
        amount = Mth.clamp(amount + (held ? step : -step), 0f, 1f);
    }

    float opacity()
    {
        return 1f - amount * WORLD_STRENGTH;
    }

    void release()
    {
        amount = 0f;
    }
}
