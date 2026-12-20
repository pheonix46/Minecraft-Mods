package fr.raccourcis.chat;

import fr.raccourcis.Dossier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Enregistrement du chat dans config/raccourcis-commandes/logs/{serveur}/{aaaa-mm-jj}.txt (texte brut,
 * une ligne par message reçu). Désactivé par défaut. Le mod n'écrit que sur le disque : rien n'est envoyé.
 * Seuls les fichiers de ce dossier dont le nom est une date sont jamais supprimés.
 */
public final class JournalChat {
	private static final Pattern FICHIER_JOUR = Pattern.compile("\\d{4}-\\d{2}-\\d{2}\\.txt");
	private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");

	private JournalChat() {
	}

	public static Path dossier() {
		Path d = Dossier.racine().resolve("logs");
		try {
			Files.createDirectories(d);
		} catch (IOException ignored) {
		}
		return d;
	}

	/** Nom de dossier sûr pour le serveur actuel ; « solo » hors serveur. */
	private static String serveur() {
		ServerData serveur = Minecraft.getInstance().getCurrentServer();
		if (serveur == null || serveur.ip == null || serveur.ip.isBlank()) {
			return "solo";
		}
		String nom = serveur.ip.toLowerCase().replaceAll("[^a-z0-9._-]", "_");
		return nom.isEmpty() || nom.startsWith(".") ? "serveur" : nom;
	}

	/** Message privé du jeu (/msg, /tell, /w) : clés de traduction d'origine. */
	private static boolean estPrive(Component message) {
		return message.getContents() instanceof TranslatableContents t && t.getKey().startsWith("commands.message.display.");
	}

	/** Appelé pour chaque message reçu, avant toute modification (sans heure ni « (x2) »). */
	public static void enregistrer(Component message) {
		if (!ChatConfig.enregistrer() || (!ChatConfig.prives() && estPrive(message))) {
			return;
		}
		String texte = message.getString().replace('\r', ' ').replace('\n', ' ').strip();
		if (texte.isEmpty()) {
			return;
		}
		try {
			Path dossierServeur = dossier().resolve(serveur());
			Files.createDirectories(dossierServeur);
			LocalDateTime maintenant = LocalDateTime.now();
			Path fichier = dossierServeur.resolve(maintenant.toLocalDate() + ".txt");
			String ligne = "[" + maintenant.format(HEURE) + "] " + texte + System.lineSeparator();
			Files.writeString(fichier, ligne, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (Exception ignored) {
		}
	}

	/** Au lancement : supprime les fichiers trop vieux, puis les plus anciens si le dossier dépasse la taille réglée. */
	public static void purger() {
		Path racine = dossier();
		List<Path> fichiers = lister(racine);
		int jours = ChatConfig.conservationJours();
		if (jours > 0) {
			LocalDate limite = LocalDate.now().minusDays(jours);
			for (Path f : new ArrayList<>(fichiers)) {
				try {
					LocalDate jour = LocalDate.parse(f.getFileName().toString().replace(".txt", ""));
					if (jour.isBefore(limite)) {
						Files.deleteIfExists(f);
						fichiers.remove(f);
					}
				} catch (Exception ignored) {
				}
			}
		}
		long maxOctets = ChatConfig.tailleMaxMo() * 1024L * 1024L;
		fichiers.sort(Comparator.comparing(p -> p.getFileName().toString()));
		long total = 0;
		for (Path f : fichiers) {
			total += taille(f);
		}
		for (Path f : fichiers) {
			if (total <= maxOctets) {
				break;
			}
			try {
				long t = taille(f);
				Files.deleteIfExists(f);
				total -= t;
			} catch (Exception ignored) {
			}
		}
		supprimerDossiersVides(racine);
	}

	/** Bouton « Vider les logs » : supprime uniquement les fichiers datés du dossier des logs. */
	public static int vider() {
		Path racine = dossier();
		int n = 0;
		for (Path f : lister(racine)) {
			try {
				if (Files.deleteIfExists(f)) {
					n++;
				}
			} catch (Exception ignored) {
			}
		}
		supprimerDossiersVides(racine);
		return n;
	}

	public static long tailleTotale() {
		long total = 0;
		for (Path f : lister(dossier())) {
			total += taille(f);
		}
		return total;
	}

	private static long taille(Path f) {
		try {
			return Files.size(f);
		} catch (IOException e) {
			return 0;
		}
	}

	private static List<Path> lister(Path racine) {
		try (Stream<Path> s = Files.walk(racine, 2)) {
			return s.filter(Files::isRegularFile).filter(p -> FICHIER_JOUR.matcher(p.getFileName().toString()).matches())
					.collect(java.util.stream.Collectors.toCollection(ArrayList::new));
		} catch (Exception e) {
			return new ArrayList<>();
		}
	}

	private static void supprimerDossiersVides(Path racine) {
		try (Stream<Path> s = Files.list(racine)) {
			for (Path d : s.filter(Files::isDirectory).toList()) {
				try (Stream<Path> contenu = Files.list(d)) {
					if (contenu.findAny().isEmpty()) {
						Files.deleteIfExists(d);
					}
				} catch (Exception ignored) {
				}
			}
		} catch (Exception ignored) {
		}
	}

	/** Ouvre le dossier des logs dans l'explorateur de fichiers. */
	public static void ouvrirDossier() {
		Path d = dossier();
		try {
			if (java.awt.Desktop.isDesktopSupported()) {
				java.awt.Desktop.getDesktop().open(d.toFile());
				return;
			}
		} catch (Throwable ignored) {
		}
		try {
			if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
				new ProcessBuilder("explorer.exe", d.toString()).start();
			}
		} catch (Exception ignored) {
		}
	}
}
