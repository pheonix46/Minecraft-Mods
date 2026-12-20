package fr.raccourcis.mixin;

import fr.raccourcis.shulker.ApercuShulker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** L'infobulle d'une boîte de Shulker prend un cadre de la couleur de la boîte. */
@Mixin(GuiGraphicsExtractor.class)
public class GuiGraphicsExtractorMixin {
	@Unique
	private static Identifier raccourcis$style;

	@Inject(method = "tooltip", at = @At("HEAD"))
	private void raccourcis$chercherCouleur(Font police, List<ClientTooltipComponent> composants, int x, int y,
			ClientTooltipPositioner positionneur, Identifier style, boolean focus, CallbackInfo info) {
		raccourcis$style = null;
		// Un style déjà choisi par le serveur ou un autre mod est respecté.
		if (style != null) {
			return;
		}
		for (ClientTooltipComponent composant : composants) {
			if (composant instanceof ApercuShulker.Grille grille) {
				raccourcis$style = grille.style();
				return;
			}
		}
	}

	@ModifyArg(method = "tooltip", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V"),
			index = 5)
	private Identifier raccourcis$cadreColore(Identifier style) {
		return raccourcis$style != null ? raccourcis$style : style;
	}
}
