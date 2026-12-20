package fr.pheonix46.raccourcis;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Un raccourci : un nom, une commande (commence par « / ») ou un message de chat,
 * l'identifiant d'un objet du jeu pour l'icône, et s'il est affiché ou non.
 */
public class Raccourci {
	public String nom;
	public String commande;
	public String icone;
	public boolean actif;

	public Raccourci(String nom, String commande, String icone, boolean actif) {
		this.nom = nom;
		this.commande = commande;
		this.icone = icone;
		this.actif = actif;
	}

	public Raccourci copie() {
		return new Raccourci(nom, commande, icone, actif);
	}

	public boolean estCommande() {
		return commande != null && commande.startsWith("/");
	}

	/** L'objet à afficher ; une barrière si l'identifiant n'existe pas. */
	public ItemStack pileIcone() {
		return pileDepuis(icone);
	}

	public static ItemStack pileDepuis(String id) {
		if (id == null || id.isBlank()) {
			return new ItemStack(Items.BARRIER);
		}
		String texte = id.trim().toLowerCase(java.util.Locale.ROOT);
		Identifier identifiant = Identifier.tryParse(texte.contains(":") ? texte : "minecraft:" + texte);
		if (identifiant == null) {
			return new ItemStack(Items.BARRIER);
		}
		Item objet = BuiltInRegistries.ITEM.getOptional(identifiant).orElse(Items.BARRIER);
		return new ItemStack(objet == Items.AIR ? Items.BARRIER : objet);
	}
}
