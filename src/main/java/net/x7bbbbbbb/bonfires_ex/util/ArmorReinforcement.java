package net.x7bbbbbbb.bonfires_ex.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

public final class ArmorReinforcement {

    private ArmorReinforcement() {
    }

    public static boolean isEnabled() {
        return BonfiresExtended.CONFIG.armorPerLevel() > 0;
    }

    public static boolean isArmorSlot(AttributeModifierSlot slot) {
        return slot == AttributeModifierSlot.HEAD || slot == AttributeModifierSlot.CHEST
                || slot == AttributeModifierSlot.LEGS || slot == AttributeModifierSlot.FEET
                || slot == AttributeModifierSlot.ARMOR || slot == AttributeModifierSlot.ANY;
    }

    public static boolean hasArmorModifier(ItemStack stack) {
        AttributeModifiersComponent modifiers = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        for (AttributeModifiersComponent.Entry entry : modifiers.modifiers()) {
            if (entry.attribute().equals(EntityAttributes.GENERIC_ARMOR) && isArmorSlot(entry.slot())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isArmor(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem || hasArmorModifier(stack);
    }
}
