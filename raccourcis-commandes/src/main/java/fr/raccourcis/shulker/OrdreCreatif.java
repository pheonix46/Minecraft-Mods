package fr.raccourcis.shulker;

import fr.raccourcis.RaccourcisClient;
import fr.raccourcis.mixin.CreativeModeTabAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

/**
 * Rang de chaque objet dans l'inventaire créatif (blocs de construction, blocs colorés, naturels, fonctionnels,
 * redstone, outils, combat, nourriture, ingrédients…). La liste est recalculée ici, à part : les onglets
 * du jeu ne sont pas touchés.
 */
public final class OrdreCreatif {
	private static final int HORS_LISTE = 1_000_000;
	private static Map<Item, Integer> rangs = Map.of();
	private static HolderLookup.Provider pourQuelMonde;

	private OrdreCreatif() {
	}

	/** Plus petit = plus tôt dans l'inventaire créatif ; les objets absents passent après, par identifiant. */
	public static int rang(Item objet) {
		if (objet == null) {
			return Integer.MAX_VALUE;
		}
		construireSiBesoin();
		Integer rang = rangs.get(objet);
		return rang != null ? rang : HORS_LISTE + BuiltInRegistries.ITEM.getId(objet);
	}

	private static void construireSiBesoin() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		HolderLookup.Provider monde = minecraft.level.registryAccess();
		if (monde == pourQuelMonde) {
			return;
		}
		pourQuelMonde = monde;
		Map<Item, Integer> nouveaux = new HashMap<>();
		int[] suivant = {0};
		CreativeModeTab.ItemDisplayParameters parametres = new CreativeModeTab.ItemDisplayParameters(
				minecraft.player.connection.enabledFeatures(), false, monde);
		for (CreativeModeTab onglet : CreativeModeTabs.allTabs()) {
			if (onglet.getType() != CreativeModeTab.Type.CATEGORY) {
				continue;
			}
			try {
				((CreativeModeTabAccessor) onglet).raccourcis$generateur().accept(parametres,
						(pile, visibilite) -> nouveaux.putIfAbsent(pile.getItem(), suivant[0]++));
			} catch (RuntimeException e) {
				RaccourcisClient.LOGGER.warn("Onglet créatif {} ignoré pour l'ordre du tri", onglet.getDisplayName().getString(), e);
			}
		}
		rangs = nouveaux;
	}
}
