package fr.raccourcis.mixin;

import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lecture de la liste d'objets d'un onglet créatif, sans reconstruire les onglets du jeu. */
@Mixin(CreativeModeTab.class)
public interface CreativeModeTabAccessor {
	@Accessor("displayItemsGenerator")
	CreativeModeTab.DisplayItemsGenerator raccourcis$generateur();
}
