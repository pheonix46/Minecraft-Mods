package fr.raccourcis.gui;

import fr.raccourcis.Raccourci;
import fr.raccourcis.RaccourcisConfig;
import fr.raccourcis.tri.TriConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Onglet « Barre et tri » : apparence de la barre (avec un aperçu en direct) et réglages du tri. */
public class EcranBarre extends EcranModerne {
	private int x0;
	private int largeur;
	private int yApercu;
	private int yTri;
	private int yShulker;
	/** Hauteur de la zone d'aperçu : elle grandit avec le nombre de lignes de la barre. */
	private int hauteurApercu = 54;

	public EcranBarre(Screen parent) {
		super(Onglet.BARRE, parent);
	}

	@Override
	protected void initContenu() {
		largeur = Math.min(this.width - 20, 400);
		x0 = (this.width - largeur) / 2;
		int col = (largeur - 4) / 2;

		int y = HAUT + 14;
		option(0, y, col, "Opacité du fond : " + BarreConfig.opacite().nom,
				Component.literal("Opacité du cadre derrière les boutons."), BarreConfig::opaciteSuivante);
		option(1, y, col, "Boutons par ligne : " + BarreConfig.nomParLigne(),
				Component.literal("Nombre maximum de boutons par ligne. Auto : jusqu'à 12, lignes équilibrées."),
				BarreConfig::parLigneSuivant);
		y += 24;
		option(0, y, col, "Bouton « ← Inventaire » : " + (BarreConfig.retour() ? "Oui" : "Non"),
				Component.literal("Après un raccourci qui ouvre un menu (/craft, /anvil…), un bouton pour revenir à l'inventaire."),
				BarreConfig::basculerRetour);

		yApercu = y + 34;
		construireApercu();

		yTri = yApercu + 16 + hauteurApercu;
		y = yTri + 14;
		option(0, y, col, "Tri : " + (TriConfig.active() ? "Activé" : "Désactivé"),
				Component.literal("Bouton ⇅ dans l'inventaire et à côté des coffres."), TriConfig::basculerActive);
		int ticks = TriConfig.ticksEntreClics();
		Component aideVitesse = Component.literal("Vitesse du tri : " + TriConfig.clicsParSeconde(ticks)
						+ " clics par seconde (" + ticks + (ticks > 1 ? " ticks" : " tick") + " entre deux clics).\n")
				.append(ticks <= 1
						? Component.literal("Très rapide : risque d'être signalé par l'anticheat.").withStyle(ChatFormatting.RED)
						: Component.literal("Plus lent = plus sûr face à l'anticheat.").withStyle(ChatFormatting.GRAY));
		BoutonModerne vitesse = option(1, y, col, "Vitesse : " + TriConfig.nomVitesse(ticks), aideVitesse,
				() -> TriConfig.definirTicksEntreClics(TriConfig.vitesseSuivante(TriConfig.ticksEntreClics())));
		vitesse.setAlerte(ticks <= 1);
		vitesse.active = TriConfig.active();
		y += 24;

		yShulker = y + 34;
		y = yShulker + 14;
		option(0, y, col, "Ordre : " + TriConfig.ordreShulker().nom,
				Component.literal("""
						Par contenu : une seule sorte d'objet avant les mélanges, objets dans l'ordre de \
						l'inventaire créatif, les plus pleines d'abord.
						Par couleur : couleur, puis contenu.
						Par nom : ordre alphabétique du nom affiché.
						Dans tous les cas, les boîtes renommées passent devant."""),
				TriConfig::ordreShulkerSuivant).active = TriConfig.active() && TriConfig.deplacerShulker();
		option(1, y, col, "Boîtes vides : " + (TriConfig.shulkerVidesDebut() ? "au début" : "à la fin"),
				Component.literal("Place des boîtes de Shulker vides (non renommées)."),
				TriConfig::basculerShulkerVidesDebut).active = TriConfig.active() && TriConfig.deplacerShulker();
		y += 24;
		option(0, y, col, "Déplacer les Shulker : " + (TriConfig.deplacerShulker() ? "Oui" : "Non"),
				Component.literal("Non : le tri range tout le reste autour des boîtes, qui restent à leur place."),
				TriConfig::basculerDeplacerShulker).active = TriConfig.active();
		option(1, y, col, "Jauge de remplissage : " + (TriConfig.jaugeShulker() ? "Oui" : "Non"),
				Component.literal("Une barre sous l'icône de chaque boîte : elle se remplit avec la boîte, rouge quand elle est pleine."),
				TriConfig::basculerJaugeShulker);
		y += 24;
		option(0, y, col, "Aperçu au survol : " + (TriConfig.apercuShulker() ? "Oui" : "Non"),
				Component.literal("Au survol d'une boîte de Shulker, une grille avec les icônes de son contenu et un résumé."),
				TriConfig::basculerApercuShulker);

		boutonTermine(x0 + largeur - 90, this.height - 30, 90);
	}

