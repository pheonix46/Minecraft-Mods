package fr.raccourcis.gui;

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

/** Apparence de la barre de l'inventaire, dans config/raccourcis-commandes/barre.json. */
public final class BarreConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = fr.raccourcis.Dossier.fichier("barre", "raccourcis-barre");

	public enum Opacite {
		INVISIBLE("Invisible", "Invisible", 0x00), LEGERE("Légère", "Light", 0x60), MOYENNE("Moyenne", "Medium", 0xA0),
		FORTE("Forte", "Strong", 0xD8), OPAQUE("Opaque", "Opaque", 0xFF);

		private final String nomFr;
		private final String nomEn;
		public final int alpha;

		Opacite(String fr, String en, int alpha) {
			this.nomFr = fr;
			this.nomEn = en;
			this.alpha = alpha;
		}

		public String nom() {
			return Langue.t(nomFr, nomEn);
		}
	}

	/** Nombre maximum de boutons par ligne ; 0 = automatique. */
	public static final int[] PAR_LIGNE = {0, 6, 8, 10, 12, 16};

	private static final class Donnees {
		Opacite opacite = Opacite.FORTE;
		int parLigne = 0;
		boolean retour = true;
		/** Avec « retour » : le bouton est aussi dans tous les menus, pas seulement après un raccourci. */
		boolean retourPartout = false;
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

	/** Le bouton « ← Inventaire » apparaît dans tous les menus de conteneur, pas seulement après un raccourci. */
	public static boolean retourPartout() {
		return donnees.retour && donnees.retourPartout;
	}

	/** 0 = jamais, 1 = après un raccourci, 2 = partout. */
	public static int modeRetour() {
		return !donnees.retour ? 0 : donnees.retourPartout ? 2 : 1;
	}

	public static void modeRetourSuivant() {
		int suivant = (modeRetour() + 1) % 3;
		donnees.retour = suivant > 0;
		donnees.retourPartout = suivant == 2;
		sauvegarder();
	}

	public static String nomModeRetour() {
		return switch (modeRetour()) {
			case 0 -> fr.raccourcis.Langue.t("Jamais", "Never");
			case 1 -> fr.raccourcis.Langue.t("Après un raccourci", "After a shortcut");
			default -> fr.raccourcis.Langue.t("Partout", "Everywhere");
		};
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
