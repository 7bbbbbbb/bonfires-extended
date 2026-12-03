package net.x7bbbbbbb.bonfires_ex.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

public final class PuffishSkillsCompat {

    private static final String MOD_ID = "puffish_skills";

    private static boolean resolved;
    private static boolean usable;
    private static Method getInstance;
    private static Method openScreen;
    private static Field screenDataField;
    private static Method getCategoriesCount;

    private PuffishSkillsCompat() {
    }

    public static boolean isLoaded() {
        return FabricLoader.getInstance().isModLoaded(MOD_ID);
    }
    public static boolean hasSkillTree() {
        if (!resolve()) {
            return false;
        }
        try {
            Object instance = getInstance.invoke(null);
            if (instance == null) {
                return false;
            }
            Object screenData = screenDataField.get(instance);
            return screenData != null && (int) getCategoriesCount.invoke(screenData) > 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable(e);
            return false;
        }
    }

    public static void openScreen() {
        if (!resolve()) {
            return;
        }
        try {
            Object instance = getInstance.invoke(null);
            if (instance != null) {
                openScreen.invoke(instance, Optional.empty());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable(e);
        }
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            if (isLoaded()) {
                try {
                    Class<?> clientMod = Class.forName("net.puffish.skillsmod.client.SkillsClientMod");
                    getInstance = clientMod.getMethod("getInstance");
                    openScreen = clientMod.getMethod("openScreen", Optional.class);
                    screenDataField = clientMod.getDeclaredField("screenData");
                    screenDataField.setAccessible(true);
                    getCategoriesCount = screenDataField.getType().getMethod("getCategoriesCount");
                    usable = true;
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    disable(e);
                }
            }
        }
        return usable;
    }

    private static void disable(Throwable e) {
        usable = false;
        BonfiresExtended.LOGGER.warn("Pufferfish's Skills integration disabled, its internals are not what was expected", e);
    }
}
