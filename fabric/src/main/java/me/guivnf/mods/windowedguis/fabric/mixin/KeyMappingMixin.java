package me.guivnf.mods.windowedguis.fabric.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import me.guivnf.mods.windowedguis.client.window.WindowKeys;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin
{
    @Shadow @Final private static Map<String, KeyMapping> ALL;
    @Shadow @Final private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow private InputConstants.Key key;

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void windowedguis$leaveKeysToOthers(CallbackInfo ci)
    {
        List<KeyMapping> own = WindowKeys.all();
        MAP.values().removeIf(own::contains);
        for (KeyMapping mapping : ALL.values())
        {
            if (!own.contains(mapping)) MAP.putIfAbsent(((KeyMappingMixin) (Object) mapping).key, mapping);
        }
    }
}
