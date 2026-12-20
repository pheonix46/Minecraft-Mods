package fr.raccourcis.mixin;

import fr.raccourcis.coffre.Recherche;
import fr.raccourcis.coffre.Verrous;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dessine les marques du mod (case verrouillée, recherche) en même temps que chaque case : elles restent
 * ainsi sous l'infobulle et sous l'objet tenu à la souris, comme la quantité ou la barre d'usure.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	/** Avant l'objet : le fond rouge d'une case verrouillée, derrière l'objet. */
	@Inject(method = "extractSlot", at = @At("HEAD"))
	private void raccourcis$fondCase(GuiGraphicsExtractor g, Slot slot, int sourisX, int sourisY, CallbackInfo ci) {
		Verrous.fond((AbstractContainerScreen<?>) (Object) this, g, slot);
	}

	/** Après l'objet mais avant la quantité : la recherche et le cadenas, la quantité reste lisible par-dessus. */
	@Inject(method = "extractSlot", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
	private void raccourcis$devantObjet(GuiGraphicsExtractor g, Slot slot, int sourisX, int sourisY, CallbackInfo ci) {
		AbstractContainerScreen<?> ecran = (AbstractContainerScreen<?>) (Object) this;
		Recherche.surligner(ecran, g, slot);
		Verrous.cadenas(ecran, g, slot);
	}
}
