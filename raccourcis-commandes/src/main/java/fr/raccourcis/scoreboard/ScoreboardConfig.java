package fr.raccourcis.scoreboard;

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

/** Réglages du scoreboard, dans config/raccourcis-scoreboard.json. */
public final class ScoreboardConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("raccourcis-scoreboard.json");

	public enum Style {
		MODERNE("Moderne", "Modern"), ORIGINE("D'origine", "Vanilla"), MASQUE("Masqué", "Hidden");

		private final String nomFr;
		private final String nomEn;

		Style(String fr, String en) {
			this.nomFr = fr;
			this.nomEn = en;
		}

		public String nom() {
			return Langue.t(nomFr, nomEn);
		}
	}

	public enum Fond {
		LEGER("Léger", "Light", 0x70), MOYEN("Moyen", "Medium", 0xB0), FORT("Fort", "Strong", 0xE0);

		private final String nomFr;
		private final String nomEn;
		public final int alpha;

		public String nom() {
			return Langue.t(nomFr, nomEn);
		}

		Fond(String fr, String en, int alpha) {
			this.nomFr = fr;
			this.nomEn = en;
			this.alpha = alpha;
		}
	}

	public static final float TAILLE_MIN = 0.5f;
	public static final float TAILLE_MAX = 2.0f;

	private static final class Donnees {
		Style style = Style.MODERNE;
		Fond fond = Fond.MOYEN;
		boolean nombres = true;
		float taille = 1.0f;
		/**
		 * Position libre, en fraction de la place disponible : 0 = bord gauche (ou haut),
		 * 1 = bord droit (ou bas). Ainsi le tableau reste au même endroit si la fenêtre change de taille.
		 */
		float x = 1.0f;
		float y = 0.5f;
	}

	private static Donnees donnees = new Donnees();

	private ScoreboardConfig() {
	}

	public static Style style() {
		return donnees.style == null ? Style.MODERNE : donnees.style;
	}

	public static void styleSuivant() {
		donnees.style = Style.values()[(style().ordinal() + 1) % Style.values().length];
		sauvegarder();
	}

	public static Fond fond() {
		return donnees.fond == null ? Fond.MOYEN : donnees.fond;
	}

	public static void fondSuivant() {
		donnees.fond = Fond.values()[(fond().ordinal() + 1) % Fond.values().length];
		sauvegarder();
	}

	public static boolean nombres() {
		return donnees.nombres;
	}

	public static void basculerNombres() {
		donnees.nombres = !donnees.nombres;
		sauvegarder();
	}

	public static float taille() {
		return Math.max(TAILLE_MIN, Math.min(TAILLE_MAX, donnees.taille));
	}

	public static void definirTaille(float taille) {
		donnees.taille = Math.round(Math.max(TAILLE_MIN, Math.min(TAILLE_MAX, taille)) * 20f) / 20f;
	}

	public static float x() {
		return Math.max(0f, Math.min(1f, donnees.x));
	}

	public static float y() {
		return Math.max(0f, Math.min(1f, donnees.y));
	}

	public static void definirPosition(float x, float y) {
		donnees.x = Math.max(0f, Math.min(1f, x));
		donnees.y = Math.max(0f, Math.min(1f, y));
	}

	/** Position et taille d'origine : à droite, au milieu, comme le scoreboard du jeu. */
	public static void positionParDefaut() {
		donnees.x = 1.0f;
		donnees.y = 0.5f;
		donnees.taille = 1.0f;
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
				RaccourcisClient.LOGGER.error("Impossible de lire {}, scoreboard par défaut", FICHIER, e);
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
