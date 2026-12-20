package fr.raccourcis.entites;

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
import java.util.HashMap;
import java.util.Map;

/**
 * Réglages du compteur d'entités, dans config/raccourcis-entites.json.
 * Chaque réglage est un choix parmi quelques valeurs : pas de nombres à taper.
 */
public final class EntitesConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("raccourcis-entites.json");

	public enum Coin {
		HAUT_GAUCHE("Haut gauche"), HAUT_DROITE("Haut droite"), BAS_GAUCHE("Bas gauche"), BAS_DROITE("Bas droite");

		public final String nom;

		Coin(String nom) {
			this.nom = nom;
		}
	}

	/** Pour une entité : « Auto » (affichée si présente), « Toujours » (épinglée en haut) ou « Jamais ». */
	public enum Regle {
		AUTO("Auto", "Auto"), TOUJOURS("Toujours", "Always"), JAMAIS("Jamais", "Never");

		private final String nomFr;
		private final String nomEn;

		Regle(String fr, String en) {
			this.nomFr = fr;
			this.nomEn = en;
		}

		public String nom() {
			return Langue.t(nomFr, nomEn);
		}
	}

	public static final int[] PORTEES = {16, 32, 64, 128, 0};
	public static final int[] LIGNES = {5, 8, 12, 20, 0};
	public static final float[] TAILLES = {0.75f, 1.0f, 1.25f};
	private static final String[] NOMS_TAILLES = {"Petite", "Normale", "Grande"};
	private static final String[] NOMS_TAILLES_EN = {"Small", "Normal", "Large"};

	private static final class Donnees {
		boolean affiche = true;
		/** Ancien réglage (versions 1.3 à 1.5) : sert seulement à reprendre la position si x et y sont absents. */
		Coin coin = Coin.HAUT_GAUCHE;
		/**
		 * Position libre, en fraction de la place disponible : 0 = bord gauche (ou haut), 1 = bord droit (ou bas).
		 * Ainsi le panneau reste au même endroit si la fenêtre change de taille.
		 */
		Float x;
		Float y;
		/** Rayon en blocs autour du joueur ; 0 = tout ce qui est chargé. */
		int portee = 0;
		/** Faux : seulement les créatures (mobs, animaux, joueurs). Vrai : aussi objets au sol, chariots, flèches… */
		boolean tout = false;
		int lignesMax = 12;
		float taille = 1.0f;
		/** Identifiant d'entité → TOUJOURS ou JAMAIS (absent = AUTO). */
		Map<String, Regle> regles = new HashMap<>();
	}

	private static Donnees donnees = new Donnees();

	private EntitesConfig() {
	}

	public static boolean affiche() {
		return donnees.affiche;
	}

	public static void basculerAffichage() {
		donnees.affiche = !donnees.affiche;
		sauvegarder();
	}

	private static Coin coin() {
		return donnees.coin == null ? Coin.HAUT_GAUCHE : donnees.coin;
	}

	public static float x() {
		if (donnees.x == null) {
			return coin() == Coin.HAUT_DROITE || coin() == Coin.BAS_DROITE ? 1f : 0f;
		}
		return Math.max(0f, Math.min(1f, donnees.x));
	}

	public static float y() {
		if (donnees.y == null) {
			return coin() == Coin.BAS_GAUCHE || coin() == Coin.BAS_DROITE ? 1f : 0f;
		}
		return Math.max(0f, Math.min(1f, donnees.y));
	}

	public static void definirPosition(float x, float y) {
		donnees.x = Math.max(0f, Math.min(1f, x));
		donnees.y = Math.max(0f, Math.min(1f, y));
	}

	/** Position et taille de départ : en haut à gauche, taille normale. */
	public static void positionParDefaut() {
		donnees.x = 0f;
		donnees.y = 0f;
		donnees.taille = 1.0f;
		sauvegarder();
	}

	/** Nom court de la position, pour le bouton des réglages. */
	public static String nomPosition() {
		float x = x();
		float y = y();
		boolean milieuV = y >= 0.2f && y <= 0.8f;
		boolean milieuH = x >= 0.2f && x <= 0.8f;
		if (milieuV && milieuH) {
			return Langue.t("Centre", "Center");
		}
		String v = y < 0.2f ? Langue.t("haut", "top") : y > 0.8f ? Langue.t("bas", "bottom")
				: Langue.t("milieu", "middle");
		String h = x < 0.2f ? Langue.t("gauche", "left") : x > 0.8f ? Langue.t("droite", "right")
				: Langue.t("centre", "center");
		return Character.toUpperCase(v.charAt(0)) + v.substring(1) + " " + h;
	}

	public static int portee() {
		return Math.max(0, donnees.portee);
	}

	public static String nomPortee() {
		return portee() == 0 ? Langue.t("Tout le chargé", "All loaded") : portee() + Langue.t(" blocs", " blocks");
	}

	public static void porteeSuivante() {
		donnees.portee = suivant(PORTEES, portee());
		sauvegarder();
	}

	public static boolean tout() {
		return donnees.tout;
	}

	public static void basculerTout() {
		donnees.tout = !donnees.tout;
		sauvegarder();
	}

	public static int lignesMax() {
		return Math.max(0, donnees.lignesMax);
	}

	public static String nomLignes() {
		return lignesMax() == 0 ? Langue.t("Toutes", "All") : String.valueOf(lignesMax());
	}

	public static void lignesSuivantes() {
		donnees.lignesMax = suivant(LIGNES, lignesMax());
		sauvegarder();
	}

	public static float taille() {
		return Math.max(0.5f, Math.min(2f, donnees.taille));
	}

	public static String nomTaille() {
		for (int i = 0; i < TAILLES.length; i++) {
			if (Math.abs(TAILLES[i] - taille()) < 0.01f) {
				return Langue.t(NOMS_TAILLES[i], NOMS_TAILLES_EN[i]);
			}
		}
		return Math.round(taille() * 100) + " %";
	}

	public static void definirTaille(float taille) {
		donnees.taille = Math.round(Math.max(0.5f, Math.min(2f, taille)) * 20f) / 20f;
	}

	public static void tailleSuivante() {
		int i = 0;
		while (i < TAILLES.length && Math.abs(TAILLES[i] - taille()) >= 0.01f) {
			i++;
		}
		donnees.taille = TAILLES[(i + 1) % TAILLES.length];
		sauvegarder();
	}

	public static Regle regle(String id) {
		Regle r = donnees.regles == null ? null : donnees.regles.get(id);
		return r == null ? Regle.AUTO : r;
	}

	public static void definirRegle(String id, Regle regle) {
		if (donnees.regles == null) {
			donnees.regles = new HashMap<>();
		}
		if (regle == Regle.AUTO) {
			donnees.regles.remove(id);
		} else {
			donnees.regles.put(id, regle);
		}
		sauvegarder();
	}

	public static int nombreRegles() {
		return donnees.regles == null ? 0 : donnees.regles.size();
	}

	public static void effacerRegles() {
		if (donnees.regles != null) {
			donnees.regles.clear();
		}
		sauvegarder();
	}

	private static int suivant(int[] valeurs, int actuel) {
		for (int i = 0; i < valeurs.length; i++) {
			if (valeurs[i] == actuel) {
				return valeurs[(i + 1) % valeurs.length];
			}
		}
		return valeurs[0];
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
				RaccourcisClient.LOGGER.error("Impossible de lire {}, compteur d'entités par défaut", FICHIER, e);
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
