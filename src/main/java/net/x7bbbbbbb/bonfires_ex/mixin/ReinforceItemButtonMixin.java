package net.x7bbbbbbb.bonfires_ex.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;
import net.x7bbbbbbb.bonfires_ex.util.ArmorReinforcement;
import net.x7bbbbbbb.bonfires_ex.util.MarqueeUtil;
import net.x7bbbbbbb.bonfires_ex.util.RangedWeapons;
import net.x7bbbbbbb.bonfires_ex.util.ReinforceDamage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wehavecookies56.bonfires.LocalStrings;
import wehavecookies56.bonfires.client.gui.ReinforceScreen;
import wehavecookies56.bonfires.client.gui.widgets.ReinforceItemButton;
import wehavecookies56.bonfires.data.ReinforceHandler;

@Mixin(ReinforceItemButton.class)
public abstract class ReinforceItemButtonMixin extends ButtonWidget {

    @Unique
    private static final int BONFIRES_EX$MAX_NAME_LENGTH = 20;
    @Unique
    private static final int BONFIRES_EX$RIGHT_MARGIN_CHARS = 10;
    @Unique
    private static final int BONFIRES_EX$LIST_HEIGHT = 171;

    @Shadow(remap = false)
    ReinforceScreen parent;

    protected ReinforceItemButtonMixin(int x, int y, int width, int height, Text message, PressAction onPress, NarrationSupplier narrationSupplier) {
        super(x, y, width, height, message, onPress, narrationSupplier);
    }

    @Redirect(
            method = "drawButtons",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I",
                    ordinal = 0
            )
    )
    private int bonfires_ex$scrollLongNames(DrawContext context, TextRenderer textRenderer, String text, int x, int y, int color, boolean shadow) {
        int split = text.lastIndexOf(" > ");
        if (split <= BONFIRES_EX$MAX_NAME_LENGTH) {
            return context.drawText(textRenderer, text, x, y, color, shadow);
        }
        String name = text.substring(0, split);
        String suffix = text.substring(split);

        int rightBound = getX() + width - (parent.scrollBar.visible ? 8 : 0) - 4 - BONFIRES_EX$RIGHT_MARGIN_CHARS * textRenderer.getWidth("0");
        int windowRight = rightBound - textRenderer.getWidth(suffix);
        int windowWidth = windowRight - x;
        int nameWidth = textRenderer.getWidth(name);
        if (windowWidth < 20 || nameWidth <= windowWidth) {
            return context.drawText(textRenderer, text, x, y, color, shadow);
        }

        int top = Math.max(y - 1, getY());
        int bottom = Math.min(y + textRenderer.fontHeight + 1, getY() + BONFIRES_EX$LIST_HEIGHT);
        if (top < bottom) {
            context.enableScissor(x, top, windowRight, bottom);
            int scroll = MarqueeUtil.offset(nameWidth - windowWidth, 60, 1600);
            context.drawText(textRenderer, name, x - scroll, y, color, shadow);
            context.disableScissor();
            restoreListScissor();
        }
        if (y >= getY() - textRenderer.fontHeight && y <= getY() + BONFIRES_EX$LIST_HEIGHT) {
            context.drawText(textRenderer, suffix, windowRight, y, color, shadow);
        }
        return 0;
    }

    @WrapOperation(
            method = "drawButtons",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
                    ordinal = 0
            )
    )
    private void bonfires_ex$armorLabel(DrawContext context, TextRenderer textRenderer, Text label, int centerX, int y, int color,
                                        Operation<Void> original, @Local ItemStack item) {
        if (!ReinforceDamage.isMelee(item) && ArmorReinforcement.isArmor(item)) {
            label = Text.translatable("text.bonfires_ex.reinforce.armor");
        }
        original.call(context, textRenderer, label, centerX, y, color);
    }

    @WrapOperation(
            method = "drawButtons",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I",
                    ordinal = 1
            )
    )
    private int bonfires_ex$extraStatText(DrawContext context, TextRenderer textRenderer, String text, int x, int y, int color, boolean shadow,
                                             Operation<Integer> original, @Local ItemStack item) {
        boolean armor = !ReinforceDamage.isMelee(item) && ArmorReinforcement.isArmor(item);
        boolean ranged = !ReinforceDamage.isMelee(item) && !armor && RangedWeapons.isRangedWeapon(item);
        if (!armor && !ranged) {
            return original.call(context, textRenderer, text, x, y, color, shadow);
        }
        if (ranged && !RangedWeapons.hasRangedDamageModifier(item)) {
            return 0;
        }
        ReinforceHandler.ReinforceLevel level = ReinforceHandler.getReinforceLevel(item);
        double perLevel = armor ? BonfiresExtended.CONFIG.armorPerLevel() : BonfiresExtended.CONFIG.rangedDamagePerLevel();
        double current = perLevel * level.level();
        String next = level.level() == level.maxLevel()
                ? Text.translatable(LocalStrings.TEXT_REINFORCE_MAX).getString()
                : "+" + (current + perLevel);
        return original.call(context, textRenderer, "+" + current + " > " + next, x, y, color, shadow);
    }

    @Unique
    private void restoreListScissor() {
        MinecraftClient mc = MinecraftClient.getInstance();
        double scale = mc.getWindow().getScaleFactor();
        RenderSystem.enableScissor(0, mc.getWindow().getHeight() - (int) ((getY() + BONFIRES_EX$LIST_HEIGHT) * scale),
                mc.getWindow().getWidth(), (int) (BONFIRES_EX$LIST_HEIGHT * scale));
    }
}
