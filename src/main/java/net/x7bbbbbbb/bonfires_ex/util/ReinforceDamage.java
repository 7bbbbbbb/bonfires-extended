package net.x7bbbbbbb.bonfires_ex.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.util.Identifier;
import net.x7bbbbbbb.bonfires_ex.setup.BonfiresExtendedComponents;
import wehavecookies56.bonfires.Bonfires;
import wehavecookies56.bonfires.data.ReinforceHandler;
import wehavecookies56.bonfires.setup.ComponentSetup;

import java.util.ArrayList;
import java.util.List;

public final class ReinforceDamage {

    private static final Identifier BASE_ATTACK_DAMAGE_ID = Identifier.of("minecraft", "base_attack_damage");

    private ReinforceDamage() {
    }

    public static boolean isWeapon(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ToolItem || item instanceof SwordItem;
    }

    public static void sync(ItemStack stack) {
        if (stack.isEmpty() || !isWeapon(stack)) {
            return;
        }
        ReinforceHandler.ReinforceLevel level = stack.get(ComponentSetup.REINFORCE_LEVEL);
        Double appliedBoxed = stack.get(BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS);
        if (level == null && appliedBoxed == null) {
            return;
        }
        double applied = appliedBoxed == null ? 0.0 : appliedBoxed;
        double perLevel = Bonfires.CONFIG.common.reinforceDamagePerLevel();
        double target = level == null ? 0.0 : perLevel * level.level();
        if (Math.abs(target - applied) < 1.0E-6) {
            return;
        }

        AttributeModifiersComponent current = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, shiftAttackDamage(current, target - applied));
        if (Math.abs(target) < 1.0E-6) {
            stack.remove(BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS);
        } else {
            stack.set(BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS, target);
        }
    }

    public static void syncInventory(PlayerEntity player) {
        PlayerInventory inventory = player.getInventory();
        for (ItemStack stack : inventory.main) {
            sync(stack);
        }
        for (ItemStack stack : inventory.offHand) {
            sync(stack);
        }
    }

    private static AttributeModifiersComponent shiftAttackDamage(AttributeModifiersComponent component, double delta) {
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(component.modifiers());
        int index = findAttackDamageEntry(entries);
        if (index >= 0) {
            AttributeModifiersComponent.Entry entry = entries.get(index);
            EntityAttributeModifier modifier = entry.modifier();
            entries.set(index, new AttributeModifiersComponent.Entry(
                    entry.attribute(),
                    new EntityAttributeModifier(modifier.id(), modifier.value() + delta, modifier.operation()),
                    entry.slot()
            ));
        } else {
            // Tool without any attack damage of its own: give it one so the bonus has somewhere to live.
            entries.add(new AttributeModifiersComponent.Entry(
                    EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(BASE_ATTACK_DAMAGE_ID, delta, EntityAttributeModifier.Operation.ADD_VALUE),
                    AttributeModifierSlot.MAINHAND
            ));
        }
        return new AttributeModifiersComponent(entries, component.showInTooltip());
    }

    private static int findAttackDamageEntry(List<AttributeModifiersComponent.Entry> entries) {
        int fallback = -1;
        for (int i = 0; i < entries.size(); i++) {
            AttributeModifiersComponent.Entry entry = entries.get(i);
            if (!entry.attribute().equals(EntityAttributes.GENERIC_ATTACK_DAMAGE)) {
                continue;
            }
            if (entry.modifier().operation() != EntityAttributeModifier.Operation.ADD_VALUE) {
                continue;
            }
            AttributeModifierSlot slot = entry.slot();
            if (slot != AttributeModifierSlot.MAINHAND && slot != AttributeModifierSlot.HAND && slot != AttributeModifierSlot.ANY) {
                continue;
            }
            if (entry.modifier().id().equals(BASE_ATTACK_DAMAGE_ID)) {
                return i;
            }
            if (fallback < 0) {
                fallback = i;
            }
        }
        return fallback;
    }
}
