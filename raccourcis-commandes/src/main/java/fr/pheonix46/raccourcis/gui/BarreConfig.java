package fr.pheonix46.raccourcis.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fr.pheonix46.raccourcis.RaccourcisClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Apparence de la barre de l'inventaire, dans config/raccourcis-barre.json. */
public final class BarreConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("raccourcis-barre.json");

	public enum Opacite {
		INVISIBLE("Invisible", 0x00), LEGERE("Légère", 0x60), MOYENNE("Moyenne", 0xA0), FORTE("Forte", 0xD8), OPAQUE("Opaque", 0xFF);

		public final String nom;
		public final int alpha;

		Opacite(String nom, int alpha) {
			this.nom = nom;
			this.alpha = alpha;
		}
	}

	/** Nombre maximum de boutons par ligne ; 0 = automatique. */
	public static final int[] PAR_LIGNE = {0, 6, 8, 10, 12, 16};

	private static final class Donnees {
		Opacite opacite = Opacite.FORTE;
		int parLigne = 0;
		boolean retour = true;
	}

	private static Donnees donnees = new Donnees();

	private BarreConfig() {
	}

	public static Opacite opacite() {
		return donnees.opacite == null ? Opacite.FORTE : donnees.opacite;
	}

	public static void opaciteSuivante() {
		donnees.opacite = Opacite.values()[(opacite().ordinal() + 1) % Opacite.values().length];
		sauvegarder();
	}

	public static int parLigne() {
		return donnees.parLigne;
	}

	/** Maximum réellement utilisé : « Auto » = 12. */
	public static int maxParLigne() {
		return donnees.parLigne <= 0 ? 12 : Math.max(4, Math.min(24, donnees.parLigne));
	}

	public static String nomParLigne() {
		return donnees.parLigne <= 0 ? "Auto" : String.valueOf(donnees.parLigne);
	}

	public static void parLigneSuivant() {
		int i = 0;
		while (i < PAR_LIGNE.length && PAR_LIGNE[i] != donnees.parLigne) {
			i++;
		}
		donnees.parLigne = PAR_LIGNE[(i + 1) % PAR_LIGNE.length];
		sauvegarder();
	}

	public static boolean retour() {
		return donnees.retour;
	}

	public static void basculerRetour() {
		donnees.retour = !donnees.retour;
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
				RaccourcisClient.LOGGER.error("Impossible de lire {}, barre par défaut", FICHIER, e);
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
