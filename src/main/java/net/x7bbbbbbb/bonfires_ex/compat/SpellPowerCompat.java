package net.x7bbbbbbb.bonfires_ex.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.entry.RegistryEntry;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

import java.util.HashSet;
import java.util.Set;

public final class SpellPowerCompat {

    private static final String MOD_ID = "spell_power";

    private static boolean resolved;
    private static final Set<RegistryEntry<EntityAttribute>> MAGIC = new HashSet<>();
    private static final Set<RegistryEntry<EntityAttribute>> ARCHERY = new HashSet<>();

    private SpellPowerCompat() {
    }

    public static boolean isSpellPowerAttribute(RegistryEntry<EntityAttribute> attribute) {
        resolve();
        return MAGIC.contains(attribute);
    }

    public static boolean isArcheryAttribute(RegistryEntry<EntityAttribute> attribute) {
        resolve();
        return ARCHERY.contains(attribute);
    }

    @SuppressWarnings("unchecked")
    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
            return;
        }
        try {
            Class<?> schoolsClass = Class.forName("net.spell_power.api.SpellSchools");
            for (Object school : (Set<?>) schoolsClass.getMethod("all").invoke(null)) {
                Object entry = school.getClass().getMethod("getAttributeEntry").invoke(school);
                if (!(entry instanceof RegistryEntry<?> registryEntry)) {
                    continue;
                }
                Object archetype = school.getClass().getField("archetype").get(school);
                String name = ((Enum<?>) archetype).name();
                if (name.equals("MAGIC")) {
                    MAGIC.add((RegistryEntry<EntityAttribute>) registryEntry);
                } else if (name.equals("ARCHERY")) {
                    ARCHERY.add((RegistryEntry<EntityAttribute>) registryEntry);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            BonfiresExtended.LOGGER.warn("Spell Power integration disabled, its API is not what was expected", e);
            MAGIC.clear();
            ARCHERY.clear();
        }
    }
}
