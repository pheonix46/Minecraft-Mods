package fr.raccourcis.tri;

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
 * Réglages du tri, dans config/raccourcis-tri.json.
 * ticksEntreClics : 3 par défaut (environ 7 clics par seconde). Plus grand = plus lent et plus sûr.
 */
public final class TriConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("raccourcis-tri.json");

	private static Donnees donnees = new Donnees();

	private static final class Donnees {
		boolean active = true;
		int ticksEntreClics = 3;
		/** Boîtes de Shulker regroupées par contenu (sinon : par couleur, comme les autres objets). */
		boolean shulkerParContenu = true;
		/** Grille du contenu des Shulker au survol, à la place de la liste de texte du jeu. */
		boolean apercuShulker = true;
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

	public static boolean shulkerParContenu() {
		return donnees.shulkerParContenu;
	}

	public static void basculerShulkerParContenu() {
		donnees.shulkerParContenu = !donnees.shulkerParContenu;
		sauvegarder();
	}

	public static boolean apercuShulker() {
		return donnees.apercuShulker;
	}

	public static void basculerApercuShulker() {
		donnees.apercuShulker = !donnees.apercuShulker;
		sauvegarder();
	}

	public static int ticksEntreClics() {
		return Math.max(1, Math.min(40, donnees.ticksEntreClics));
	}

	/** Vitesses proposées en jeu, de la plus prudente à la plus rapide (ticks entre deux clics). */
	private static final int[] VITESSES = {8, 5, 3, 2, 1};
	private static final String[] NOMS = {"Très lente", "Lente", "Normale", "Rapide", "Très rapide"};

	public static String nomVitesse(int ticks) {
		for (int i = 0; i < VITESSES.length; i++) {
			if (VITESSES[i] == ticks) {
				return NOMS[i];
			}
		}
		return ticks + " ticks";
	}

	/** Clics par seconde, par exemple « 6,7 ». */
	public static String clicsParSeconde(int ticks) {
		return String.format(java.util.Locale.FRANCE, "%.1f", 20.0 / Math.max(1, ticks)).replace(",0", "");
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
