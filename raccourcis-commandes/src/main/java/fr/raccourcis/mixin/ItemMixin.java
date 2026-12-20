package fr.raccourcis.mixin;

import fr.raccourcis.shulker.ApercuShulker;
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
}
