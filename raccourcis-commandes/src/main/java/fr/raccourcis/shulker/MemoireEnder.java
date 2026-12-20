package fr.raccourcis.shulker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import fr.raccourcis.RaccourcisClient;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Le contenu du coffre de l'Ender tel qu'il était à la dernière fermeture, par serveur (ou monde solo)
 * et par joueur, dans config/raccourcis-ender.json. Rien n'est demandé au serveur : c'est ce que vous avez vu.
 */
public final class MemoireEnder {
	public static final int CASES = 27;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("raccourcis-ender.json");

	public record Souvenir(long quand, NonNullList<ItemStack> cases) {
	}

	private static JsonObject brut = new JsonObject();
	private static final Map<String, Souvenir> lus = new HashMap<>();

	private MemoireEnder() {
	}

	public static void charger() {
		if (!Files.exists(FICHIER)) {
			return;
		}
		try (Reader lecteur = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) {
			JsonObject lu = GSON.fromJson(lecteur, JsonObject.class);
			if (lu != null) {
				brut = lu;
			}
		} catch (Exception e) {
			RaccourcisClient.LOGGER.error("Impossible de lire {}", FICHIER, e);
		}
	}

	/** Retient le contenu à la fermeture de cet écran (un coffre de l'Ender qu'on vient d'ouvrir). */
	public static void suivre(AbstractContainerScreen<?> ecran) {
		ScreenEvents.remove(ecran).register(s -> retenir(ecran));
	}

	private static void retenir(AbstractContainerScreen<?> ecran) {
		Minecraft minecraft = Minecraft.getInstance();
		String cle = cle();
		if (cle == null || minecraft.level == null) {
			return;
		}
		NonNullList<ItemStack> cases = NonNullList.withSize(CASES, ItemStack.EMPTY);
		int i = 0;
		for (Slot slot : ecran.getMenu().slots) {
			if (!(slot.container instanceof Inventory) && i < CASES) {
				cases.set(i++, slot.getItem().copy());
			}
		}
		RegistryOps<JsonElement> ops = minecraft.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
		JsonArray objets = new JsonArray();
		for (int n = 0; n < CASES; n++) {
			if (cases.get(n).isEmpty()) {
				continue;
			}
			int caseN = n;
			ItemStack.CODEC.encodeStart(ops, cases.get(n)).result().ifPresent(json -> {
				JsonObject entree = new JsonObject();
				entree.addProperty("case", caseN);
				entree.add("objet", json);
				objets.add(entree);
			});
		}
		long maintenant = System.currentTimeMillis();
		JsonObject souvenir = new JsonObject();
		souvenir.addProperty("quand", maintenant);
		souvenir.add("objets", objets);
		brut.add(cle, souvenir);
		lus.put(cle, new Souvenir(maintenant, cases));
		sauvegarder();
	}

	/** Ce qu'on a vu dans le coffre de l'Ender sur ce serveur, ou null si on ne l'a jamais ouvert ici. */
	public static Souvenir actuel() {
		Minecraft minecraft = Minecraft.getInstance();
		String cle = cle();
		if (cle == null || minecraft.level == null) {
			return null;
		}
		Souvenir deja = lus.get(cle);
		if (deja != null || !brut.has(cle)) {
			return deja;
		}
		try {
			JsonObject souvenir = brut.getAsJsonObject(cle);
			RegistryOps<JsonElement> ops = minecraft.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			NonNullList<ItemStack> cases = NonNullList.withSize(CASES, ItemStack.EMPTY);
			for (JsonElement element : souvenir.getAsJsonArray("objets")) {
				JsonObject entree = element.getAsJsonObject();
				int n = entree.get("case").getAsInt();
				if (n >= 0 && n < CASES) {
					ItemStack.CODEC.parse(ops, entree.get("objet")).result().ifPresent(pile -> cases.set(n, pile));
				}
			}
			Souvenir lu = new Souvenir(souvenir.get("quand").getAsLong(), cases);
			lus.put(cle, lu);
			return lu;
		} catch (RuntimeException e) {
			RaccourcisClient.LOGGER.warn("Souvenir du coffre de l'Ender illisible pour {}", cle, e);
			return null;
		}
	}

	/** « serveur:adresse|joueur » ou « solo:monde|joueur ». */
	private static String cle() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return null;
		}
		String lieu;
		if (minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null) {
			lieu = "solo:" + minecraft.getSingleplayerServer().getWorldData().getLevelName();
		} else if (minecraft.getCurrentServer() != null) {
			lieu = "serveur:" + minecraft.getCurrentServer().ip;
		} else {
			return null;
		}
		return lieu + "|" + minecraft.player.getUUID();
	}

	private static void sauvegarder() {
		try {
			Files.createDirectories(FICHIER.getParent());
			try (Writer ecrivain = Files.newBufferedWriter(FICHIER, StandardCharsets.UTF_8)) {
				GSON.toJson(brut, ecrivain);
			}
		} catch (Exception e) {
			RaccourcisClient.LOGGER.error("Impossible d'enregistrer {}", FICHIER, e);
		}
	}
}
