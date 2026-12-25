package net.x7bbbbbbb.bonfires_ex.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.x7bbbbbbb.bonfires_ex.util.ArmorReinforcement;
import net.x7bbbbbbb.bonfires_ex.util.RangedWeapons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wehavecookies56.bonfires.Bonfires;
import wehavecookies56.bonfires.data.ReinforceHandler;

@Mixin(value = ReinforceHandler.class, remap = false)
public class ReinforceHandlerMixin {

    @Inject(method = "canReinforce", at = @At("RETURN"), cancellable = true)
    private static void bonfires_ex$allowRangedWeapons(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()
                || !((RangedWeapons.isReinforcementEnabled() && RangedWeapons.isRangedWeapon(stack))
                        || (ArmorReinforcement.isEnabled() && ArmorReinforcement.isArmor(stack)))
                || bonfires_ex$isBlacklisted(stack)) {
            return;
        }
        cir.setReturnValue(true);
    }

    private static boolean bonfires_ex$isBlacklisted(ItemStack stack) {
        Identifier id = Registries.ITEM.getId(stack.getItem());
        for (String entry : Bonfires.CONFIG.common.reinforceBlacklist()) {
            if (id.equals(Identifier.tryParse(entry))) {
                return true;
            }
        }
        return false;
    }
}
