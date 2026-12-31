package me.guivnf.mods.windowedguis.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.minecraft.client.renderer.Rect2i;

@EmiEntrypoint
public final class WindowedGuisEmiPlugin implements EmiPlugin
{
    @Override
    public void register(EmiRegistry registry)
    {
        registry.addExclusionArea(DesktopScreen.class, (desktop, areas) ->
        {
            for (Rect2i area : desktop.getReservedAreas())
            {
                areas.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
            }
        });
    }
}
