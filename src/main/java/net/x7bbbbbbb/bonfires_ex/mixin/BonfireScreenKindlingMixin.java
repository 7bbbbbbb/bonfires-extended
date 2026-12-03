package net.x7bbbbbbb.bonfires_ex.mixin;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.x7bbbbbbb.bonfires_ex.compat.PuffishSkillsCompat;
import net.x7bbbbbbb.bonfires_ex.kindling.KindleBonfirePayload;
import net.x7bbbbbbb.bonfires_ex.kindling.KindlingManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wehavecookies56.bonfires.bonfire.Bonfire;
import wehavecookies56.bonfires.bonfire.BonfireRegistry;
import wehavecookies56.bonfires.client.gui.BonfireScreen;
import wehavecookies56.bonfires.tiles.BonfireTileEntity;

import java.util.ArrayList;
import java.util.List;

@Mixin(BonfireScreen.class)
public abstract class BonfireScreenKindlingMixin extends Screen {

    @Unique
    private static final int BONFIRES_EX$ANIMATION_TICKS = 40;
    @Unique
    private static final int BONFIRES_EX$BUTTON_STEP = 21;

    @Shadow(remap = false)
    private ButtonWidget travel;
    @Shadow(remap = false)
    private ButtonWidget reinforce;
    @Shadow(remap = false)
    private ButtonWidget leave;
    @Shadow(remap = false)
    private boolean travelOpen;
    @Shadow(remap = false)
    @Final
    private BonfireTileEntity bonfire;
    @Shadow(remap = false)
    public BonfireRegistry registry;
    @Shadow(remap = false)
    @Final
    public boolean canReinforce;

    @Shadow(remap = false)
    protected abstract void updateButtons();

    @Unique
    private ButtonWidget bonfires_ex$kindle;
    @Unique
    private ButtonWidget bonfires_ex$skills;
    @Unique
    private int bonfires_ex$hiddenTicks;

    protected BonfireScreenKindlingMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void bonfires_ex$addKindleButton(CallbackInfo ci) {
        bonfires_ex$kindle = ButtonWidget.builder(Text.translatable("button.bonfires_ex.kindle"), button -> bonfires_ex$onKindle())
                .size(80, 20)
                .build();
        addDrawableChild(bonfires_ex$kindle);
        bonfires_ex$skills = ButtonWidget.builder(Text.translatable("button.bonfires_ex.skills"), button -> PuffishSkillsCompat.openScreen())
                .size(80, 20)
                .build();
        addDrawableChild(bonfires_ex$skills);
        updateButtons();
    }

    @Inject(method = "updateButtons", at = @At("TAIL"), remap = false)
    private void bonfires_ex$updateKindling(CallbackInfo ci) {
        if (bonfires_ex$kindle == null) {
            return; // still inside init(), the button doesn't exist yet
        }
        if (travelOpen) {
            travel.setTooltip(null);
            bonfires_ex$kindle.visible = false;
            bonfires_ex$kindle.active = false;
            bonfires_ex$skills.visible = false;
            bonfires_ex$skills.active = false;
            return;
        }

        boolean kindling = KindlingManager.isEnabled();
        int level = KindlingManager.getLevel(registry.getBonfire(bonfire.getID()));
        int max = KindlingManager.maxLevel(canReinforce);

        travel.active = level >= KindlingManager.TRAVEL_LEVEL;
        travel.setTooltip(travel.active ? null
                : Tooltip.of(Text.translatable("tooltip.bonfires_ex.kindle.travel", KindlingManager.TRAVEL_LEVEL - level)));
        if (canReinforce) {
            reinforce.active = level >= KindlingManager.REINFORCE_LEVEL;
            reinforce.setTooltip(reinforce.active ? null
                    : Tooltip.of(Text.translatable("tooltip.bonfires_ex.kindle.reinforce", KindlingManager.REINFORCE_LEVEL - level)));
        }

        bonfires_ex$kindle.visible = kindling;
        bonfires_ex$kindle.active = kindling && level < max;
        if (kindling) {
            bonfires_ex$kindle.setTooltip(Tooltip.of(level < max
                    ? Text.translatable("tooltip.bonfires_ex.kindle.use", level, max)
                    : Text.translatable("tooltip.bonfires_ex.kindle.max")));
        }

        boolean skills = PuffishSkillsCompat.hasSkillTree();
        bonfires_ex$skills.visible = skills;
        bonfires_ex$skills.active = skills;

        int y = travel.getY() + BONFIRES_EX$BUTTON_STEP;
        if (canReinforce) {
            reinforce.setY(y);
            y += BONFIRES_EX$BUTTON_STEP;
        }
        if (kindling) {
            bonfires_ex$kindle.setX(travel.getX());
            bonfires_ex$kindle.setY(y);
            y += BONFIRES_EX$BUTTON_STEP;
        }
        if (skills) {
            bonfires_ex$skills.setX(travel.getX());
            bonfires_ex$skills.setY(y);
            y += BONFIRES_EX$BUTTON_STEP;
        }
        leave.setY(y);
    }

    @Unique
    private void bonfires_ex$onKindle() {
        if (bonfires_ex$hiddenTicks > 0 || client == null || client.player == null) {
            return;
        }
        Bonfire current = registry.getBonfire(bonfire.getID());
        if (KindlingManager.getLevel(current) >= KindlingManager.maxLevel(canReinforce)) {
            return;
        }
        if (!KindlingManager.hasSoul(client.player)) {
            client.player.sendMessage(Text.translatable("message.bonfires_ex.kindle.no_soul"), true);
            client.setScreen(null);
            return;
        }
        ClientPlayNetworking.send(new KindleBonfirePayload(bonfire.getPos()));
        bonfires_ex$hiddenTicks = BONFIRES_EX$ANIMATION_TICKS;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void bonfires_ex$hideWhileKindling(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (bonfires_ex$hiddenTicks > 0) {
            ci.cancel();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void bonfires_ex$blockClicksWhileHidden(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (bonfires_ex$hiddenTicks > 0) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void bonfires_ex$tickAnimation(CallbackInfo ci) {
        if (bonfires_ex$hiddenTicks > 0) {
            setFocused(null);
            if (--bonfires_ex$hiddenTicks == 0) {
                updateButtons();
            }
        }
    }

    @ModifyVariable(method = "createSeries", at = @At("STORE"), ordinal = 0, remap = false)
    private List<Bonfire> bonfires_ex$hideUnkindledBonfires(List<Bonfire> bonfires) {
        List<Bonfire> filtered = new ArrayList<>();
        for (Bonfire b : bonfires) {
            if (KindlingManager.getLevel(b) >= KindlingManager.TRAVEL_LEVEL) {
                filtered.add(b);
            }
        }
        return filtered;
    }
}
