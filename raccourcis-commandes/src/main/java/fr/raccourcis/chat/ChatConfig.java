package fr.raccourcis.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Réglages du chat amélioré, dans config/raccourcis-commandes/chat.json. */
public final class ChatConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = fr.raccourcis.Dossier.fichier("chat", "raccourcis-chat");
	/** Nombres de lignes proposés pour l'historique (le jeu en garde 100). */
	public static final int[] HISTORIQUES = {100, 300, 500, 1000};

	private static final class Donnees {
		/** L'heure de réception devant chaque message : [14:32]. */
		boolean heure = true;
		/** Un message identique au précédent remplace celui-ci, avec « (x2) », « (x3) »… */
		boolean regrouper = true;
		/** Nombre de lignes gardées dans le chat. */
		int historique = 500;
		/** Ctrl + clic sur une ligne du chat la copie dans le presse-papier. */
		boolean copier = true;
		/** Enregistrer le chat dans des fichiers texte (désactivé par défaut). */
		boolean enregistrer = false;
		/** Inclure les messages privés (/msg) dans les fichiers. */
		boolean prives = false;
		/** Jours de conservation des fichiers ; 0 = toujours. */
		int conservationJours = 30;
		/** Taille maximale du dossier des logs, en Mo. */
		int tailleMaxMo = 50;
	}

	private static Donnees donnees = new Donnees();

	private ChatConfig() {
	}

	public static boolean heure() {
		return donnees.heure;
	}

	public static void basculerHeure() {
		donnees.heure = !donnees.heure;
		sauvegarder();
	}

	public static boolean regrouper() {
		return donnees.regrouper;
	}

	public static void basculerRegrouper() {
		donnees.regrouper = !donnees.regrouper;
		sauvegarder();
	}

	public static int historique() {
		return donnees.historique;
	}

	public static void historiqueSuivant() {
		int i = 0;
		while (i < HISTORIQUES.length && HISTORIQUES[i] != donnees.historique) {
			i++;
		}
		donnees.historique = HISTORIQUES[(i + 1) % HISTORIQUES.length];
		sauvegarder();
	}

	public static boolean copier() {
		return donnees.copier;
	}

	public static void basculerCopier() {
		donnees.copier = !donnees.copier;
		sauvegarder();
	}

	/** Durées de conservation proposées, en jours (0 = toujours). */
	public static final int[] CONSERVATIONS = {7, 30, 90, 0};
	public static final int[] TAILLES_MO = {10, 50, 200};

	public static boolean enregistrer() {
		return donnees.enregistrer;
	}

	public static void basculerEnregistrer() {
		donnees.enregistrer = !donnees.enregistrer;
		sauvegarder();
	}

	public static boolean prives() {
		return donnees.prives;
	}

	public static void basculerPrives() {
		donnees.prives = !donnees.prives;
		sauvegarder();
	}

	public static int conservationJours() {
		return donnees.conservationJours;
	}

	public static void conservationSuivante() {
		int i = 0;
		while (i < CONSERVATIONS.length && CONSERVATIONS[i] != donnees.conservationJours) {
			i++;
		}
		donnees.conservationJours = CONSERVATIONS[(i + 1) % CONSERVATIONS.length];
		sauvegarder();
	}

	public static int tailleMaxMo() {
		return donnees.tailleMaxMo;
	}

	public static void tailleSuivante() {
		int i = 0;
		while (i < TAILLES_MO.length && TAILLES_MO[i] != donnees.tailleMaxMo) {
			i++;
		}
		donnees.tailleMaxMo = TAILLES_MO[(i + 1) % TAILLES_MO.length];
		sauvegarder();
	}

	public static void charger() {
		if (!Files.exists(FICHIER)) {
			sauvegarder();
			return;
		}
		try (Reader lecteur = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) {
			Donnees lues = GSON.fromJson(lecteur, Donnees.class);
			if (lues != null) {
				lues.historique = Math.max(100, Math.min(1000, lues.historique));
				lues.tailleMaxMo = Math.max(1, Math.min(2000, lues.tailleMaxMo));
				lues.conservationJours = Math.max(0, lues.conservationJours);
				donnees = lues;
			}
		} catch (Exception e) {
			donnees = new Donnees();
		}
	}

	private static void sauvegarder() {
		try {
			Files.createDirectories(FICHIER.getParent());
			try (Writer ecrivain = Files.newBufferedWriter(FICHIER, StandardCharsets.UTF_8)) {
				GSON.toJson(donnees, ecrivain);
			}
		} catch (Exception ignored) {
		}
	}
}
