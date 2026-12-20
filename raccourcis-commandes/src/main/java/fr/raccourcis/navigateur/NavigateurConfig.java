package fr.raccourcis.navigateur;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Réglages du navigateur, dans config/raccourcis-navigateur.json. Au premier lancement, les favoris de
 * l'ancien mod test (config/navigateur.json) sont repris.
 */
public final class NavigateurConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("raccourcis-navigateur.json");
	private static final Path ANCIEN = FabricLoader.getInstance().getConfigDir().resolve("navigateur.json");

	/** Zooms proposés par le bouton des réglages ; 0 = automatique. */
	public static final double[] ZOOMS = {0, 1.0, 1.25, 1.5, 1.75, 2.0};

	public static final class Favori {
		public String nom;
		public String adresse;

		Favori(String nom, String adresse) {
			this.nom = nom;
			this.adresse = adresse;
		}
	}

	private static final class Donnees {
		boolean active = true;
		/** Bouton « Ouvrir dans le jeu » dans la fenêtre de confirmation des liens. */
		boolean boutonLiens = true;
		/** Zoom des pages (1 = 100 %) ; 0 = automatique, selon la taille de l'interface. */
		double zoom = 0;
		String derniereAdresse = "";
		List<Favori> favoris = new ArrayList<>(List.of(new Favori("Minecraft Wiki", "https://minecraft.wiki/")));
	}

	private static Donnees donnees = new Donnees();

	private NavigateurConfig() {
	}

	public static boolean active() {
		return donnees.active;
	}

	public static void basculerActive() {
		donnees.active = !donnees.active;
		sauvegarder();
	}

	public static boolean boutonLiens() {
		return donnees.boutonLiens;
	}

	public static void basculerBoutonLiens() {
		donnees.boutonLiens = !donnees.boutonLiens;
		sauvegarder();
	}

	/** Zoom réglé à la main, ou 0 pour automatique. */
	public static double zoomManuel() {
		return donnees.zoom;
	}

	public static void definirZoom(double zoom) {
		donnees.zoom = zoom <= 0 ? 0 : Math.max(0.5, Math.min(3.0, Math.round(zoom * 100) / 100.0));
		sauvegarder();
	}

	public static void zoomSuivant() {
		int i = 0;
		while (i < ZOOMS.length && Math.abs(ZOOMS[i] - donnees.zoom) > 0.001) {
			i++;
		}
		definirZoom(ZOOMS[(i + 1) % ZOOMS.length]);
	}

	public static List<Favori> favoris() {
		return donnees.favoris;
	}

	/** La page à ouvrir : la dernière consultée, sinon le premier favori. */
	public static String pageDeDepart() {
		if (donnees.derniereAdresse != null && !donnees.derniereAdresse.isBlank()) {
			return donnees.derniereAdresse;
		}
		return donnees.favoris.isEmpty() ? "https://minecraft.wiki/" : donnees.favoris.get(0).adresse;
	}

	public static void retenir(String adresse) {
		if (adresse != null && !adresse.isBlank() && !adresse.equals(donnees.derniereAdresse)) {
			donnees.derniereAdresse = adresse;
			sauvegarder();
		}
	}

	public static boolean estFavori(String adresse) {
		return donnees.favoris.stream().anyMatch(f -> f.adresse.equals(adresse));
	}

	/** Ajoute la page aux favoris, ou l'enlève si elle y est déjà. Renvoie true si elle est maintenant en favori. */
	public static boolean basculerFavori(String adresse) {
		if (adresse == null || adresse.isBlank()) {
			return false;
		}
		if (donnees.favoris.removeIf(f -> f.adresse.equals(adresse))) {
			sauvegarder();
			return false;
		}
		donnees.favoris.add(new Favori(nomCourt(adresse), adresse));
		sauvegarder();
		return true;
	}

	public static void retirerFavori(int index) {
		if (index >= 0 && index < donnees.favoris.size()) {
			donnees.favoris.remove(index);
			sauvegarder();
		}
	}

	/** « minecraft.wiki » pour « https://minecraft.wiki/w/Creeper ». */
	public static String nomCourt(String adresse) {
		try {
			String hote = URI.create(adresse).getHost();
			if (hote != null) {
				return hote.startsWith("www.") ? hote.substring(4) : hote;
			}
		} catch (IllegalArgumentException ignored) {
		}
		return adresse;
	}

	public static void charger() {
		Path source = Files.exists(FICHIER) ? FICHIER : Files.exists(ANCIEN) ? ANCIEN : null;
		if (source == null) {
			sauvegarder();
			return;
		}
		try (Reader lecteur = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
			Donnees lues = GSON.fromJson(lecteur, Donnees.class);
			if (lues != null) {
				if (lues.favoris == null) {
					lues.favoris = new ArrayList<>();
				}
				lues.favoris.removeIf(f -> f == null || f.adresse == null || f.adresse.isBlank());
				lues.favoris.forEach(f -> {
					if (f.nom == null || f.nom.isBlank()) {
						f.nom = nomCourt(f.adresse);
					}
				});
				donnees = lues;
			}
		} catch (Exception e) {
			donnees = new Donnees();
		}
		if (source == ANCIEN) {
			sauvegarder();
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
