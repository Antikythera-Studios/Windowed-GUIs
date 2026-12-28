package me.guivnf.mods.windowedguis.selftest;

import java.util.Optional;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.Window;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.network.NetworkHooks;

final class EquippedScenarios
{
    static void runAll(SelfTest t)
    {
        if (!ModList.get().isLoaded("curios") || !ModList.get().isLoaded("sophisticatedbackpacks")) return;
        for (ClickType type : new ClickType[]{ClickType.PICKUP, ClickType.QUICK_MOVE, ClickType.THROW, ClickType.SWAP})
            t.scenario("equipped-backpack-taken-off-while-open-" + type, () -> equippedBackpack(t, type));
    }

    static Object invoke(Object target, String name, Object... args) throws Exception
    {
        for (var m : (target instanceof Class<?> c ? c : target.getClass()).getMethods())
        {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
            m.setAccessible(true);
            try { return m.invoke(target instanceof Class<?> ? null : target, args); }
            catch (IllegalArgumentException ignored) {}
        }
        throw new NoSuchMethodException(target + "." + name);
    }

    static IItemHandlerModifiable curios(SelfTest t) throws Exception
    {
        Object helper = invoke(Class.forName("top.theillusivec4.curios.api.CuriosApi"), "getCuriosInventory", t.sp());
        Object handler = ((LazyOptional<?>) helper).orElseThrow(IllegalStateException::new);
        Object back = ((Optional<?>) invoke(handler, "getStacksHandler", "back")).orElseThrow();
        return (IItemHandlerModifiable) invoke(back, "getStacks");
    }

    static void equippedBackpack(SelfTest t, ClickType type) throws Exception
    {
        var pack = BuiltInRegistries.ITEM.get(
            new ResourceLocation("sophisticatedbackpacks:backpack"));
        t.server(() -> { curios(t).setStackInSlot(0, new ItemStack(pack)); return null; });
        try
        {
            t.give(20, Items.EGG, 16);
            t.settle();
            t.server(() ->
            {
                Class<?> message = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackOpenMessage");
                var open = message.getDeclaredMethod("findAndOpenFirstBackpack", ServerPlayer.class);
                open.setAccessible(true);
                open.invoke(null, t.sp());
                return null;
            });
            t.settle();
            Window open = t.client(() -> ((DesktopScreen) t.mc.screen).getFocusedWindow());
            t.raw(open, t.invSlot(open, 20), 0, ClickType.QUICK_MOVE);
            t.synced();
            SelfTest.check(t.census().getOrDefault("egg", 0) == 0, "eggs did not go into the backpack");
            t.server(() ->
            {
                Object provider = Class.forName("top.theillusivec4.curios.common.inventory.container.CuriosContainerProvider")
                    .getConstructor().newInstance();
                NetworkHooks.openScreen(t.sp(), (MenuProvider) provider);
                return null;
            });
            t.settle();
            Window curios = t.client(() -> ((DesktopScreen) t.mc.screen).getFocusedWindow());
            int slot = t.client(() ->
            {
                for (Slot s : curios.getChild().getMenu().slots) if (s.getItem().is(pack)) return s.index;
                throw new AssertionError("no backpack in " + curios.getChild().getClass());
            });
            t.raw(curios, slot, type == ClickType.SWAP ? 3 : 0, type);
            t.synced();
            if (type == ClickType.PICKUP) t.raw(curios, t.invSlot(curios, 5), 0, ClickType.PICKUP);
            t.synced();
            SelfTest.check(t.server(() -> curios(t).getStackInSlot(0).isEmpty()), "backpack still equipped");
            SelfTest.check(t.census().getOrDefault("backpack", 0) == 1, "backpacks: " + t.census());
            SelfTest.check(t.census().getOrDefault("egg", 0) == 16, "contents: " + t.census());
            SelfTest.check(t.client(open::isClosed), "window of the removed backpack is still open");
        }
        finally { t.server(() -> { curios(t).setStackInSlot(0, ItemStack.EMPTY); return null; }); }
    }
}
