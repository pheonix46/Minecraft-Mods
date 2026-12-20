package fr.raccourcis;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/**
 * Dossier de configuration du mod : config/raccourcis-commandes/. Un fichier par fonction.
 * Les anciens fichiers config/raccourcis-*.json sont déplacés au premier accès : copie, vérification que la
 * copie est identique et lisible, puis seulement suppression de l'ancien. En cas d'échec, l'ancien reste en place.
 */
public final class Dossier {
	private static final Path CONFIG = FabricLoader.getInstance().getConfigDir();
	private static final Path RACINE = CONFIG.resolve("raccourcis-commandes");

	private Dossier() {
	}

	/** Le dossier du mod (créé au besoin). */
	public static Path racine() {
		try {
			Files.createDirectories(RACINE);
		} catch (Exception ignored) {
		}
		return RACINE;
	}

	/**
	 * Fichier config/raccourcis-commandes/{nom}.json, après migration éventuelle de l'ancien fichier
	 * config/{ancien}.json.
	 */
	public static Path fichier(String nom, String ancien) {
		Path nouveau = racine().resolve(nom + ".json");
		Path vieux = CONFIG.resolve(ancien + ".json");
		if (!Files.exists(nouveau) && Files.isRegularFile(vieux)) {
			migrer(vieux, nouveau);
		}
		return nouveau;
	}

	private static void migrer(Path vieux, Path nouveau) {
		Path temporaire = nouveau.resolveSibling(nouveau.getFileName() + ".migration");
		try {
			Files.copy(vieux, temporaire, StandardCopyOption.REPLACE_EXISTING);
			boolean identique = Arrays.equals(Files.readAllBytes(vieux), Files.readAllBytes(temporaire));
			boolean lisible;
			try (Reader lecteur = Files.newBufferedReader(temporaire, StandardCharsets.UTF_8)) {
				lisible = JsonParser.parseReader(lecteur) != null;
			} catch (Exception e) {
				lisible = false;
			}
			if (!identique || !lisible) {
				Files.deleteIfExists(temporaire);
				return;
			}
			Files.move(temporaire, nouveau, StandardCopyOption.ATOMIC_MOVE);
			Files.deleteIfExists(vieux);
		} catch (Exception e) {
			try {
				Files.deleteIfExists(temporaire);
			} catch (Exception ignored) {
			}
		}
	}
}
