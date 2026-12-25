package net.x7bbbbbbb.bonfires_ex.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ArmorItem;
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
import java.util.function.Predicate;

public final class ReinforceDamage {

    private static final Identifier BASE_ATTACK_DAMAGE_ID = Identifier.of("minecraft", "base_attack_damage");
    private static final double EPSILON = 1.0E-6;

    private ReinforceDamage() {
    }

    public static boolean isMelee(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ToolItem || item instanceof SwordItem;
    }

    public static boolean isGear(ItemStack stack) {
        return isMelee(stack) || RangedWeapons.isRangedWeapon(stack) || ArmorReinforcement.isArmor(stack);
    }

    private static boolean isHeldSlot(AttributeModifierSlot slot) {
        return slot == AttributeModifierSlot.MAINHAND || slot == AttributeModifierSlot.HAND || slot == AttributeModifierSlot.ANY;
    }

    public static void sync(ItemStack stack) {
        if (stack.isEmpty() || !isGear(stack)) {
            return;
        }
        ReinforceHandler.ReinforceLevel level = stack.get(ComponentSetup.REINFORCE_LEVEL);
        Double damageBoxed = stack.get(BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS);
        if (level == null && damageBoxed == null
                && !stack.contains(BonfiresExtendedComponents.REINFORCE_SPELL_POWER_BONUS)
                && !stack.contains(BonfiresExtendedComponents.REINFORCE_RANGED_DAMAGE_BONUS)
                && !stack.contains(BonfiresExtendedComponents.REINFORCE_ARMOR_BONUS)) {
            return;
        }
        int levelValue = level == null ? 0 : level.level();

        AttributeModifiersComponent current = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        AttributeModifiersComponent updated = current;

        // Melee attack damage (pure ranged weapons don't get melee damage)
        double appliedDamage = damageBoxed == null ? 0.0 : damageBoxed;
        double targetDamage = isMelee(stack) ? Bonfires.CONFIG.common.reinforceDamagePerLevel() * levelValue : 0.0;
        if (Math.abs(targetDamage - appliedDamage) >= EPSILON) {
            updated = shiftAttackDamage(updated, targetDamage - appliedDamage);
            storeBonus(stack, BonfiresExtendedComponents.REINFORCE_DAMAGE_BONUS, targetDamage);
        }

        // Existing spell power and ranged damage attributes
        updated = syncAttributeBonus(stack, updated, BonfiresExtendedComponents.REINFORCE_SPELL_POWER_BONUS,
                BonfiresExtended.CONFIG.spellPowerPerLevel() * levelValue, SpellPowerCompat::isSpellPowerAttribute, ReinforceDamage::isHeldSlot);
        updated = syncAttributeBonus(stack, updated, BonfiresExtendedComponents.REINFORCE_RANGED_DAMAGE_BONUS,
                BonfiresExtended.CONFIG.rangedDamagePerLevel() * levelValue, RangedWeapons::isRangedDamageAttribute, ReinforceDamage::isHeldSlot);
        // Armor points of armor pieces
        double targetArmor = ArmorReinforcement.isArmor(stack) ? BonfiresExtended.CONFIG.armorPerLevel() * levelValue : 0.0;
        updated = syncArmorBonus(stack, updated, targetArmor);

        if (updated != current) {
            stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, updated);
        }
    }

    private static AttributeModifiersComponent syncAttributeBonus(ItemStack stack, AttributeModifiersComponent component,
                                                                 ComponentType<Double> type, double target,
                                                                 Predicate<RegistryEntry<EntityAttribute>> attributes,
                                                                 Predicate<AttributeModifierSlot> slots) {
        Double appliedBoxed = stack.get(type);
        double applied = appliedBoxed == null ? 0.0 : appliedBoxed;
        if (Math.abs(target - applied) < EPSILON) {
            return component;
        }
        AttributeModifiersComponent shifted = shiftAttributes(component, target - applied, attributes, slots);
        if (shifted != null) {
            storeBonus(stack, type, target);
            return shifted;
        }
        storeBonus(stack, type, 0.0);
        return component;
    }

    private static boolean isArmorAttribute(RegistryEntry<EntityAttribute> attribute) {
        return attribute.equals(EntityAttributes.GENERIC_ARMOR);
    }

    private static boolean hasArmorEntry(AttributeModifiersComponent component) {
        for (AttributeModifiersComponent.Entry entry : component.modifiers()) {
            if (isArmorAttribute(entry.attribute()) && ArmorReinforcement.isArmorSlot(entry.slot())) {
                return true;
            }
        }
        return false;
    }

    private static AttributeModifiersComponent withItemArmorDefaults(ItemStack stack, AttributeModifiersComponent component) {
        if (hasArmorEntry(component)) {
            return component;
        }
        AttributeModifiersComponent itemModifiers = stack.getItem().getAttributeModifiers();
        if (itemModifiers == null || !hasArmorEntry(itemModifiers)) {
            return component;
        }
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(component.modifiers());
        entries.addAll(itemModifiers.modifiers());
        return new AttributeModifiersComponent(entries, component.showInTooltip());
    }

    private static AttributeModifiersComponent syncArmorBonus(ItemStack stack, AttributeModifiersComponent component, double target) {
        Double appliedBoxed = stack.get(BonfiresExtendedComponents.REINFORCE_ARMOR_BONUS);
        double applied = appliedBoxed == null ? 0.0 : appliedBoxed;
        double delta = target - applied;
        if (Math.abs(delta) < EPSILON) {
            return component;
        }
        AttributeModifiersComponent base = withItemArmorDefaults(stack, component);
        AttributeModifiersComponent shifted = shiftAttributes(base, delta, ReinforceDamage::isArmorAttribute, ArmorReinforcement::isArmorSlot);
        if (shifted == null && delta > 0 && stack.getItem() instanceof ArmorItem armorItem) {
            List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(base.modifiers());
            entries.add(new AttributeModifiersComponent.Entry(
                    EntityAttributes.GENERIC_ARMOR,
                    new EntityAttributeModifier(Identifier.of(BonfiresExtended.MOD_ID, "reinforce_armor"), delta, EntityAttributeModifier.Operation.ADD_VALUE),
                    AttributeModifierSlot.forEquipmentSlot(armorItem.getType().getEquipmentSlot())
            ));
            shifted = new AttributeModifiersComponent(entries, base.showInTooltip());
        }
        if (shifted != null) {
            storeBonus(stack, BonfiresExtendedComponents.REINFORCE_ARMOR_BONUS, target);
            return shifted;
        }
        storeBonus(stack, BonfiresExtendedComponents.REINFORCE_ARMOR_BONUS, 0.0);
        return component;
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
        for (ItemStack stack : inventory.armor) {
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
            entries.add(new AttributeModifiersComponent.Entry(
                    EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(BASE_ATTACK_DAMAGE_ID, delta, EntityAttributeModifier.Operation.ADD_VALUE),
                    AttributeModifierSlot.MAINHAND
            ));
        }
        return new AttributeModifiersComponent(entries, component.showInTooltip());
    }

    @Nullable
    private static AttributeModifiersComponent shiftAttributes(AttributeModifiersComponent component, double delta,
                                                               Predicate<RegistryEntry<EntityAttribute>> attributes,
                                                               Predicate<AttributeModifierSlot> slots) {
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(component.modifiers());
        Set<RegistryEntry<EntityAttribute>> boosted = new HashSet<>();
        for (int i = 0; i < entries.size(); i++) {
            AttributeModifiersComponent.Entry entry = entries.get(i);
            EntityAttributeModifier modifier = entry.modifier();
            AttributeModifierSlot slot = entry.slot();
            if (modifier.operation() != EntityAttributeModifier.Operation.ADD_VALUE
                    || !slots.test(slot)
                    || !attributes.test(entry.attribute())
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
