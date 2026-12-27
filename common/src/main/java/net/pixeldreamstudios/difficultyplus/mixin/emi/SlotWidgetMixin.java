package net.pixeldreamstudios.difficultyplus.mixin.emi;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.pixeldreamstudios.difficultyplus.compat.emi.EmiRuleLines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = SlotWidget.class, remap = false)
public abstract class SlotWidgetMixin {

    @Inject(method = "addSlotTooltip", at = @At("TAIL"))
    private void difficultyplus$ruleTooltip(List<ClientTooltipComponent> list, CallbackInfo info) {
        SlotWidget slot = (SlotWidget) (Object) this;
        list.addAll(EmiRuleLines.tooltip(slot.getRecipe(), slot.getStack()));
    }

    @Inject(method = "drawOverlay", at = @At("TAIL"))
    private void difficultyplus$ruleMark(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
        SlotWidget slot = (SlotWidget) (Object) this;
        if (EmiRuleLines.ruled(slot.getRecipe(), slot.getStack())) {
            Bounds bounds = slot.getBounds();
            EmiRuleLines.mark(graphics, bounds.x(), bounds.y());
        }
    }
}
