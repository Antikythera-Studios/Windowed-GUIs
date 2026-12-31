package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.draw.SpriteElement;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.client.window.WindowTooltipPositioner;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin
{
    @Shadow @Final private Matrix3x2fStack pose;

    @Shadow
    private void setTooltipForNextFrameInternal(Font font, List<ClientTooltipComponent> lines, int x, int y,
                                                ClientTooltipPositioner positioner, Identifier style, boolean replaceExisting) {}

    @Unique
    private static boolean windowedguis$isFramed()
    {
        return WindowManager.isRenderingInWindow() || WindowManager.isFinalTooltipPass();
    }

    @Inject(method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;)V",
            at = @At("HEAD"), cancellable = true)
    private void windowedguis$drawAboveWindows(Font font, List<ClientTooltipComponent> lines, int x, int y,
                                               ClientTooltipPositioner positioner, Identifier style, CallbackInfo ci)
    {
        if (!windowedguis$isFramed()) return;
        setTooltipForNextFrameInternal(font, lines, x, y, positioner, style, true);
        ci.cancel();
    }

    @ModifyVariable(method = "setTooltipForNextFrameInternal", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int windowedguis$onScreenX(int x)
    {
        return windowedguis$isFramed() ? Math.round(x * pose.m00 + pose.m20) : x;
    }

    @ModifyVariable(method = "setTooltipForNextFrameInternal", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int windowedguis$onScreenY(int y)
    {
        return windowedguis$isFramed() ? Math.round(y * pose.m11 + pose.m21) : y;
    }

    @ModifyVariable(method = "setTooltipForNextFrameInternal", at = @At("HEAD"), argsOnly = true)
    private ClientTooltipPositioner windowedguis$keepBesideWidget(ClientTooltipPositioner positioner)
    {
        return windowedguis$isFramed() ? WindowTooltipPositioner.wrap(positioner, pose) : positioner;
    }

    @Inject(method = "containsPointInScissor", at = @At("HEAD"), cancellable = true)
    private void windowedguis$isVisibleInWindow(int x, int y, CallbackInfoReturnable<Boolean> cir)
    {
        if (!WindowManager.isRenderingInWindow()) return;
        ScreenRectangle scissor = SpriteElement.scissorOf((GuiGraphicsExtractor) (Object) this);
        cir.setReturnValue(scissor == null
            || scissor.containsPoint((int) Math.floor(x * pose.m00 + pose.m20), (int) Math.floor(y * pose.m11 + pose.m21)));
    }
}
