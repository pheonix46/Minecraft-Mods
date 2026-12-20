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
	 * Ce que contient une boîte : l'objet le plus présent (null si vide), le nombre de sortes d'objets,
	 * les cases occupées, la quantité de l'objet principal et le remplissage (de 0 à 1, en piles pleines).
	 */
	public record Resume(Item principal, int sortes, int casesOccupees, int totalPrincipal, double remplissage, int cases) {
		public boolean vide() {
			return principal == null;
		}

		/** Une seule sorte d'objet dans la boîte. */
		public boolean pure() {
			return sortes == 1;
		}
	}

	public static Resume resume(ItemStack pile) {
		return resume(cases(pile));
	}

	/** Résumé d'une liste de cases (cases vides comprises) : boîte de Shulker, coffre de l'Ender… */
	public static Resume resume(java.util.List<ItemStack> lesCases) {
		Map<Item, Integer> totaux = new HashMap<>();
		int[] occupees = {0};
		double[] remplissage = {0};
		lesCases.stream().filter(s -> !s.isEmpty()).forEach(s -> {
			totaux.merge(s.getItem(), s.getCount(), Integer::sum);
			occupees[0]++;
			remplissage[0] += (double) s.getCount() / Math.max(1, s.getMaxStackSize());
		});
		Item principal = null;
		int meilleur = -1;
		for (Map.Entry<Item, Integer> e : totaux.entrySet()) {
			int id = BuiltInRegistries.ITEM.getId(e.getKey());
			if (e.getValue() > meilleur || (e.getValue() == meilleur && id < BuiltInRegistries.ITEM.getId(principal))) {
				principal = e.getKey();
				meilleur = e.getValue();
			}
		}
		int cases = Math.max(1, lesCases.size());
		return new Resume(principal, totaux.size(), occupees[0], Math.max(0, meilleur), Math.min(1, remplissage[0] / cases), cases);
	}

	/** Boîte renommée par le joueur (à l'enclume). */
	public static boolean nommee(ItemStack pile) {
		return pile.getCustomName() != null;
	}

	/** Ordre des couleurs du jeu ; la Shulker violette d'origine (sans teinture) en premier. */
	public static int rangCouleur(ItemStack pile) {
		DyeColor couleur = couleur(pile.getItem());
		return couleur == null ? -1 : couleur.getId();
	}
}
