package net.x7bbbbbbb.bonfires_ex.mixin;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.x7bbbbbbb.bonfires_ex.kindling.KindledBonfire;
import net.x7bbbbbbb.bonfires_ex.kindling.KindlingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wehavecookies56.bonfires.bonfire.Bonfire;

@Mixin(value = Bonfire.class, remap = false)
public abstract class BonfireMixin implements KindledBonfire {

    private int bonfires_ex$kindleLevel;

    @Override
    public int bonfires_ex$getKindleLevel() {
        return bonfires_ex$kindleLevel;
    }

    @Override
    public void bonfires_ex$setKindleLevel(int level) {
        this.bonfires_ex$kindleLevel = level;
    }

    @Inject(method = "serializeNBT", at = @At("RETURN"))
    private void bonfires_ex$writeKindleLevel(CallbackInfoReturnable<NbtCompound> cir) {
        cir.getReturnValue().putInt(KindlingManager.NBT_KEY, bonfires_ex$kindleLevel);
    }

    @Inject(method = "deserializeNBT", at = @At("TAIL"))
    private void bonfires_ex$readKindleLevel(NbtCompound tag, CallbackInfo ci) {
        bonfires_ex$kindleLevel = tag.contains(KindlingManager.NBT_KEY, NbtElement.INT_TYPE)
                ? tag.getInt(KindlingManager.NBT_KEY)
                : KindlingManager.LEGACY_LEVEL;
    }
}
