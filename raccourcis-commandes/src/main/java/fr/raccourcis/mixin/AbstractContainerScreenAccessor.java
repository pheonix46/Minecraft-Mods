package fr.raccourcis.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Donne accès à la position du panneau d'inventaire (qui bouge quand le livre de recettes s'ouvre). */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int raccourcis$getLeftPos();

	@Accessor("topPos")
	int raccourcis$getTopPos();

	@Accessor("imageWidth")
	int raccourcis$getImageWidth();

	@Accessor("hoveredSlot")
	Slot raccourcis$getHoveredSlot();
}
