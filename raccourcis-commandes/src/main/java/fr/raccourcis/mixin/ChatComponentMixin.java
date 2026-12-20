package fr.raccourcis.mixin;

import fr.raccourcis.chat.ChatAmeliore;
import fr.raccourcis.chat.ChatConfig;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Chat amélioré : historique plus long, heure devant les messages, messages répétés regroupés. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@Shadow
	@Final
	private List<GuiMessage> allMessages;

	@Shadow
	@Final
	private List<GuiMessage.Line> trimmedMessages;

	/** Le jeu garde 100 lignes : on en garde autant que réglé. */
	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
	private int raccourcis$historique(int limite) {
		return ChatConfig.historique();
	}

	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
	private Component raccourcis$preparer(Component contenu) {
		return ChatAmeliore.preparer(allMessages, trimmedMessages, contenu);
	}

	@Inject(method = "addMessage", at = @At("TAIL"))
	private void raccourcis$apresAjout(CallbackInfo ci) {
		ChatAmeliore.apresAjout(allMessages);
	}
}
