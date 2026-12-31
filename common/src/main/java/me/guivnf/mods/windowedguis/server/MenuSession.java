package me.guivnf.mods.windowedguis.server;

import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerMenuAccessor;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

public final class MenuSession
{
    private static final int MAX_OPEN = 64;
    private static final int INTERACTION_TICKS = 20;

    private final ServerPlayer player;
    private final Map<Integer, AbstractContainerMenu> open = new LinkedHashMap<>();
    private final Map<AbstractContainerMenu, Integer> hostSlots = new IdentityHashMap<>();

    private InteractionHand usingHand;
    private boolean opening;
    private boolean closing;
    private boolean background;
    private boolean keepCursor;
    private boolean clientOutdated;
    private boolean sameVersion = true;
    private boolean warned;
    private AbstractContainerMenu closingMenu;
    private ItemStack savedCursor = ItemStack.EMPTY;
    private AbstractContainerMenu entered;
    private AbstractContainerMenu beforeEnter;
    private int announcedId = -1;
    private int interactionId;
    private int interactionTicks;
    private final Map<AbstractContainerMenu, Set<Integer>> uncertainResults = new IdentityHashMap<>();

    public MenuSession(ServerPlayer player)
    {
        this.player = player;
    }

    public static MenuSession of(ServerPlayer player)
    {
        return ((MenuSessionHolder) player).windowedguis$menuSession();
    }

    public boolean isSameVersion()
    {
        return sameVersion;
    }

    public void setSameVersion(boolean value)
    {
        sameVersion = value;
    }

    public void keepVersion(MenuSession before)
    {
        sameVersion = before.sameVersion;
        warned = before.warned;
    }

    public void warnOldClient()
    {
        if (warned) return;
        warned = true;
        player.sendSystemMessage(Component.translatableWithFallback("windowedguis.version.you_old",
            "Windowed GUIs does not work here: your version is older than the server's. Update the mod on your side.").withStyle(ChatFormatting.YELLOW));
    }

    private boolean keepsMenusOpen()
    {
        return WindowedGuisNet.isClientSupported(player);
    }

    public void announceMenu()
    {
        if (!keepsMenusOpen()) return;
        uncertainSlots(player.containerMenu);
        int id = player.containerMenu.containerId;
        if (id == announcedId) return;
        announcedId = id;
        WindowedGuisNet.sendMenuContext(player, id);
    }

    public void beginInteraction(int id)
    {
        interactionId = id;
        interactionTicks = INTERACTION_TICKS;
    }

    public void announceOrigin(int containerId)
    {
        if (keepsMenusOpen()) WindowedGuisNet.sendMenuOrigin(player, containerId, interactionId);
        interactionId = 0;
    }

    public Collection<AbstractContainerMenu> menus()
    {
        return Collections.unmodifiableCollection(open.values());
    }

    public AbstractContainerMenu get(int containerId)
    {
        return containerId == 0 ? player.inventoryMenu : open.get(containerId);
    }

    public boolean isIdInUse(int containerId)
    {
        return open.containsKey(containerId);
    }

    private boolean isOpen(AbstractContainerMenu menu)
    {
        return menu == player.inventoryMenu || open.get(menu.containerId) == menu;
    }

    public void track(AbstractContainerMenu menu)
    {
        if (isOpen(menu)) return;
        AbstractContainerMenu clash = open.get(menu.containerId);
        if (clash != null) close(clash, true);
        if (open.size() >= MAX_OPEN) closeAndNotify(open.values().iterator().next());

        MenuLink.link(menu, player.inventoryMenu);
        open.put(menu.containerId, menu);
        if (usingHand != null)
        {
            hostSlots.put(menu, usingHand == InteractionHand.MAIN_HAND
                ? player.getInventory().getSelectedSlot()
                : Inventory.SLOT_OFFHAND);
        }
    }

    private void forget(AbstractContainerMenu menu)
    {
        open.remove(menu.containerId, menu);
        hostSlots.remove(menu);
    }

    public void setUsingHand(InteractionHand hand)
    {
        usingHand = hand;
    }

    public void setOpening(boolean value)
    {
        opening = value;
    }

    public boolean beginServerClose()
    {
        if (opening && keepsMenusOpen()) return false;
        closing = true;
        keepCursor = background;
        return true;
    }

    public void endServerClose()
    {
        closing = false;
        keepCursor = false;
    }

