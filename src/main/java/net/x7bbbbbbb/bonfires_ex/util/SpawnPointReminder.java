package net.x7bbbbbbb.bonfires_ex.util;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SpawnPointReminder {

    private static final long DAY_LENGTH = 24000L;

    private static final Map<UUID, Long> lastReminderDay = new HashMap<>();
    private static long lastDay = Long.MIN_VALUE;

    private SpawnPointReminder() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> reset());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long day = currentDay(server);
            if (lastDay == Long.MIN_VALUE) {
                lastDay = day;
            } else if (day > lastDay) {
                lastDay = day;
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    remind(player, day);
                }
            }
        });
    }

    private static void reset() {
        lastReminderDay.clear();
        lastDay = Long.MIN_VALUE;
    }

    private static long currentDay(MinecraftServer server) {
        return server.getOverworld().getTimeOfDay() / DAY_LENGTH;
    }

    private static void remind(ServerPlayerEntity player, long day) {
        if (!BonfiresExtended.CONFIG.disableBedSpawn() || player.isSpectator() || player.getSpawnPointPosition() != null) {
            return;
        }
        Long previous = lastReminderDay.put(player.getUuid(), day);
        if (previous != null && previous == day) {
            return;
        }
        player.sendMessage(Text.translatable("message.bonfires_ex.spawn_reminder").formatted(Formatting.GRAY), false);
    }
}
