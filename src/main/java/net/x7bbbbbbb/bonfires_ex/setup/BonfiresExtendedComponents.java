package net.x7bbbbbbb.bonfires_ex.setup;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

public class BonfiresExtendedComponents {

    public static final ComponentType<Double> REINFORCE_DAMAGE_BONUS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(BonfiresExtended.MOD_ID, "reinforce_damage_bonus"),
            ComponentType.<Double>builder().codec(Codec.DOUBLE).packetCodec(PacketCodecs.DOUBLE).build()
    );

    public static final ComponentType<Double> REINFORCE_SPELL_POWER_BONUS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(BonfiresExtended.MOD_ID, "reinforce_spell_power_bonus"),
            ComponentType.<Double>builder().codec(Codec.DOUBLE).packetCodec(PacketCodecs.DOUBLE).build()
    );

    public static final ComponentType<Double> REINFORCE_RANGED_DAMAGE_BONUS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(BonfiresExtended.MOD_ID, "reinforce_ranged_damage_bonus"),
            ComponentType.<Double>builder().codec(Codec.DOUBLE).packetCodec(PacketCodecs.DOUBLE).build()
    );

    public static final ComponentType<Double> REINFORCE_ARMOR_BONUS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(BonfiresExtended.MOD_ID, "reinforce_armor_bonus"),
            ComponentType.<Double>builder().codec(Codec.DOUBLE).packetCodec(PacketCodecs.DOUBLE).build()
    );

    public static void init() {
        // Loads the class so the registrations above happen while the registries are still open.
    }
}
