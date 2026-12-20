package fr.pheonix46.raccourcis;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import fr.pheonix46.raccourcis.gui.EcranConfiguration;

/** Bouton « Config » dans la liste des mods de Mod Menu. */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return EcranConfiguration::new;
	}
}
