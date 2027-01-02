package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.client.draw.Point;
import me.guivnf.mods.windowedguis.client.draw.TooltipPlacement;
import me.guivnf.mods.windowedguis.client.draw.TooltipPositioner;
import me.guivnf.mods.windowedguis.client.window.HeldTooltips;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.client.window.WindowTooltipPositioner;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(Screen.class)
public abstract class ScreenTooltipMixin
{
    @Unique
    private static final int UNLIMITED = 1 << 20;

    @Shadow public int width;
    @Shadow public int height;
    @Shadow protected Font font;

    @Unique private Point windowedguis$placed;

    @Shadow
    private void renderTooltipInternal(PoseStack pose, List<ClientTooltipComponent> lines, int x, int y) {}

    @Inject(method = "renderTooltipInternal", at = @At("HEAD"), cancellable = true)
    private void windowedguis$holdTooltip(PoseStack pose, List<ClientTooltipComponent> lines, int x, int y, CallbackInfo ci)
    {
        TooltipPositioner positioner = TooltipPlacement.current();
        if (HeldTooltips.hold(pose, () -> TooltipPlacement.with(positioner, () -> renderTooltipInternal(pose, lines, x, y))))
        {
            ci.cancel();
            return;
        }
        windowedguis$placed = windowedguis$place(positioner, lines, x, y);
    }

    @Unique
    private Point windowedguis$place(TooltipPositioner positioner, List<ClientTooltipComponent> lines, int x, int y)
    {
        boolean keepOnScreen = WindowManager.isRenderingInWindow() || WindowManager.isFinalTooltipPass();
        if (lines.isEmpty() || !keepOnScreen && positioner == TooltipPositioner.BESIDE_MOUSE) return null;
        int tooltipWidth = 0;
        int tooltipHeight = lines.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent line : lines)
        {
            tooltipWidth = Math.max(tooltipWidth, line.getWidth(font));
            tooltipHeight += line.getHeight();
        }
        return (keepOnScreen ? WindowTooltipPositioner.wrap(positioner) : positioner)
            .positionTooltip((Screen) (Object) this, x, y, tooltipWidth, tooltipHeight);
    }

    @ModifyVariable(method = "renderTooltipInternal", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private int windowedguis$placeX(int x)
    {
        return windowedguis$placed == null ? x : windowedguis$placed.x() - 12;
    }

    @ModifyVariable(method = "renderTooltipInternal", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private int windowedguis$placeY(int y)
    {
        return windowedguis$placed == null ? y : windowedguis$placed.y() + 12;
    }

    @Redirect(method = "renderTooltipInternal",
              at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;width:I", opcode = Opcodes.GETFIELD))
    private int windowedguis$keepX(Screen screen)
    {
        return windowedguis$placed == null ? screen.width : UNLIMITED;
    }

    @Redirect(method = "renderTooltipInternal",
              at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;height:I", opcode = Opcodes.GETFIELD))
    private int windowedguis$keepY(Screen screen)
    {
        return windowedguis$placed == null ? screen.height : UNLIMITED;
    }
}
