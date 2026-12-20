package fr.pheonix46.raccourcis;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import fr.pheonix46.raccourcis.gui.EcranModerne;

/** Bouton « Config » de Mod Menu : les mêmes réglages que le bouton réglages de l'inventaire. */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return EcranModerne::ouvrir;
	}
}
