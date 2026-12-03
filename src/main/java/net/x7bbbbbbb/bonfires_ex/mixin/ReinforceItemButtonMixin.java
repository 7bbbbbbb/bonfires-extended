package net.x7bbbbbbb.bonfires_ex.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.x7bbbbbbb.bonfires_ex.util.MarqueeUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wehavecookies56.bonfires.client.gui.ReinforceScreen;
import wehavecookies56.bonfires.client.gui.widgets.ReinforceItemButton;

@Mixin(ReinforceItemButton.class)
public abstract class ReinforceItemButtonMixin extends ButtonWidget {

    @Unique
    private static final int BONFIRES_EX$MAX_NAME_LENGTH = 24;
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

        int rightBound = getX() + width - (parent.scrollBar.visible ? 8 : 0) - 4;
        int windowRight = rightBound - textRenderer.getWidth(suffix);
        int windowWidth = windowRight - x;
        int nameWidth = textRenderer.getWidth(name);
        if (windowWidth < 20 || nameWidth <= windowWidth) {
            return context.drawText(textRenderer, text, x, y, color, shadow);
        }

        // Keep the clip inside the list viewport so rows scrolled partly out of the list don't draw over its borders.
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

    private void restoreListScissor() {
        MinecraftClient mc = MinecraftClient.getInstance();
        double scale = mc.getWindow().getScaleFactor();
        RenderSystem.enableScissor(0, mc.getWindow().getHeight() - (int) ((getY() + BONFIRES_EX$LIST_HEIGHT) * scale),
                mc.getWindow().getWidth(), (int) (BONFIRES_EX$LIST_HEIGHT * scale));
    }
}
