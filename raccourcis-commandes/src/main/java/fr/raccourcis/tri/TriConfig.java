package fr.raccourcis.tri;

import fr.raccourcis.Langue;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fr.raccourcis.RaccourcisClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Réglages du tri, dans config/raccourcis-commandes/tri.json.
 * ticksEntreClics : 3 par défaut (environ 7 clics par seconde). Plus grand = plus lent et plus sûr.
 */
public final class TriConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = fr.raccourcis.Dossier.fichier("tri", "raccourcis-tri");

	private static Donnees donnees = new Donnees();

	private static final class Donnees {
		boolean active = true;
		int ticksEntreClics = 3;
		/** Ancien réglage (1.6.0), repris une fois dans ordreShulker. */
		Boolean shulkerParContenu;
		/** Ordre des boîtes de Shulker entre elles. */
		OrdreShulker ordreShulker;
		/** Boîtes vides au début plutôt qu'à la fin. */
		boolean shulkerVidesDebut = false;
		/** Faux : le tri laisse les boîtes de Shulker à leur place. */
		boolean deplacerShulker = true;
		/** Jauge de remplissage sur l'icône des boîtes de Shulker. */
		boolean jaugeShulker = true;
		/** Cases de l'inventaire (0-8 barre d'action, 9-35 inventaire) que le tri et le dépôt ne touchent jamais. */
		java.util.List<Integer> casesVerrouillees = new java.util.ArrayList<>();
		/** Grille du contenu des Shulker au survol, à la place de la liste de texte du jeu. */
		boolean apercuShulker = true;
		/** Un objet d'une case verrouillée ne peut pas être jeté (Q, ou lâché hors de l'inventaire). */
		boolean antiJet = true;
		/** Une case verrouillée ne part pas non plus vers un coffre ou un menu par shift-clic ou touche 1-9. */
		boolean bloquerTransfert = false;
		/** Visibilité de la recherche dans un coffre : 0 discret, 1 marqué (défaut), 2 très visible. */
		int styleRecherche = 1;
	}

	/** Ordre des boîtes de Shulker. Dans tous les cas, les boîtes renommées passent devant. */
	public enum OrdreShulker {
		CONTENU("par contenu", "by contents"), COULEUR("par couleur", "by color"), NOM("par nom", "by name");

		private final String nomFr;
		private final String nomEn;

		OrdreShulker(String fr, String en) {
			this.nomFr = fr;
			this.nomEn = en;
		}

		public String nom() {
			return Langue.t(nomFr, nomEn);
		}
	}

	private TriConfig() {
	}

	public static boolean active() {
		return donnees.active;
	}

	public static void basculerActive() {
		donnees.active = !donnees.active;
		sauvegarder();
	}

	public static OrdreShulker ordreShulker() {
		return donnees.ordreShulker == null ? OrdreShulker.CONTENU : donnees.ordreShulker;
	}

	public static void ordreShulkerSuivant() {
		donnees.ordreShulker = OrdreShulker.values()[(ordreShulker().ordinal() + 1) % OrdreShulker.values().length];
		sauvegarder();
	}

	public static boolean shulkerVidesDebut() {
		return donnees.shulkerVidesDebut;
	}

	public static void basculerShulkerVidesDebut() {
		donnees.shulkerVidesDebut = !donnees.shulkerVidesDebut;
		sauvegarder();
	}

	public static boolean deplacerShulker() {
		return donnees.deplacerShulker;
	}

	public static void basculerDeplacerShulker() {
		donnees.deplacerShulker = !donnees.deplacerShulker;
		sauvegarder();
	}

	public static boolean jaugeShulker() {
		return donnees.jaugeShulker;
	}

	public static void basculerJaugeShulker() {
		donnees.jaugeShulker = !donnees.jaugeShulker;
		sauvegarder();
	}

	public static boolean apercuShulker() {
		return donnees.apercuShulker;
	}

	public static void basculerApercuShulker() {
		donnees.apercuShulker = !donnees.apercuShulker;
		sauvegarder();
	}

	public static boolean antiJet() {
		return donnees.antiJet;
	}

	public static void basculerAntiJet() {
		donnees.antiJet = !donnees.antiJet;
		sauvegarder();
	}

	public static boolean bloquerTransfert() {
		return donnees.bloquerTransfert;
	}

	public static void basculerBloquerTransfert() {
		donnees.bloquerTransfert = !donnees.bloquerTransfert;
		sauvegarder();
	}

	/** 0 discret, 1 marqué, 2 très visible. */
	public static int styleRecherche() {
		return Math.max(0, Math.min(2, donnees.styleRecherche));
	}

	public static void styleRechercheSuivant() {
		donnees.styleRecherche = (styleRecherche() + 1) % 3;
		sauvegarder();
	}

	public static String nomStyleRecherche() {
		return switch (styleRecherche()) {
			case 0 -> Langue.t("Discret", "Subtle");
			case 1 -> Langue.t("Marqué", "Marked");
			default -> Langue.t("Très visible", "Very visible");
		};
	}

	public static boolean verrouillee(int caseInventaire) {
		return donnees.casesVerrouillees != null && donnees.casesVerrouillees.contains(caseInventaire);
	}

	/** Verrouille ou déverrouille une case ; renvoie vrai si elle est maintenant verrouillée. */
	public static boolean basculerVerrou(int caseInventaire) {
		if (donnees.casesVerrouillees == null) {
			donnees.casesVerrouillees = new java.util.ArrayList<>();
		}
		boolean verrouillee = !donnees.casesVerrouillees.remove(Integer.valueOf(caseInventaire));
		if (verrouillee) {
			donnees.casesVerrouillees.add(caseInventaire);
			java.util.Collections.sort(donnees.casesVerrouillees);
		}
		sauvegarder();
		return verrouillee;
	}

	public static int ticksEntreClics() {
		return Math.max(1, Math.min(40, donnees.ticksEntreClics));
	}

	/** Vitesses proposées en jeu, de la plus prudente à la plus rapide (ticks entre deux clics). */
	private static final int[] VITESSES = {8, 5, 3, 2, 1};
	private static final String[] NOMS = {"Très lente", "Lente", "Normale", "Rapide", "Très rapide"};
	private static final String[] NOMS_EN = {"Very slow", "Slow", "Normal", "Fast", "Very fast"};

	public static String nomVitesse(int ticks) {
		for (int i = 0; i < VITESSES.length; i++) {
			if (VITESSES[i] == ticks) {
				return Langue.t(NOMS[i], NOMS_EN[i]);
			}
		}
		return ticks + " ticks";
	}

	/** Clics par seconde, par exemple « 6,7 ». */
	public static String clicsParSeconde(int ticks) {
		boolean francais = Langue.francais();
		return String.format(francais ? java.util.Locale.FRANCE : java.util.Locale.ROOT, "%.1f", 20.0 / Math.max(1, ticks))
				.replace(francais ? ",0" : ".0", "");
	}

	/** Vitesse suivante dans le cycle Très lente → … → Très rapide → Très lente. */
	public static int vitesseSuivante(int ticks) {
		for (int i = 0; i < VITESSES.length; i++) {
			if (VITESSES[i] < ticks) {
				return VITESSES[i];
			}
		}
		return VITESSES[0];
	}

	public static void definirTicksEntreClics(int ticks) {
		donnees.ticksEntreClics = Math.max(1, Math.min(40, ticks));
		sauvegarder();
	}

	public static void charger() {
		if (Files.exists(FICHIER)) {
			try (Reader lecteur = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) {
				Donnees lues = GSON.fromJson(lecteur, Donnees.class);
				if (lues != null) {
					donnees = lues;
					if (donnees.ordreShulker == null) {
						// 1.6.0 « par couleur » = Shulker rangées comme les autres objets, donc par couleur.
						donnees.ordreShulker = Boolean.FALSE.equals(donnees.shulkerParContenu)
								? OrdreShulker.COULEUR : OrdreShulker.CONTENU;
						donnees.shulkerParContenu = null;
						sauvegarder();
					}
					return;
				}
			} catch (Exception e) {
				RaccourcisClient.LOGGER.error("Impossible de lire {}, réglages du tri par défaut", FICHIER, e);
			}
		}
		sauvegarder();
	}

	public static void sauvegarder() {
		try {
			Files.createDirectories(FICHIER.getParent());
			try (Writer ecrivain = Files.newBufferedWriter(FICHIER, StandardCharsets.UTF_8)) {
				GSON.toJson(donnees, ecrivain);
			}
		} catch (Exception e) {
			RaccourcisClient.LOGGER.error("Impossible d'enregistrer {}", FICHIER, e);
		}
	}
}
