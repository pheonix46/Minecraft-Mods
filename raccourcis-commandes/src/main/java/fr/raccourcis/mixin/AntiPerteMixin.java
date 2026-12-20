package fr.raccourcis.mixin;

import fr.raccourcis.coffre.AntiPerte;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Annule, avant tout envoi au serveur, un clic qui jetterait (ou transférerait) l'objet d'une case verrouillée. */
@Mixin(AbstractContainerScreen.class)
public abstract class AntiPerteMixin {
	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
			at = @At("HEAD"), cancellable = true)
	private void raccourcis$antiPerte(Slot slot, int idCase, int bouton, ContainerInput action, CallbackInfo ci) {
		if (AntiPerte.bloquerClic((AbstractContainerScreen<?>) (Object) this, slot, idCase, bouton, action)) {
			ci.cancel();
		}
	}
}
