package fr.raccourcis;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Liste des raccourcis, enregistrée dans config/raccourcis-commandes/raccourcis.json. */
public final class RaccourcisConfig {
	public static final int MAXIMUM = 24;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path FICHIER = fr.raccourcis.Dossier.fichier("raccourcis", "raccourcis");

	private static List<Raccourci> raccourcis = new ArrayList<>();

	private RaccourcisConfig() {
	}

	/** Les commandes de départ (celles de votre liste). « Réinitialiser » revient à celles-ci. */
	public static List<Raccourci> parDefaut() {
		List<Raccourci> liste = new ArrayList<>();
		liste.add(new Raccourci(Langue.t("Établi", "Crafting Table"), "/craft", "minecraft:crafting_table", true));
		liste.add(new Raccourci(Langue.t("Enclume", "Anvil"), "/anvil", "minecraft:anvil", true));
		liste.add(new Raccourci(Langue.t("Tailleur de pierre", "Stonecutter"), "/stonecutter", "minecraft:stonecutter", true));
		liste.add(new Raccourci("Hiver", "/hiver", "minecraft:snow_block", true));
		liste.add(new Raccourci("GG!", "GG!", "minecraft:firework_rocket", true));
		liste.add(new Raccourci("Bienvenue!", "Bienvenue!", "minecraft:oak_sign", true));
		return liste;
	}

	public static List<Raccourci> liste() {
		return raccourcis;
	}

	public static void remplacer(List<Raccourci> nouvelle) {
		raccourcis = new ArrayList<>(nouvelle.subList(0, Math.min(nouvelle.size(), MAXIMUM)));
		sauvegarder();
	}

	public static void charger() {
		if (Files.exists(FICHIER)) {
			try (Reader lecteur = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) {
				List<Raccourci> lus = GSON.fromJson(lecteur, new TypeToken<List<Raccourci>>() { }.getType());
				if (lus != null) {
					lus.removeIf(r -> r == null);
					for (Raccourci r : lus) {
						if (r.nom == null) r.nom = "";
						if (r.commande == null) r.commande = "";
						if (r.icone == null) r.icone = "";
					}
					raccourcis = new ArrayList<>(lus.subList(0, Math.min(lus.size(), MAXIMUM)));
					return;
				}
			} catch (Exception e) {
				RaccourcisClient.LOGGER.error("Impossible de lire {}, retour aux raccourcis par défaut", FICHIER, e);
			}
		}
		raccourcis = parDefaut();
		sauvegarder();
	}

	public static void sauvegarder() {
		try {
			Files.createDirectories(FICHIER.getParent());
			try (Writer ecrivain = Files.newBufferedWriter(FICHIER, StandardCharsets.UTF_8)) {
				GSON.toJson(raccourcis, ecrivain);
			}
		} catch (IOException e) {
			RaccourcisClient.LOGGER.error("Impossible d'enregistrer {}", FICHIER, e);
		}
	}
}