    public boolean beforeRemoved()
    {
        AbstractContainerMenu menu = player.containerMenu;
        if (!closing && keepsMenusOpen() && menu != player.inventoryMenu && isOpen(menu)) return false;
        closingMenu = menu;
        if (keepCursor)
        {
            savedCursor = player.inventoryMenu.getCarried();
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        return true;
    }

    public void afterRemoved()
    {
        if (closingMenu != null) forget(closingMenu);
        closingMenu = null;
        restoreCursor();
    }

    private void restoreCursor()
    {
        if (savedCursor.isEmpty()) return;
        ItemStack cursor = savedCursor;
        savedCursor = ItemStack.EMPTY;
        if (player.inventoryMenu.getCarried().isEmpty()) player.inventoryMenu.setCarried(cursor);
        else player.getInventory().placeItemBackInInventory(cursor);
    }

    private void run(AbstractContainerMenu menu, Runnable action)
    {
        AbstractContainerMenu before = player.containerMenu;
        player.containerMenu = menu;
        try
        {
            action.run();
        }
        finally
        {
            restoreActive(menu, before);
        }
    }

    private void restoreActive(AbstractContainerMenu menu, AbstractContainerMenu before)
    {
        AbstractContainerMenu now = player.containerMenu;
        if (now == menu || now == player.inventoryMenu)
        {
            player.containerMenu = isOpen(before) ? before : player.inventoryMenu;
        }
    }

    public void enter(AbstractContainerMenu menu)
    {
        exit();
        beforeEnter = player.containerMenu;
        entered = menu;
        player.containerMenu = menu;
    }

    public void enterClosing(AbstractContainerMenu menu)
    {
        enter(menu);
        closing = true;
    }

    public void exit()
    {
        closing = false;
        if (entered == null) return;
        AbstractContainerMenu menu = entered;
        AbstractContainerMenu before = beforeEnter;
        entered = null;
        beforeEnter = null;
        restoreActive(menu, before);
    }

    public void focus(int containerId)
    {
        AbstractContainerMenu menu = get(containerId);
        if (menu != null) player.containerMenu = menu;
    }

    public void close(AbstractContainerMenu menu, boolean keepHeldItem)
    {
        run(menu, () ->
        {
            boolean outerClosing = closing;
            boolean outerKeep = keepCursor;
            closing = true;
            keepCursor = keepHeldItem;
            try
            {
                player.doCloseContainer();
            }
            catch (RuntimeException e)
            {
                WindowedGuisMod.LOGGER.error("Closing {} failed", menu.getClass().getName(), e);
            }
            finally
            {
                closing = outerClosing;
                keepCursor = outerKeep;
                closingMenu = null;
                restoreCursor();
                forget(menu);
            }
        });
    }

    public void closeFromClient(AbstractContainerMenu menu)
    {
        List<AbstractContainerMenu> affected = open.values().stream()
            .filter(other -> other != menu && (other == player.containerMenu || sharesItems(menu, other))).toList();
        close(menu, true);
        for (AbstractContainerMenu other : affected)
        {
            if (isOpen(other)) run(other, other::sendAllDataToRemote);
        }
    }

    private boolean sharesItems(AbstractContainerMenu menu, AbstractContainerMenu other)
    {
        if (menu.getClass() == other.getClass()) return true;
        Set<ItemStack> items = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Slot slot : menu.slots)
        {
            if (slot.container != player.getInventory() && slot.hasItem()) items.add(slot.getItem());
        }
        return other.slots.stream().anyMatch(slot -> items.contains(slot.getItem()));
    }

    private void closeAndNotify(AbstractContainerMenu menu)
    {
        close(menu, true);
        player.connection.send(new ClientboundContainerClosePacket(menu.containerId));
    }

    public void closeAll()
    {
        for (AbstractContainerMenu menu : List.copyOf(open.values()))
        {
            if (isOpen(menu)) close(menu, false);
        }
    }

