package me.guivnf.mods.windowedguis.client.draw;

public final class TooltipPlacement
{
    private static TooltipPositioner positioner = TooltipPositioner.BESIDE_MOUSE;

    private TooltipPlacement() {}

    public static TooltipPositioner current()
    {
        return positioner;
    }

    public static void with(TooltipPositioner wanted, Runnable tooltip)
    {
        TooltipPositioner before = positioner;
        positioner = wanted;
        try
        {
            tooltip.run();
        }
        finally
        {
            positioner = before;
        }
    }
}
