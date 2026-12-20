package fr.pheonix46.raccourcis.tri;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fr.pheonix46.raccourcis.RaccourcisClient;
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
	}

	private TriConfig() {
	}

	public static boolean active() {
		return donnees.active;
	}

	public static int ticksEntreClics() {
		return Math.max(1, Math.min(40, donnees.ticksEntreClics));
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
