package me.guivnf.mods.windowedguis.mixin.accessor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor
{
    @Accessor("imageWidth")
    int windowedguis$getImageWidth();

    @Accessor("imageHeight")
    int windowedguis$getImageHeight();

    @Accessor("imageHeight")
    void windowedguis$setImageHeight(int v);

    @Accessor("inventoryLabelY")
    int windowedguis$getInventoryLabelY();

    @Invoker("renderBg")
    void windowedguis$renderBg(GuiGraphics gg, float partial, int mx, int my);

    @Accessor("leftPos")
    int windowedguis$getLeftPos();

    @Accessor("leftPos")
    void windowedguis$setLeftPos(int v);

    @Accessor("topPos")
    int windowedguis$getTopPos();

    @Accessor("topPos")
    void windowedguis$setTopPos(int v);

    @Invoker("renderSlot")
    void windowedguis$renderSlot(GuiGraphics gg, Slot slot);

    @Invoker("findSlot")
    @Nullable
    Slot windowedguis$findSlot(double mouseX, double mouseY);

    @Accessor("hoveredSlot")
    @Nullable
    Slot windowedguis$getHoveredSlot();

    @Invoker("hasClickedOutside")
    boolean windowedguis$hasClickedOutside(double mx, double my, int left, int top, int button);

    @Invoker("slotClicked")
    void windowedguis$slotClicked(Slot slot, int slotId, int button, ClickType type);

    @Invoker("renderTooltip")
    void windowedguis$invokeRenderTooltip(GuiGraphics gg, int mx, int my);
}