    public static void returnAllItems(MinecraftServer server)
    {
        if (server.getPlayerList() == null) return;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers()))
        {
            MenuSession.of(player).closeAll();
            player.inventoryMenu.removed(player);
        }
    }

    public void releaseCursor()
    {
        player.containerMenu = player.inventoryMenu;
        ItemStack cursor = player.inventoryMenu.getCarried();
        if (cursor.isEmpty()) return;
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        if (!player.getAbilities().instabuild) player.getInventory().placeItemBackInInventory(cursor);
    }

    public void setCreativeCursor(ItemStack stack)
    {
        player.inventoryMenu.setCarried(stack);
        claimCursor(cursor -> cursor.force(stack));
    }

    private void claimCursor(Consumer<RemoteSlot> claim)
    {
        claim.accept(((AbstractContainerMenuAccessor) player.inventoryMenu).windowedguis$getRemoteCarried());
        for (AbstractContainerMenu menu : open.values()) claim.accept(((AbstractContainerMenuAccessor) menu).windowedguis$getRemoteCarried());
    }

    public void acceptPrediction(AbstractContainerMenu clicked, ServerboundContainerClickPacket packet)
    {
        if (packet.stateId() != clicked.getStateId()) markClientOutdated();
        claimCursor(cursor -> cursor.receive(packet.carriedItem()));
        if (open.isEmpty()) return;
        for (Int2ObjectMap.Entry<HashedStack> change : packet.changedSlots().int2ObjectEntrySet())
        {
            int index = change.getIntKey();
            if (index < 0 || index >= clicked.slots.size()) continue;
            Slot slot = clicked.getSlot(index);
            if (slot.container != player.getInventory()) continue;
            claimSlot(player.inventoryMenu, clicked, slot, change.getValue());
            for (AbstractContainerMenu menu : open.values()) claimSlot(menu, clicked, slot, change.getValue());
        }
    }

    private static void claimSlot(AbstractContainerMenu menu, AbstractContainerMenu clicked, Slot slot, HashedStack stack)
    {
        if (menu == clicked) return;
        menu.findSlot(slot.container, slot.getContainerSlot())
            .ifPresent(index -> menu.setRemoteSlotUnsafe(index, stack));
    }

    private Set<Integer> uncertainSlots(AbstractContainerMenu menu)
    {
        return uncertainResults.computeIfAbsent(menu, key -> new HashSet<>());
    }

    public void beforeClick(AbstractContainerMenu clicked, int slotIndex, int button, ContainerInput type)
    {
        Set<Integer> uncertain = uncertainSlots(clicked);
        if (slotIndex >= 0 && clicked.isValidSlotIndex(slotIndex)) uncertain.add(slotIndex);
        closeHosted(clicked, hostSlot -> touches(clicked, slotIndex, button, type, hostSlot));
    }

    public void beforeHandAction(boolean swapsHands)
    {
        int selected = player.getInventory().getSelectedSlot();
        closeHosted(null, hostSlot -> hostSlot == selected || swapsHands && hostSlot == Inventory.SLOT_OFFHAND);
    }

    private void closeHosted(AbstractContainerMenu except, IntPredicate touched)
    {
        if (hostSlots.isEmpty()) return;
        for (Map.Entry<AbstractContainerMenu, Integer> host : List.copyOf(hostSlots.entrySet()))
        {
            if (host.getKey() != except && touched.test(host.getValue())) closeAndNotify(host.getKey());
        }
    }

    private boolean touches(AbstractContainerMenu clicked, int slotIndex, int button, ContainerInput type, int hostSlot)
    {
        if (type == ContainerInput.SWAP && button == hostSlot) return true;
        if (slotIndex < 0 || slotIndex >= clicked.slots.size()) return false;
        Slot slot = clicked.getSlot(slotIndex);
        if (slot.container == player.getInventory()) return slot.getContainerSlot() == hostSlot;
        ItemStack hosted = player.getInventory().getItem(hostSlot);
        return !hosted.isEmpty() && slot.getItem() == hosted;
    }

    public void tick()
    {
        exit();
        opening = false;
        keepCursor = false;
        usingHand = null;
        if (interactionTicks > 0 && --interactionTicks == 0) interactionId = 0;
        restoreCursor();
        track(player.containerMenu);
        if (clientOutdated) resendInventory();
        if (open.isEmpty())
        {
            uncertainResults.clear();
            return;
        }

        AbstractContainerMenu active = player.containerMenu;
        for (AbstractContainerMenu menu : List.copyOf(open.values()))
        {
            if (menu != active && isOpen(menu)) refresh(menu);
        }
        if (player.containerMenu != player.inventoryMenu) player.inventoryMenu.broadcastChanges();
        resendResults();
    }

    public void markClientOutdated()
    {
        clientOutdated = true;
    }

    private void resendInventory()
    {
        clientOutdated = false;
        player.inventoryMenu.broadcastFullState();
    }

    private void resendResults()
    {
        uncertainResults.forEach((menu, clicked) ->
        {
            if (!isOpen(menu)) return;
            for (Slot slot : menu.slots) clicked.add(slot.index);
            for (int index : clicked)
            {
                if (menu.isValidSlotIndex(index)) resendResult(menu, index);
            }
        });
        uncertainResults.clear();
    }

    private void resendResult(AbstractContainerMenu menu, int index)
    {
        Slot slot = menu.getSlot(index);
        if (!(slot.container instanceof ResultContainer)) return;
        player.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.getStateId(), index, slot.getItem()));
    }

    private void refresh(AbstractContainerMenu menu)
    {
        background = true;
        try
        {
            run(menu, () ->
            {
                menu.broadcastChanges();
                if (player.containerMenu == menu && !menu.stillValid(player)) player.closeContainer();
            });
        }
        catch (RuntimeException e)
        {
            WindowedGuisMod.LOGGER.error("Updating {} failed, closing it", menu.getClass().getName(), e);
            closeAndNotify(menu);
        }
        finally
        {
            background = false;
        }
    }
}
