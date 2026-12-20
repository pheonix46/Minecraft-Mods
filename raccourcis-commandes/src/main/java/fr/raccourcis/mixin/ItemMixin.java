package fr.raccourcis.mixin;

import fr.raccourcis.shulker.ApercuShulker;
import fr.raccourcis.shulker.Shulkers;
import fr.raccourcis.tri.TriConfig;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Les objets qui contiennent d'autres objets (boîtes de Shulker…) montrent une grille dans leur infobulle. */
@Mixin(Item.class)
public class ItemMixin {
	@Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
	private void raccourcis$apercuContenu(ItemStack pile, CallbackInfoReturnable<Optional<TooltipComponent>> retour) {
		Optional<TooltipComponent> apercu = ApercuShulker.pour(pile);
		if (apercu.isPresent()) {
			retour.setReturnValue(apercu);
		}
	}

	/** Jauge de remplissage des boîtes de Shulker, comme celle du sac. */
	@Inject(method = "isBarVisible", at = @At("HEAD"), cancellable = true)
	private void raccourcis$jaugeVisible(ItemStack pile, CallbackInfoReturnable<Boolean> retour) {
		if (raccourcis$jauge(pile)) {
			retour.setReturnValue(true);
		}
	}

	@Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
	private void raccourcis$jaugeLargeur(ItemStack pile, CallbackInfoReturnable<Integer> retour) {
		if (raccourcis$jauge(pile)) {
			double remplissage = Shulkers.resume(pile).remplissage();
			retour.setReturnValue(Math.max(1, Math.min(13, (int) Math.ceil(13 * remplissage))));
		}
	}

	@Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
	private void raccourcis$jaugeCouleur(ItemStack pile, CallbackInfoReturnable<Integer> retour) {
		if (raccourcis$jauge(pile)) {
			retour.setReturnValue(Shulkers.resume(pile).remplissage() >= 0.999 ? 0xFFFF5555 : 0xFF7087FF);
		}
	}

	private static boolean raccourcis$jauge(ItemStack pile) {
		return TriConfig.jaugeShulker() && Shulkers.estShulker(pile) && !Shulkers.vide(pile);
	}
}
