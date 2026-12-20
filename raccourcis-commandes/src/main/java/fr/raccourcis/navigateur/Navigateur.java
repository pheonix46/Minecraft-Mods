package fr.raccourcis.navigateur;

import com.mojang.blaze3d.platform.InputConstants;
import fr.raccourcis.Langue;
import fr.raccourcis.entites.CompteurEntites;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Le navigateur intégré (Chromium, grâce au mod MCEF Modern). MCEF Modern est facultative : sans elle,
 * cette classe ne touche jamais aux classes du navigateur, et le reste du mod fonctionne normalement.
 */
public final class Navigateur {
	private static KeyMapping touche;

	private Navigateur() {
	}

	public static boolean mcefInstallee() {
		return FabricLoader.getInstance().isModLoaded("mcef-modern");
	}

	/** Le navigateur peut s'ouvrir : MCEF Modern est là et la fonction est activée. */
	public static boolean disponible() {
		return mcefInstallee() && NavigateurConfig.active();
	}

	public static boolean estAdresseWeb(String texte) {
		String t = texte.trim().toLowerCase(Locale.ROOT);
		return (t.startsWith("https://") || t.startsWith("http://")) && !t.contains(" ");
	}

	public static void enregistrer() {
		NavigateurConfig.charger();
		touche = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.raccourcis.navigateur",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_N, CompteurEntites.categorie()));
		ClientTickEvents.END_CLIENT_TICK.register(Navigateur::tick);
	}

	private static void tick(Minecraft minecraft) {
		while (touche.consumeClick()) {
			if (minecraft.gui.screen() != null) {
				continue;
			}
			if (disponible()) {
				Ouvreur.ouvrir(null);
			} else if (minecraft.player != null) {
				minecraft.player.sendOverlayMessage(Component.literal(!mcefInstallee()
						? Langue.t("Navigateur : installez le mod MCEF Modern pour l'utiliser.",
								"Browser: install the MCEF Modern mod to use it.")
						: Langue.t("Navigateur désactivé (réglages du mod, onglet Navigateur).",
								"Browser disabled (mod settings, Browser tab).")));
			}
		}
	}

	/** Ouvre l'adresse dans le navigateur du jeu. Renvoie false s'il n'est pas disponible. */
	public static boolean ouvrir(String adresse) {
		if (!disponible()) {
			return false;
		}
		Ouvreur.ouvrir(adresse);
		return true;
	}
}
