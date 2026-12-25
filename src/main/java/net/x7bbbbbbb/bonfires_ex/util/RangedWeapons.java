package net.x7bbbbbbb.bonfires_ex.util;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;
import net.x7bbbbbbb.bonfires_ex.compat.SpellPowerCompat;

public final class RangedWeapons {

    private static final String RANGED_WEAPON_API_MOD_ID = "ranged_weapon_api";
    private static final Identifier RANGED_WEAPON_DAMAGE = Identifier.of("ranged_weapon", "damage");
    private static final Identifier RANGED_WEAPON_PROPERTIES = Identifier.of("ranged_weapon", "properties");

    private RangedWeapons() {
    }

    public static boolean isReinforcementEnabled() {
        return FabricLoader.getInstance().isModLoaded(RANGED_WEAPON_API_MOD_ID)
                && BonfiresExtended.CONFIG.rangedDamagePerLevel() > 0;
    }

    public static boolean isRangedDamageAttribute(RegistryEntry<EntityAttribute> attribute) {
        return attribute.matchesId(RANGED_WEAPON_DAMAGE) || SpellPowerCompat.isArcheryAttribute(attribute);
    }

    public static boolean hasRangedDamageModifier(ItemStack stack) {
        AttributeModifiersComponent modifiers = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        for (AttributeModifiersComponent.Entry entry : modifiers.modifiers()) {
            if (isRangedDamageAttribute(entry.attribute())) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasRangedWeaponProperties(ItemStack stack) {
        ComponentType<?> type = Registries.DATA_COMPONENT_TYPE.get(RANGED_WEAPON_PROPERTIES);
        return type != null && stack.contains(type);
    }

    public static boolean isRangedWeapon(ItemStack stack) {
        return stack.getItem() instanceof RangedWeaponItem || hasRangedWeaponProperties(stack) || hasRangedDamageModifier(stack);
    }
}
