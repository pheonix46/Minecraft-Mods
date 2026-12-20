package fr.raccourcis.navigateur;

import net.minecraft.client.Minecraft;

/**
 * Seule porte vers l'écran du navigateur : cette classe (et donc les classes de MCEF Modern) n'est
 * chargée par Java qu'au premier appel, c'est-à-dire seulement quand MCEF Modern est installée.
 */
final class Ouvreur {
	private Ouvreur() {
	}

	static void ouvrir(String adresse) {
		Minecraft.getInstance().gui.setScreen(new EcranNavigateur(adresse));
	}
}
