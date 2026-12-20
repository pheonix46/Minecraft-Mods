package fr.raccourcis.mixin;

import fr.raccourcis.coffre.AntiPerte;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Touche Q en jeu : l'objet en main n'est pas jeté s'il est dans une case verrouillée. */
@Mixin(MultiPlayerGameMode.class)
public abstract class JetEnMainMixin {
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void raccourcis$antiJet(LocalPlayer joueur, boolean toutLeTas, CallbackInfo ci) {
		if (AntiPerte.bloquerJetEnMain(joueur.getInventory())) {
			ci.cancel();
		}
	}
}
