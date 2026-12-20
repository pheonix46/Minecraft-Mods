package fr.raccourcis.shulker;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.HashMap;
import java.util.Map;

/** Lecture du contenu d'une boîte de Shulker (envoyé par le serveur avec l'objet). */
public final class Shulkers {
	public static final int CASES = 27;

	private Shulkers() {
	}

	public static boolean estShulker(ItemStack pile) {
		return !pile.isEmpty() && estShulker(pile.getItem());
	}

	public static boolean estShulker(Item objet) {
		return objet instanceof BlockItem bloc && bloc.getBlock() instanceof ShulkerBoxBlock;
	}

	/** Couleur de la boîte, ou null pour la Shulker violette d'origine (sans teinture). */
	public static DyeColor couleur(Item objet) {
		return objet instanceof BlockItem bloc && bloc.getBlock() instanceof ShulkerBoxBlock shulker ? shulker.getColor() : null;
	}

	public static ItemContainerContents contenu(ItemStack pile) {
		ItemContainerContents contenu = pile.get(DataComponents.CONTAINER);
		return contenu == null ? ItemContainerContents.EMPTY : contenu;
	}

	public static boolean vide(ItemStack pile) {
		return !contenu(pile).nonEmptyItems().iterator().hasNext();
	}

	/**
	 * Les cases dans l'ordre, cases vides comprises : 27 pour une Shulker, sinon le nombre de cases
	 * enregistrées arrondi à une ligne de 9 (coffre récupéré avec son contenu, par exemple).
	 */
	public static NonNullList<ItemStack> cases(ItemStack pile) {
		int taille = estShulker(pile) ? CASES : Math.min(54, Math.max(9, (contenu(pile).size() + 8) / 9 * 9));
		NonNullList<ItemStack> cases = NonNullList.withSize(taille, ItemStack.EMPTY);
		contenu(pile).copyInto(cases);
		return cases;
	}

	/**
	 * L'objet le plus présent dans la boîte (identifiant de registre), pour ranger côte à côte les boîtes
	 * qui contiennent la même chose. Une boîte vide renvoie la plus grande valeur : elle passe après.
	 */
	public static int objetPrincipal(ItemStack pile) {
		Map<Item, Integer> totaux = new HashMap<>();
		contenu(pile).nonEmptyItemCopyStream().forEach(s -> totaux.merge(s.getItem(), s.getCount(), Integer::sum));
		Item principal = null;
		int meilleur = -1;
		for (Map.Entry<Item, Integer> e : totaux.entrySet()) {
			int id = BuiltInRegistries.ITEM.getId(e.getKey());
			if (e.getValue() > meilleur || (e.getValue() == meilleur && id < BuiltInRegistries.ITEM.getId(principal))) {
				principal = e.getKey();
				meilleur = e.getValue();
			}
		}
		return principal == null ? Integer.MAX_VALUE : BuiltInRegistries.ITEM.getId(principal);
	}
}
