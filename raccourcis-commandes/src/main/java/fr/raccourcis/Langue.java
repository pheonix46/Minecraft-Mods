package fr.raccourcis;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Textes du mod : en français si le jeu est en français, sinon en anglais. */
public final class Langue {
	private Langue() {
	}

	public static boolean francais() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft == null || minecraft.options == null || minecraft.options.languageCode.startsWith("fr");
	}

	public static String t(String fr, String en) {
		return francais() ? fr : en;
	}

	public static Component c(String fr, String en) {
		return Component.literal(t(fr, en));
	}
}
