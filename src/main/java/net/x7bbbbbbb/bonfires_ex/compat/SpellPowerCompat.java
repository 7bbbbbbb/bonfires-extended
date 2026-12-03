package net.x7bbbbbbb.bonfires_ex.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.entry.RegistryEntry;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

import java.util.HashSet;
import java.util.Set;

public final class SpellPowerCompat {

    private static final String MOD_ID = "spell_power";

    private static Set<RegistryEntry<EntityAttribute>> attributes;

    private SpellPowerCompat() {
    }

    public static boolean isSpellPowerAttribute(RegistryEntry<EntityAttribute> attribute) {
        if (attributes == null) {
            attributes = resolve();
        }
        return attributes.contains(attribute);
    }

    @SuppressWarnings("unchecked")
    private static Set<RegistryEntry<EntityAttribute>> resolve() {
        Set<RegistryEntry<EntityAttribute>> result = new HashSet<>();
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
            return result;
        }
        try {
            Class<?> schoolsClass = Class.forName("net.spell_power.api.SpellSchools");
            for (Object school : (Set<?>) schoolsClass.getMethod("all").invoke(null)) {
                boolean magic = (boolean) school.getClass().getMethod("isMagicArchetype").invoke(school);
                Object entry = school.getClass().getMethod("getAttributeEntry").invoke(school);
                if (magic && entry instanceof RegistryEntry<?> registryEntry) {
                    result.add((RegistryEntry<EntityAttribute>) registryEntry);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            BonfiresExtended.LOGGER.warn("Spell Power integration disabled, its API is not what was expected", e);
            result.clear();
        }
        return result;
    }
}
