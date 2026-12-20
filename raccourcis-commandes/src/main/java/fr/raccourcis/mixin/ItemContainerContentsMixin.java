package fr.raccourcis.mixin;

import fr.raccourcis.tri.TriConfig;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** Quand la grille est affichée, la liste de texte du jeu (« Diamant x64… ») ferait doublon : on la retire. */
@Mixin(ItemContainerContents.class)
public class ItemContainerContentsMixin {
	@Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
	private void raccourcis$sansListe(Item.TooltipContext contexte, Consumer<Component> sortie, TooltipFlag options,
			DataComponentGetter composants, CallbackInfo info) {
		ItemContainerContents contenu = (ItemContainerContents) (Object) this;
		if (TriConfig.apercuShulker() && contenu.nonEmptyItems().iterator().hasNext()) {
			info.cancel();
		}
	}
}
