package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.HeldTooltips;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.client.window.WindowTooltipPositioner;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin
{
    @Shadow
    private void renderTooltipInternal(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner) {}

    @Inject(method = "renderTooltipInternal", at = @At("HEAD"), cancellable = true)
    private void windowedguis$holdTooltip(Font font, List<ClientTooltipComponent> lines, int x, int y,
                                          ClientTooltipPositioner positioner, CallbackInfo ci)
    {
        if (HeldTooltips.hold((GuiGraphics) (Object) this, () -> renderTooltipInternal(font, lines, x, y, positioner))) ci.cancel();
    }

    @ModifyVariable(method = "renderTooltipInternal", at = @At("HEAD"), argsOnly = true)
    private ClientTooltipPositioner windowedguis$keepOnScreen(ClientTooltipPositioner positioner)
    {
        return WindowManager.isRenderingInWindow() || WindowManager.isFinalTooltipPass()
            ? WindowTooltipPositioner.wrap(positioner)
            : positioner;
    }
}
