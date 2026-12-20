package fr.raccourcis.tri;

import fr.raccourcis.shulker.Shulkers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Calcule un tri sans rien toucher : on simule en mémoire chaque clic gauche, exactement
 * comme le jeu le ferait, et on garde l'état attendu avant chaque clic. Pendant l'exécution,
 * le moindre écart entre le jeu et cette simulation arrête le tri.
 */
public final class PlanTri {
	/** Un clic gauche sur une case, avec l'état attendu juste avant. */
	public record Clic(int caseZone, ItemStack[] zoneAvant, ItemStack curseurAvant) {
	}

	/**
	 * Ordre du tri : par objet. Avec le réglage « Shulker par contenu », toutes les boîtes de Shulker sont
	 * regroupées, celles qui contiennent le même objet principal côte à côte, puis par couleur ; les vides à la fin.
	 */
	private static final Comparator<ItemStack> ORDRE = Comparator
			.comparingInt(PlanTri::groupe)
			.thenComparingInt(PlanTri::contenuShulker)
			.thenComparingInt((ItemStack s) -> BuiltInRegistries.ITEM.getId(s.getItem()))
			.thenComparing(s -> s.getHoverName().getString())
			.thenComparing(s -> s.getComponentsPatch().toString())
			.thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());

	private static int groupe(ItemStack s) {
		if (TriConfig.shulkerParContenu() && Shulkers.estShulker(s)) {
			return BuiltInRegistries.ITEM.getId(Items.SHULKER_BOX);
		}
		return BuiltInRegistries.ITEM.getId(s.getItem());
	}

	private static int contenuShulker(ItemStack s) {
		return TriConfig.shulkerParContenu() && Shulkers.estShulker(s) ? Shulkers.objetPrincipal(s) : 0;
	}

	private final ItemStack[] zone;
	private ItemStack curseur = ItemStack.EMPTY;
	private final List<Clic> clics = new ArrayList<>();

	private PlanTri(List<ItemStack> contenu) {
		zone = new ItemStack[contenu.size()];
		for (int i = 0; i < zone.length; i++) {
			zone[i] = contenu.get(i).copy();
		}
	}

	/** Les clics à faire pour trier ce contenu (vide si c'est déjà trié). */
	public static List<Clic> calculer(List<ItemStack> contenu) {
		PlanTri plan = new PlanTri(contenu);
		plan.regrouper();
		plan.ordonner();
		return plan.clics;
	}

	/** Simule un clic gauche (ramasser / poser / échanger / compléter une pile). */
	private void cliquer(int i) {
		clics.add(new Clic(i, copie(zone), curseur.copy()));
		ItemStack caseActuelle = zone[i];
		if (curseur.isEmpty()) {
			if (!caseActuelle.isEmpty()) {
				curseur = caseActuelle;
				zone[i] = ItemStack.EMPTY;
			}
		} else if (caseActuelle.isEmpty()) {
			zone[i] = curseur;
			curseur = ItemStack.EMPTY;
		} else if (ItemStack.isSameItemSameComponents(caseActuelle, curseur)) {
			int place = caseActuelle.getMaxStackSize() - caseActuelle.getCount();
			int deplace = Math.max(0, Math.min(place, curseur.getCount()));
			caseActuelle.setCount(caseActuelle.getCount() + deplace);
			curseur.setCount(curseur.getCount() - deplace);
			if (curseur.getCount() <= 0) {
				curseur = ItemStack.EMPTY;
			}
		} else {
			zone[i] = curseur;
			curseur = caseActuelle;
		}
	}

	/** Étape 1 : réunir les piles incomplètes d'un même objet. */
	private void regrouper() {
		boolean change = true;
		while (change) {
			change = false;
			for (int a = 0; a < zone.length && !change; a++) {
				if (!incomplete(zone[a])) {
					continue;
				}
				for (int b = zone.length - 1; b > a; b--) {
					if (incomplete(zone[b]) && ItemStack.isSameItemSameComponents(zone[a], zone[b])) {
						cliquer(b);
						cliquer(a);
						if (!curseur.isEmpty()) {
							cliquer(b);
						}
						change = true;
						break;
					}
				}
			}
		}
	}

	/** Étape 2 : placer les piles dans l'ordre, les cases vides à la fin. */
	private void ordonner() {
		List<ItemStack> voulu = new ArrayList<>();
		for (ItemStack s : zone) {
			if (!s.isEmpty()) {
				voulu.add(s.copy());
			}
		}
		voulu.sort(ORDRE);
		for (int i = 0; i < voulu.size(); i++) {
			ItemStack cible = voulu.get(i);
			if (identique(zone[i], cible)) {
				continue;
			}
			int source = -1;
			for (int j = i + 1; j < zone.length; j++) {
				if (identique(zone[j], cible)) {
					source = j;
					break;
				}
			}
			if (source < 0) {
				continue;
			}
			cliquer(source);
			cliquer(i);
			if (!curseur.isEmpty()) {
				cliquer(source);
			}
		}
	}

	private static boolean incomplete(ItemStack s) {
		return !s.isEmpty() && s.isStackable() && s.getCount() < s.getMaxStackSize();
	}

	public static boolean identique(ItemStack a, ItemStack b) {
		if (a.isEmpty() || b.isEmpty()) {
			return a.isEmpty() && b.isEmpty();
		}
		return a.getCount() == b.getCount() && ItemStack.isSameItemSameComponents(a, b);
	}

	private static ItemStack[] copie(ItemStack[] source) {
		ItemStack[] resultat = new ItemStack[source.length];
		for (int i = 0; i < source.length; i++) {
			resultat[i] = source[i].copy();
		}
		return resultat;
	}
}
