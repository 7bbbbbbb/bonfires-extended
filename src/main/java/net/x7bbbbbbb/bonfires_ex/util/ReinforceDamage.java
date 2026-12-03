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
import net.minecraft.component.ComponentType;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.entry.RegistryEntry;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;
import net.x7bbbbbbb.bonfires_ex.compat.SpellPowerCompat;
import net.x7bbbbbbb.bonfires_ex.setup.BonfiresExtendedComponents;
import org.jetbrains.annotations.Nullable;
import wehavecookies56.bonfires.Bonfires;
import wehavecookies56.bonfires.data.ReinforceHandler;
import wehavecookies56.bonfires.setup.ComponentSetup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ReinforceDamage {

    private static final Identifier BASE_ATTACK_DAMAGE_ID = Identifier.of("minecraft", "base_attack_damage");

    private ReinforceDamage() {
    }

    public static boolean isWeapon(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ToolItem || item instanceof SwordItem;
    }

    private static final double EPSILON = 1.0E-6;

    public static void sync(ItemStack stack) {
        if (stack.isEmpty() || !isWeapon(stack)) {
            return;
        }
        ReinforceHandler.ReinforceLevel level = stack.get(ComponentSetup.REINFORCE_LEVEL);
        Double damageBoxed = stack.get(BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS);
        Double spellBoxed = stack.get(BonfiresExtendedComponents.REINFORCE_SPELL_POWER_BONUS);
        if (level == null && damageBoxed == null && spellBoxed == null) {
            return;
        }
        int levelValue = level == null ? 0 : level.level();
        double appliedDamage = damageBoxed == null ? 0.0 : damageBoxed;
        double appliedSpell = spellBoxed == null ? 0.0 : spellBoxed;
        double targetDamage = Bonfires.CONFIG.common.reinforceDamagePerLevel() * levelValue;
        double targetSpell = BonfiresExtended.CONFIG.spellPowerPerLevel() * levelValue;

        AttributeModifiersComponent current = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        AttributeModifiersComponent updated = current;

        double newDamage = appliedDamage;
        if (Math.abs(targetDamage - appliedDamage) >= EPSILON) {
            updated = shiftAttackDamage(updated, targetDamage - appliedDamage);
            newDamage = targetDamage;
        }

        double newSpell = appliedSpell;
        if (Math.abs(targetSpell - appliedSpell) >= EPSILON) {
            AttributeModifiersComponent shifted = shiftSpellPower(updated, targetSpell - appliedSpell);
            if (shifted != null) {
                updated = shifted;
                newSpell = targetSpell;
            } else {
                newSpell = 0.0; // no spell power attributes on this weapon: nothing was boosted, remember nothing
            }
        }

        if (updated != current) {
            stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, updated);
        }
        storeBonus(stack, BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS, newDamage);
        storeBonus(stack, BonfiresExtendedComponents.REINFORCE_SPELL_POWER_BONUS, newSpell);
    }

    private static void storeBonus(ItemStack stack, ComponentType<Double> type, double value) {
        Double stored = stack.get(type);
        if (Math.abs(value) < EPSILON) {
            if (stored != null) {
                stack.remove(type);
            }
        } else if (stored == null || Math.abs(stored - value) >= EPSILON) {
            stack.set(type, value);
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

    @Nullable
    private static AttributeModifiersComponent shiftSpellPower(AttributeModifiersComponent component, double delta) {
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(component.modifiers());
        Set<RegistryEntry<EntityAttribute>> boosted = new HashSet<>();
        for (int i = 0; i < entries.size(); i++) {
            AttributeModifiersComponent.Entry entry = entries.get(i);
            EntityAttributeModifier modifier = entry.modifier();
            AttributeModifierSlot slot = entry.slot();
            if (modifier.operation() != EntityAttributeModifier.Operation.ADD_VALUE
                    || (slot != AttributeModifierSlot.MAINHAND && slot != AttributeModifierSlot.HAND && slot != AttributeModifierSlot.ANY)
                    || !SpellPowerCompat.isSpellPowerAttribute(entry.attribute())
                    || !boosted.add(entry.attribute())) {
                continue;
            }
            entries.set(i, new AttributeModifiersComponent.Entry(
                    entry.attribute(),
                    new EntityAttributeModifier(modifier.id(), modifier.value() + delta, modifier.operation()),
                    slot
            ));
        }
        return boosted.isEmpty() ? null : new AttributeModifiersComponent(entries, component.showInTooltip());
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
