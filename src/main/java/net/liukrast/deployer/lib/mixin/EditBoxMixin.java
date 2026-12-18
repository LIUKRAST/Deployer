package net.liukrast.deployer.lib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.liukrast.deployer.lib.blockEntity.behaviour.advancedValueSettings.ValueEditBox;
import net.liukrast.deployer.lib.mixinExtensions.TextShadowToggle;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.gui.components.EditBox;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EditBox.class)
public class EditBoxMixin implements TextShadowToggle {
    @Unique private boolean deployer$textShadow = true;
    @Shadow private boolean isEditable;
    @Shadow private int textColor;
    @Shadow private int textColorUneditable;

    @ModifyExpressionValue(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;getX()I"))
    private int getTextX(int original){
        return EditBox.class.cast(this) instanceof ValueEditBox ? original + 5 : original;
    }

    @ModifyExpressionValue(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;getY()I"))
    private int getTextY(int original){
        return EditBox.class.cast(this) instanceof ValueEditBox ? original + 1 : original;
    }

    @ModifyArg(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"), index = 4)
    private int getCursorMaxY(int maxY) {
        return EditBox.class.cast(this) instanceof ValueEditBox ? maxY - 1 : maxY;
    }

    @ModifyArg(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"), index = 5)
    private int getCursorColor(int cursorColor) {
        int color = (isEditable ? textColor : textColorUneditable) | 0xFF000000;
        return EditBox.class.cast(this) instanceof ValueEditBox ? color : cursorColor;
    }

    @ModifyArg(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;renderHighlight(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"), index = 4)
    private int getHighlightMaxY(int maxY) {
        return EditBox.class.cast(this) instanceof ValueEditBox ? maxY - 1 : maxY;
    }

    @ModifyExpressionValue(method = "renderHighlight", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/EditBox;width:I", opcode = Opcodes.GETFIELD))
    private int getHighlightWidth(int original) {
        return EditBox.class.cast(this) instanceof ValueEditBox ? original - 5 : original;
    }

    @Override
    public void deployer$setTextShadow(boolean textShadow) {
        this.deployer$textShadow = textShadow;
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"))
    private int deployer$shadowSequence(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color, Operation<Integer> original) {
        return deployer$textShadow ? original.call(graphics, font, text, x, y, color) : graphics.drawString(font, text, x, y, color, false);
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"))
    private int deployer$shadowComponent(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Integer> original) {
        return deployer$textShadow ? original.call(graphics, font, text, x, y, color) : graphics.drawString(font, text, x, y, color, false);
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"))
    private int deployer$shadowString(GuiGraphics graphics, Font font, String text, int x, int y, int color, Operation<Integer> original) {
        return deployer$textShadow ? original.call(graphics, font, text, x, y, color) : graphics.drawString(font, text, x, y, color, false);
    }
}
