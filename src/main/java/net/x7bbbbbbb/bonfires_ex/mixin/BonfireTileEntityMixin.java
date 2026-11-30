package net.x7bbbbbbb.bonfires_ex.mixin;

import net.x7bbbbbbb.bonfires_ex.kindling.KindlingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wehavecookies56.bonfires.bonfire.Bonfire;
import wehavecookies56.bonfires.tiles.BonfireTileEntity;

import java.util.UUID;

@Mixin(value = BonfireTileEntity.class, remap = false)
public abstract class BonfireTileEntityMixin {

    @Inject(method = "createBonfire", at = @At("RETURN"))
    private void bonfires_ex$kindleOnCreation(String name, UUID id, UUID owner, boolean isPublic, CallbackInfoReturnable<Bonfire> cir) {
        if (!KindlingManager.isEnabled()) {
            KindlingManager.setLevel(cir.getReturnValue(), KindlingManager.REINFORCE_LEVEL);
        }
    }
}
