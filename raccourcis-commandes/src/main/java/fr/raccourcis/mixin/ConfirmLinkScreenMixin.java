package fr.raccourcis.mixin;

import fr.raccourcis.Langue;
import fr.raccourcis.navigateur.Navigateur;
import fr.raccourcis.navigateur.NavigateurConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URI;

/**
 * Ajoute « Ouvrir dans le jeu » à la fenêtre qui demande confirmation avant d'ouvrir un lien (chat…),
 * seulement si le navigateur est disponible (MCEF Modern installée, fonction et bouton activés).
 */
@Mixin(ConfirmLinkScreen.class)
public abstract class ConfirmLinkScreenMixin {
	@Shadow
	@Final
	private URI url;

	@Inject(method = "addButtons", at = @At("TAIL"))
	private void raccourcis$ouvrirDansLeJeu(LinearLayout disposition, CallbackInfo ci) {
		if (url == null || !Navigateur.disponible() || !NavigateurConfig.boutonLiens()) {
			return;
		}
		String adresse = url.toString();
		if (!Navigateur.estAdresseWeb(adresse)) {
			return;
		}
		disposition.addChild(Button.builder(Component.literal(Langue.t("Ouvrir dans le jeu", "Open in game")),
						b -> Navigateur.ouvrir(adresse))
				.width(100)
				.tooltip(Tooltip.create(Component.literal(Langue.t(
						"Ouvrir ce lien dans le navigateur du jeu, sans quitter Minecraft.",
						"Open this link in the in-game browser, without leaving Minecraft."))))
				.build());
	}
}
