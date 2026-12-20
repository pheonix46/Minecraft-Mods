package fr.raccourcis.tri;

import fr.raccourcis.shulker.OrdreCreatif;
import fr.raccourcis.shulker.Shulkers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Calcule un tri sans rien toucher : on simule en mémoire chaque clic gauche, exactement
 * comme le jeu le ferait, et on garde l'état attendu avant chaque clic. Pendant l'exécution,
 * le moindre écart entre le jeu et cette simulation arrête le tri.
 */
public final class PlanTri {
	/** Un clic gauche sur une case, avec l'état attendu juste avant. */
	public record Clic(int caseZone, ItemStack[] zoneAvant, ItemStack curseurAvant) {
	}

	/** Ordre du tri : par objet ; toutes les boîtes de Shulker sont regroupées, dans l'ordre de {@link #SHULKERS}. */
	private static final Comparator<ItemStack> ORDRE = Comparator
			.comparingInt(PlanTri::groupe)
			.thenComparing((a, b) -> Shulkers.estShulker(a) && Shulkers.estShulker(b) ? PlanTri.SHULKERS.compare(a, b) : 0)
			.thenComparingInt((ItemStack s) -> BuiltInRegistries.ITEM.getId(s.getItem()))
			.thenComparing(s -> s.getHoverName().getString())
			.thenComparing(s -> s.getComponentsPatch().toString())
			.thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());

	/**
	 * Ordre des boîtes de Shulker entre elles :
	 * vides au début (si réglé), puis les boîtes renommées par ordre alphabétique, puis les autres selon le réglage,
	 * puis les vides à la fin. « Par contenu » : une seule sorte d'objet avant les mélanges, objets dans l'ordre de
	 * l'inventaire créatif, les plus pleines d'abord, puis la couleur.
	 */
	private static final Comparator<ItemStack> SHULKERS = Comparator
			.comparingInt(PlanTri::rangShulker)
			.thenComparing(PlanTri::nomPerso)
			.thenComparing(PlanTri::selonReglage)
			.thenComparing(PlanTri::parContenu)
			.thenComparingInt(Shulkers::rangCouleur);

	/** 0 : vides au début ; 1 : renommées ; 2 : les autres ; 3 : vides à la fin. */
	private static int rangShulker(ItemStack s) {
		if (Shulkers.nommee(s)) {
			return 1;
		}
		if (Shulkers.vide(s)) {
			return TriConfig.shulkerVidesDebut() ? 0 : 3;
		}
		return 2;
	}

	private static String nomPerso(ItemStack s) {
		return Shulkers.nommee(s) ? s.getCustomName().getString().toLowerCase(Locale.ROOT) : "";
	}

	private static int selonReglage(ItemStack a, ItemStack b) {
		if (Shulkers.nommee(a) || Shulkers.vide(a)) {
			return 0;
		}
		return switch (TriConfig.ordreShulker()) {
			case CONTENU -> 0;
			case COULEUR -> Integer.compare(Shulkers.rangCouleur(a), Shulkers.rangCouleur(b));
			case NOM -> a.getHoverName().getString().compareToIgnoreCase(b.getHoverName().getString());
		};
	}

	private static int parContenu(ItemStack a, ItemStack b) {
		Shulkers.Resume ra = Shulkers.resume(a);
		Shulkers.Resume rb = Shulkers.resume(b);
		int c = Boolean.compare(!ra.pure(), !rb.pure());
		if (c == 0) {
			c = Integer.compare(OrdreCreatif.rang(ra.principal()), OrdreCreatif.rang(rb.principal()));
		}
		if (c == 0) {
			c = Double.compare(rb.remplissage(), ra.remplissage());
		}
		return c;
	}

	private static int groupe(ItemStack s) {
		if (Shulkers.estShulker(s)) {
			return BuiltInRegistries.ITEM.getId(Items.SHULKER_BOX);
		}
		return BuiltInRegistries.ITEM.getId(s.getItem());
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

	/**
	 * Étape 2 : placer les piles dans l'ordre, les cases vides à la fin. Si les boîtes de Shulker ne doivent
	 * pas bouger, leurs cases sont mises de côté : le reste est trié dans les autres cases, autour d'elles.
	 */
	private void ordonner() {
		boolean fixes = !TriConfig.deplacerShulker();
		List<Integer> places = new ArrayList<>();
		List<ItemStack> voulu = new ArrayList<>();
		for (int i = 0; i < zone.length; i++) {
			if (fixes && Shulkers.estShulker(zone[i])) {
				continue;
			}
			places.add(i);
			if (!zone[i].isEmpty()) {
				voulu.add(zone[i].copy());
			}
		}
		voulu.sort(ORDRE);
		for (int k = 0; k < voulu.size(); k++) {
			int i = places.get(k);
			ItemStack cible = voulu.get(k);
			if (identique(zone[i], cible)) {
				continue;
			}
			int source = -1;
			for (int m = k + 1; m < places.size(); m++) {
				int j = places.get(m);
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
