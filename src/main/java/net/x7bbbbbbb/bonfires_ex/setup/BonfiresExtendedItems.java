package net.x7bbbbbbb.bonfires_ex.setup;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

public class BonfiresExtendedItems {

    public static final Item KINDLING_SOUL = Registry.register(
            Registries.ITEM,
            Identifier.of(BonfiresExtended.MOD_ID, "kindling_soul"),
            new Item(new Item.Settings().maxCount(16))
    );

    public static void init() {
        // Loads the class so the registrations above happen while the registries are still open.
    }
}
