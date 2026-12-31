package me.guivnf.mods.windowedguis.mixin.accessor;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor
{
    @Accessor("imageWidth")
    int windowedguis$getImageWidth();

    @Accessor("imageHeight")
    int windowedguis$getImageHeight();

    @Mutable
    @Accessor("imageWidth")
    void windowedguis$setImageWidth(int v);

    @Mutable
    @Accessor("imageHeight")
    void windowedguis$setImageHeight(int v);

    @Accessor("inventoryLabelY")
    int windowedguis$getInventoryLabelY();

    @Accessor("leftPos")
    int windowedguis$getLeftPos();

    @Accessor("leftPos")
    void windowedguis$setLeftPos(int v);

    @Accessor("topPos")
    int windowedguis$getTopPos();

    @Accessor("topPos")
    void windowedguis$setTopPos(int v);

    @Invoker("extractSlot")
    void windowedguis$renderSlot(GuiGraphicsExtractor gg, Slot slot, int mouseX, int mouseY);

    @Invoker("getHoveredSlot")
    @Nullable
    Slot windowedguis$findSlot(double mouseX, double mouseY);

    @Accessor("hoveredSlot")
    @Nullable
    Slot windowedguis$getHoveredSlot();

    @Invoker("hasClickedOutside")
    boolean windowedguis$hasClickedOutside(double mx, double my, int left, int top);

    @Invoker("slotClicked")
    void windowedguis$slotClicked(Slot slot, int slotId, int button, ContainerInput type);

    @Invoker("extractTooltip")
    void windowedguis$invokeRenderTooltip(GuiGraphicsExtractor gg, int mx, int my);
}
