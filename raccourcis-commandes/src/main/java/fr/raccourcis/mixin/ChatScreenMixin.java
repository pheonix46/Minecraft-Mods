package fr.raccourcis.mixin;

import fr.raccourcis.chat.ChatAmeliore;
import fr.raccourcis.chat.ChatConfig;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ctrl + clic gauche sur une ligne du chat : elle est copiée dans le presse-papier. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void raccourcis$copier(MouseButtonEvent clic, boolean double_, CallbackInfoReturnable<Boolean> cir) {
		if (ChatConfig.copier() && (clic.button() == 0 || clic.button() == 1)
				&& (clic.hasControlDown() || net.minecraft.client.Minecraft.getInstance().hasControlDown()) && ChatAmeliore.copier(clic.x(), clic.y())) {
			cir.setReturnValue(true);
		}
	}
}
