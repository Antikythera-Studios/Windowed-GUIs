package me.guivnf.mods.windowedguis.mixin.accessor;

import net.minecraft.client.gui.components.Widget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(Screen.class)
public interface ScreenAccessor
{
    @Accessor("renderables")
    List<Widget> windowedguis$getRenderables();

    @Accessor("children")
    List<GuiEventListener> windowedguis$getChildren();

    @Accessor("narratables")
    List<NarratableEntry> windowedguis$getNarratables();
}
