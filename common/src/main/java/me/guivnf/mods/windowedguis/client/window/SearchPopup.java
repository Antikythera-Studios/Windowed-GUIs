package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.client.Minecraft;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

final class SearchPopup extends TextPopup
{
    private static final int WIDTH = 140;
    private static final int LINE_HEIGHT = 12;
    private static final int MAX_LENGTH = 64;
    private static final int REFRESH_TICKS = 10;
    private static final char MOD_PREFIX = '@';
    private static final float ABOVE_ITEMS = 250f;

    private final Map<ItemStack, Boolean> matches = new WeakHashMap<>();
    private String query = "";
    private int age;
    private int itemCount;
    private int windowCount;

    SearchPopup()
    {
        super(new TranslatableComponent("windowedguis.search.title"), MAX_LENGTH);
        box.setHint(new TranslatableComponent("windowedguis.search.hint").withStyle(style -> style.withColor(GuiColors.TEXT_HINT.argb())));
        box.setResponder(text ->
        {
            query = text.trim().toLowerCase(Locale.ROOT);
            refresh();
        });
    }

    @Override
    Area area()
    {
        int height = FIELD_HEIGHT + 2 * PADDING + (query.isEmpty() ? 0 : LINE_HEIGHT);
        Area anchor = Taskbar.searchAnchor();
        if (anchor != null) return Taskbar.beside(anchor, WIDTH, height, 2);
        Area space = Taskbar.workArea();
        return new Area(space.x() + (space.width() - WIDTH) / 2, space.y() + 2, WIDTH, height);
    }

    @Override
    Area fieldArea(Area area)
    {
        return new Area(area.x() + PADDING, area.y() + PADDING, area.width() - 2 * PADDING, FIELD_HEIGHT);
    }

    @Override
    void renderExtras(GuiGraphics gg, Area area, int mouseX, int mouseY)
    {
        if (query.isEmpty()) return;
        Component result = itemCount == 0 ? new TranslatableComponent("windowedguis.search.nothing")
            : new TranslatableComponent("windowedguis.search.found", itemCount, windowCount);
        gg.drawString(Minecraft.getInstance().font, result, area.x() + PADDING + 1,
            area.y() + PADDING + FIELD_HEIGHT + 3, GuiColors.TEXT.argb(), false);
    }

    @Override
    void submit()
    {
        box.focus(false);
    }

    @Override
    void clickInside(Area area, double mx, double my) {}

    @Override
    void tick()
    {
        super.tick();
        if (isOpen() && ++age % REFRESH_TICKS == 0) refresh();
    }

    void renderSlot(GuiGraphics gg, Slot slot)
    {
        if (!isOpen() || query.isEmpty() || !slot.hasItem()) return;
        gg.pose().pushPose();
        gg.pose().translate(0f, 0f, ABOVE_ITEMS);
        (matches(slot.getItem()) ? Sprite.SEARCH_MATCH : Sprite.SEARCH_OTHER).draw(gg, slot.x, slot.y, 0, 0);
        gg.pose().popPose();
    }

    private void refresh()
    {
        matches.clear();
        itemCount = 0;
        windowCount = 0;
        if (query.isEmpty()) return;
        Set<Integer> countedInventorySlots = new HashSet<>();
        for (Window window : WindowManager.getAllOpenWindows())
        {
            int before = itemCount;
            for (Tab tab : window.getTabs())
            {
                for (Slot slot : tab.child.getMenu().slots)
                {
                    if (!slot.hasItem() || !matches(slot.getItem())) continue;
                    boolean inInventory = slot.container instanceof Inventory;
                    if (!inInventory || countedInventorySlots.add(slot.getContainerSlot())) itemCount += slot.getItem().getCount();
                }
            }
            if (itemCount > before) windowCount++;
        }
    }

    private boolean matches(ItemStack stack)
    {
        return matches.computeIfAbsent(stack, this::isMatch);
    }

    private boolean isMatch(ItemStack stack)
    {
        for (String word : query.split("\\s+"))
        {
            if (word.isEmpty()) continue;
            boolean found = word.charAt(0) == MOD_PREFIX
                ? Registry.ITEM.getKey(stack.getItem()).getNamespace().contains(word.substring(1))
                : tooltip(stack).contains(word);
            if (!found) return false;
        }
        return true;
    }

    private static String tooltip(ItemStack stack)
    {
        try
        {
            List<Component> lines = stack.getTooltipLines(Minecraft.getInstance().player, TooltipFlag.Default.NORMAL);
            StringBuilder text = new StringBuilder();
            for (Component line : lines) text.append(line.getString()).append('\n');
            return text.toString().toLowerCase(Locale.ROOT);
        }
        catch (RuntimeException e)
        {
            return stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        }
    }
}
