package net.x7bbbbbbb.bonfires_ex.mixin;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.x7bbbbbbb.bonfires_ex.kindling.KindlingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wehavecookies56.bonfires.bonfire.Bonfire;
import wehavecookies56.bonfires.bonfire.BonfireRegistry;

import java.util.Map;
import java.util.UUID;

@Mixin(value = BonfireRegistry.class, remap = false)
public abstract class BonfireRegistryMixin {

    @Shadow
    private Map<UUID, Bonfire> bonfires;

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void bonfires_ex$writeKindleLevels(NbtCompound tagCompound, CallbackInfoReturnable<NbtCompound> cir) {
        for (Map.Entry<UUID, Bonfire> entry : bonfires.entrySet()) {
            String key = entry.getKey().toString();
            if (tagCompound.contains(key, NbtElement.COMPOUND_TYPE)) {
                tagCompound.getCompound(key).putInt(KindlingManager.NBT_KEY, KindlingManager.getStoredLevel(entry.getValue()));
            }
        }
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void bonfires_ex$readKindleLevels(NbtCompound tagCompound, CallbackInfo ci) {
        for (String key : tagCompound.getKeys()) {
            if (key.equals("loaded_old_data")) {
                continue;
            }
            NbtCompound compound = tagCompound.getCompound(key);
            if (!compound.containsUuid("ID")) {
                continue;
            }
            Bonfire bonfire = bonfires.get(compound.getUuid("ID"));
            if (bonfire != null) {
                KindlingManager.setLevel(bonfire, compound.contains(KindlingManager.NBT_KEY, NbtElement.INT_TYPE)
                        ? compound.getInt(KindlingManager.NBT_KEY)
                        : KindlingManager.LEGACY_LEVEL);
            }
        }
    }
}