	private BoutonModerne option(int colonne, int y, int largeurCol, String texte, Component aide, Runnable action) {
		BoutonModerne bouton = BoutonModerne.texte(Component.literal(texte), largeurCol, b -> {
			action.run();
			rebuildWidgets();
		});
		bouton.setX(x0 + colonne * (largeurCol + 4));
		bouton.setY(y);
		bouton.setTooltip(Tooltip.create(aide));
		return addRenderableWidget(bouton);
	}

	/** Une copie de la barre, avec les vrais raccourcis : on voit tout de suite l'effet des réglages. */
	private void construireApercu() {
		List<AbstractWidget> boutons = new ArrayList<>();
		for (Raccourci r : RaccourcisConfig.liste()) {
			if (r.actif) {
				BoutonModerne b = BoutonModerne.icone(r.pileIcone(), Component.literal(r.nom), btn -> {
				});
				b.setTooltip(Tooltip.create(Component.literal(r.nom)));
				boutons.add(b);
			}
		}
		int premierOutil = boutons.size();
		if (TriConfig.active()) {
			boutons.add(BoutonModerne.texte(Component.literal("⇅"), BoutonModerne.TAILLE, b -> {
			}));
		}
		boutons.add(BoutonModerne.icone(new ItemStack(Items.COMPARATOR), Component.literal("Réglages"), b -> {
		}));
		Cadres cadre = new Cadres();
		addRenderableWidget(cadre);
		for (AbstractWidget b : boutons) {
			addRenderableWidget(b);
		}
		// La barre se pose au-dessus de « bas » : on la centre verticalement dans la zone d'aperçu.
		int pas = BoutonModerne.TAILLE + BarreRaccourcis.ESPACE;
		int max = BarreConfig.maxParLigne();
		int lignes = Math.max(1, (boutons.size() + max - 1) / max);
		int hauteur = lignes * pas + 2 * BarreRaccourcis.MARGE_CADRE;
		hauteurApercu = Math.max(54, hauteur + 12);
		int bas = yApercu + 12 + (hauteurApercu - hauteur) / 2 + hauteur;
		BarreRaccourcis.placer(this.width / 2, bas, cadre, boutons, premierOutil);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(g, mouseX, mouseY, partialTick);
		// Damier discret derrière l'aperçu, pour juger l'opacité.
		int haut = yApercu + 12;
		int bas = haut + hauteurApercu;
		g.fill(x0, haut, x0 + largeur, bas, 0x40000000);
		for (int cy = haut; cy < bas; cy += 9) {
			for (int cx = x0 + ((cy - haut) / 9 % 2) * 9; cx < x0 + largeur; cx += 18) {
				g.fill(cx, cy, Math.min(cx + 9, x0 + largeur), Math.min(cy + 9, bas), 0x30FFFFFF);
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		section(g, "Barre de l'inventaire", x0, HAUT);
		section(g, "Aperçu", x0, yApercu);
		section(g, "Tri des coffres et de l'inventaire", x0, yTri);
		section(g, "Boîtes de Shulker", x0, yShulker);
	}
}
