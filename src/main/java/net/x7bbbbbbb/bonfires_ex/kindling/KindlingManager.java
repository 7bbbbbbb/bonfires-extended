package net.x7bbbbbbb.bonfires_ex.kindling;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;
import net.x7bbbbbbb.bonfires_ex.setup.BonfiresExtendedItems;
import org.jetbrains.annotations.Nullable;
import wehavecookies56.bonfires.Bonfires;
import wehavecookies56.bonfires.bonfire.Bonfire;
import wehavecookies56.bonfires.bonfire.BonfireRegistry;
import wehavecookies56.bonfires.data.BonfireHandler;
import wehavecookies56.bonfires.packets.PacketHandler;
import wehavecookies56.bonfires.packets.client.SendBonfiresToClient;
import wehavecookies56.bonfires.tiles.BonfireTileEntity;

import java.util.Comparator;

public final class KindlingManager {

    public static final String NBT_KEY = "KINDLE";

    public static final int TRAVEL_LEVEL = 1;
    public static final int REINFORCE_LEVEL = 2;
    public static final int LEGACY_LEVEL = REINFORCE_LEVEL;

    private static final double MAX_USE_DISTANCE_SQ = 12.0 * 12.0;
    private static final int NEARBY_RADIUS = 16;

    private static final net.minecraft.sound.SoundEvent KINDLE_SOUND = SoundEvents.ITEM_FIRECHARGE_USE;

    private KindlingManager() {
    }

    public static boolean isEnabled() {
        return BonfiresExtended.CONFIG.enableKindling();
    }

    public static int getStoredLevel(Bonfire bonfire) {
        return ((KindledBonfire) bonfire).bonfires_ex$getKindleLevel();
    }

    public static int getLevel(@Nullable Bonfire bonfire) {
        if (!isEnabled()) {
            return REINFORCE_LEVEL;
        }
        return bonfire == null ? 0 : getStoredLevel(bonfire);
    }

    public static void setLevel(Bonfire bonfire, int level) {
        ((KindledBonfire) bonfire).bonfires_ex$setKindleLevel(level);
    }

    public static int maxLevel(boolean reinforcingEnabled) {
        return reinforcingEnabled ? REINFORCE_LEVEL : TRAVEL_LEVEL;
    }

    public static boolean hasSoul(PlayerEntity player) {
        return player.isCreative() || !findSoul(player).isEmpty();
    }

    public static ItemStack findSoul(PlayerEntity player) {
        PlayerInventory inventory = player.getInventory();
        for (ItemStack stack : inventory.main) {
            if (stack.isOf(BonfiresExtendedItems.KINDLING_SOUL)) {
                return stack;
            }
        }
        for (ItemStack stack : inventory.offHand) {
            if (stack.isOf(BonfiresExtendedItems.KINDLING_SOUL)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    public static Bonfire findNearest(ServerPlayerEntity player) {
        BonfireRegistry registry = BonfireHandler.getServerHandler(player.getServer()).getRegistry();
        return registry.getBonfiresInRadius(player.getBlockPos(), NEARBY_RADIUS, player.getServerWorld().getRegistryKey().getValue())
                .stream()
                .min(Comparator.comparingDouble(b -> b.getPos().getSquaredDistance(player.getX(), player.getY(), player.getZ())))
                .orElse(null);
    }

    public static void handleKindle(KindleBonfirePayload payload, ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null || !isEnabled()) {
            return;
        }
        ServerWorld world = player.getServerWorld();
        BlockPos pos = payload.pos();
        if (player.squaredDistanceTo(Vec3d.ofCenter(pos)) > MAX_USE_DISTANCE_SQ) {
            return;
        }
        if (!(world.getBlockEntity(pos) instanceof BonfireTileEntity te) || !te.isLit()) {
            return;
        }
        BonfireHandler.IBonfireHandler handler = BonfireHandler.getServerHandler(server);
        Bonfire bonfire = handler.getRegistry().getBonfire(te.getID());
        if (bonfire == null) {
            return;
        }

        int level = getStoredLevel(bonfire);
        if (level >= maxLevel(Bonfires.CONFIG.common.enableReinforcing())) {
            return;
        }

        if (!player.isCreative()) {
            ItemStack soul = findSoul(player);
            if (soul.isEmpty()) {
                player.sendMessage(Text.translatable("message.bonfires_ex.kindle.no_soul"), true);
                return;
            }
            soul.decrement(1);
        }

        setLevel(bonfire, level + 1);
        playEffects(world, pos);

        BonfireHandler.BONFIRES.sync(server.getOverworld());
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (Bonfires.CONFIG.common.bonfireDiscoveryMode()) {
                PacketHandler.sendTo(new SendBonfiresToClient(other), other);
            } else {
                PacketHandler.sendTo(new SendBonfiresToClient(server), other);
            }
        }
    }

    private static void playEffects(ServerWorld world, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.1;
        double z = pos.getZ() + 0.5;

        Random random = world.getRandom();

        for (int i = 0; i < 40; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double spread = 0.05 + random.nextDouble() * 0.15;

            world.spawnParticles(ParticleTypes.FLAME, x, y, z, 0,
                    Math.cos(angle) * spread,
                    0.02 + random.nextDouble() * 0.10,
                    Math.sin(angle) * spread,
                    1.0);
        }

        world.playSound(null, pos, KINDLE_SOUND, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }
}
