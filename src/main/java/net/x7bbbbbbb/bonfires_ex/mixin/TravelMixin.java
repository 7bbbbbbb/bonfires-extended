package net.x7bbbbbbb.bonfires_ex.mixin;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.x7bbbbbbb.bonfires_ex.kindling.KindlingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wehavecookies56.bonfires.bonfire.Bonfire;
import wehavecookies56.bonfires.data.BonfireHandler;
import wehavecookies56.bonfires.packets.server.Travel;

@Mixin(Travel.class)
public class TravelMixin {

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void bonfires_ex$requireKindling(ServerPlayerEntity player, CallbackInfo ci) {
        Travel self = (Travel) (Object) this;
        Bonfire origin = KindlingManager.findNearest(player);
        Bonfire target = BonfireHandler.getServerHandler(player.getServer()).getRegistry().getBonfireAtPos(self.pos(), self.dim());
        if (KindlingManager.getLevel(origin) < KindlingManager.TRAVEL_LEVEL || KindlingManager.getLevel(target) < KindlingManager.TRAVEL_LEVEL) {
            player.sendMessage(Text.translatable("message.bonfires_ex.kindle.locked"), true);
            ci.cancel();
        }
    }
}
