package net.x7bbbbbbb.bonfires_ex.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;
import net.x7bbbbbbb.bonfires_ex.kindling.KindlingManager;
import net.x7bbbbbbb.bonfires_ex.util.ReinforceDamage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wehavecookies56.bonfires.data.ReinforceHandler;
import wehavecookies56.bonfires.packets.server.ReinforceItem;

@Mixin(ReinforceItem.class)
public class ReinforceItemMixin {

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void bonfires_ex$requireKindling(ServerPlayerEntity player, CallbackInfo ci) {
        if (KindlingManager.getLevel(KindlingManager.findNearest(player)) < KindlingManager.REINFORCE_LEVEL) {
            player.sendMessage(Text.translatable("message.bonfires_ex.kindle.locked"), true);
            ci.cancel();
        }
    }

    @Inject(method = "handle", at = @At("TAIL"))
    private void bonfires_ex$applyReinforceDamage(ServerPlayerEntity player, CallbackInfo ci) {
        int slot = ((ReinforceItem) (Object) this).slot();
        ReinforceDamage.sync(player.getInventory().getStack(slot));
    }

    @WrapOperation(
            method = "handle",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/item/ItemStack;set(Lnet/minecraft/component/ComponentType;Ljava/lang/Object;)Ljava/lang/Object;"
            )
    )
    private Object nerfDurabilityBoost(ItemStack stack, ComponentType<?> type, Object value,
                                       Operation<Object> original) {
        if (type == DataComponentTypes.MAX_DAMAGE) {
            Integer baseMax = stack.getItem().getComponents().get(DataComponentTypes.MAX_DAMAGE);
            ReinforceHandler.ReinforceLevel rlevel = ReinforceHandler.getReinforceLevel(stack);

            if (baseMax != null && rlevel != null) {
                int newMax = baseMax + baseMax * rlevel.level() * BonfiresExtended.CONFIG.durabilityBoostPercentage() / 100;
                return original.call(stack, type, (Object) newMax);
            }
        }
        return original.call(stack, type, value);
    }
}