package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.client.Minecraft;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

final class RenamePopup extends TextPopup
{
    private static final int WIDTH = 164;
    private static final int ICON_SIZE = 18;
    private static final int GAP = 3;
    private static final int MAX_LENGTH = 32;
    private static final int TOOLTIP_OFFSET = 12;

    private Window window;
    private Tab tab;

    RenamePopup()
    {
        super(new TranslatableComponent("windowedguis.rename.title"), MAX_LENGTH);
    }

    void open(Window renamed)
    {
        window = renamed;
        tab = renamed.activeTab();
        box.setHint(tab.originalTitle().copy().withStyle(style -> style.withColor(GuiColors.TEXT_HINT.argb())));
        box.setValue(WindowNames.get(tab.savedKey).name());
        open();
    }

    @Override
    boolean isOpen()
    {
        if (super.isOpen() && (window.isClosed() || window.isMinimized() || window.activeTab() != tab)) close();
        return super.isOpen();
    }

    @Override
    Area area()
    {
        int height = ICON_SIZE + 2 * PADDING;
        Area space = Taskbar.workArea();
        return new Area(Mth.clamp(window.x(), space.x(), Math.max(space.x(), space.right() - WIDTH)),
            Mth.clamp(window.y(), space.y(), Math.max(space.y(), space.bottom() - height)), WIDTH, height);
    }

    private static Area iconArea(Area area)
    {
        return new Area(area.x() + PADDING, area.y() + PADDING, ICON_SIZE, ICON_SIZE);
    }

    @Override
    Area fieldArea(Area area)
    {
        int x = area.x() + PADDING + ICON_SIZE + GAP;
        return new Area(x, area.y() + (area.height() - FIELD_HEIGHT) / 2, area.right() - PADDING - x, FIELD_HEIGHT);
    }

    @Override
    void renderExtras(GuiGraphics gg, Area area, int mouseX, int mouseY)
    {
        Area icon = iconArea(area);
        boolean hovered = icon.contains(mouseX, mouseY);
        Sprite.TASKBAR_ENTRY.draw(gg, icon, hovered ? 1 : 0);
        tab.renderIcon(gg, icon.x() + 1, icon.y() + 1, ICON_SIZE - 2);
        if (hovered) gg.renderTooltip(Minecraft.getInstance().font, new TranslatableComponent("windowedguis.rename.icon"),
            area.x() - TOOLTIP_OFFSET + PADDING, area.bottom() + TOOLTIP_OFFSET + PADDING);
    }

    @Override
    void submit()
    {
        WindowNames.rename(tab.savedKey, box.getValue().trim());
        tab.applyName();
        close();
    }

    @Override
    void clickOutside()
    {
        submit();
    }

    @Override
    void clickInside(Area area, double mx, double my)
    {
        if (!iconArea(area).contains(mx, my)) return;
        ItemStack held = tab.child.getMenu().getCarried();
        WindowNames.setIcon(tab.savedKey, held.isEmpty() ? null : held.getItem());
    }
}
