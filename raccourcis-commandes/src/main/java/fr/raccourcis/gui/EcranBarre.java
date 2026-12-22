package fr.raccourcis.gui;

import fr.raccourcis.Langue;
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
		option(0, y, col, Langue.t("Opacité du fond : ", "Background opacity: ") + BarreConfig.opacite().nom(),
				Component.literal(Langue.t("Opacité du cadre derrière les boutons.", "Opacity of the frame behind the buttons.")), BarreConfig::opaciteSuivante);
		option(1, y, col, Langue.t("Boutons par ligne : ", "Buttons per row: ") + BarreConfig.nomParLigne(),
				Component.literal(Langue.t("Nombre maximum de boutons par ligne. Auto : jusqu'à 12, lignes équilibrées.", "Maximum number of buttons per row. Auto: up to 12, balanced rows.")),
				BarreConfig::parLigneSuivant);
		y += 24;
		option(0, y, col, Langue.t("Bouton « ← Inventaire » : ", "\"← Inventory\" button: ") + BarreConfig.nomModeRetour(),
				Component.literal(Langue.francais() ? """
						Un bouton pour fermer un menu et revenir à l'inventaire.
						Jamais : pas de bouton.
						Après un raccourci : seulement dans un menu ouvert par un raccourci (/craft, /anvil…).
						Partout : dans tous les menus de conteneur (coffre, four, villageois, enclume, menus de plugins…).""" : """
						A button to close a menu and go back to the inventory.
						Never: no button.
						After a shortcut: only in a menu opened by a shortcut (/craft, /anvil…).
						Everywhere: in every container menu (chest, furnace, villager, anvil, plugin menus…)."""),
				BarreConfig::modeRetourSuivant);

		yApercu = y + 34;
		construireApercu();

		yTri = yApercu + 16 + hauteurApercu;
		y = yTri + 14;
		option(0, y, col, Langue.t("Tri : ", "Sorting: ") + (TriConfig.active() ? Langue.t("Activé", "On") : Langue.t("Désactivé", "Off")),
				Component.literal(Langue.t("Bouton ⇅ dans l'inventaire et à côté des coffres.", "⇅ button in the inventory and next to chests.")), TriConfig::basculerActive);
		int ticks = TriConfig.ticksEntreClics();
		Component aideVitesse = Component.literal(Langue.t("Vitesse du tri : ", "Sorting speed: ") + TriConfig.clicsParSeconde(ticks)
						+ Langue.t(" clics par seconde (", " clicks per second (") + ticks + (ticks > 1 ? " ticks" : " tick") + Langue.t(" entre deux clics).\n", " between two clicks).\n"))
				.append(ticks <= 1
						? Component.literal(Langue.t("Très rapide : risque d'être signalé par l'anticheat.", "Very fast: may be flagged by the anticheat.")).withStyle(ChatFormatting.RED)
						: Component.literal(Langue.t("Plus lent = plus sûr face à l'anticheat.", "Slower = safer against the anticheat.")).withStyle(ChatFormatting.GRAY));
		BoutonModerne vitesse = option(1, y, col, Langue.t("Vitesse : ", "Speed: ") + TriConfig.nomVitesse(ticks), aideVitesse,
				() -> TriConfig.definirTicksEntreClics(TriConfig.vitesseSuivante(TriConfig.ticksEntreClics())));
		vitesse.setAlerte(ticks <= 1);
		vitesse.active = TriConfig.active();
		y += 24;
		option(0, y, col, Langue.t("Cases verrouillées anti-jet : ", "Locked slots can't drop: ") + (TriConfig.antiJet() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
				Component.literal(Langue.t("L'objet d'une case verrouillée (touche V) ne peut pas être jeté : touche Q, ou lâché hors de l'inventaire.",
						"The item in a locked slot (V key) can't be dropped: Q key, or released outside the inventory.")), TriConfig::basculerAntiJet);
		option(1, y, col, Langue.t("Bloquer le shift-clic : ", "Block shift-click: ") + (TriConfig.bloquerTransfert() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
				Component.literal(Langue.t("Oui : une case verrouillée ne part pas non plus vers un coffre ou un menu du serveur (shift-clic, touches 1-9), par exemple un menu de vente.",
						"Yes: a locked slot doesn't go to a chest or a server menu either (shift-click, 1-9 keys), for example a sell menu.")), TriConfig::basculerBloquerTransfert);
		y += 24;
		option(0, y, col, Langue.t("Recherche : ", "Search: ") + TriConfig.nomStyleRecherche(),
				Component.literal(Langue.francais() ? """
						Visibilité des objets trouvés par la recherche dans un coffre.
						Discret : fin cadre bleu.
						Marqué : cadre jaune épais et voile coloré, autres cases assombries.
						Très visible : comme Marqué, avec un cadre qui pulse.""" : """
						How visible the items found by a chest search are.
						Subtle: thin blue frame.
						Marked: thick yellow frame and a colored tint, other slots dimmed.
						Very visible: like Marked, with a pulsing frame."""),
				TriConfig::styleRechercheSuivant);
		y += 24;

		yShulker = y + 34;
		y = yShulker + 14;
		option(0, y, col, Langue.t("Ordre : ", "Order: ") + TriConfig.ordreShulker().nom(),
				Component.literal(Langue.francais() ? """
						Par contenu : une seule sorte d'objet avant les mélanges, objets dans l'ordre de \
						l'inventaire créatif, les plus pleines d'abord.
						Par couleur : couleur, puis contenu.
						Par nom : ordre alphabétique du nom affiché.
						Dans tous les cas, les boîtes renommées passent devant.""" : """
						By contents: single-item boxes before mixed ones, items in creative inventory order, \
						fullest first.
						By color: color, then contents.
						By name: alphabetical order of the displayed name.
						Renamed boxes always come first."""),
				TriConfig::ordreShulkerSuivant).active = TriConfig.active() && TriConfig.deplacerShulker();
		option(1, y, col, Langue.t("Boîtes vides : ", "Empty boxes: ") + (TriConfig.shulkerVidesDebut() ? Langue.t("au début", "first") : Langue.t("à la fin", "last")),
				Component.literal(Langue.t("Place des boîtes de Shulker vides (non renommées).", "Where empty shulker boxes go (unnamed ones).")),
				TriConfig::basculerShulkerVidesDebut).active = TriConfig.active() && TriConfig.deplacerShulker();
		y += 24;
		option(0, y, col, Langue.t("Déplacer les Shulker : ", "Move shulkers: ") + (TriConfig.deplacerShulker() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
				Component.literal(Langue.t("Non : le tri range tout le reste autour des boîtes, qui restent à leur place.", "No: sorting arranges everything else around the boxes, which stay in place.")),
				TriConfig::basculerDeplacerShulker).active = TriConfig.active();
		option(1, y, col, Langue.t("Jauge de remplissage : ", "Fill gauge: ") + (TriConfig.jaugeShulker() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
				Component.literal(Langue.t("Une barre sous l'icône de chaque boîte : elle se remplit avec la boîte, rouge quand elle est pleine.", "A bar under each box icon: it fills up with the box, red when full.")),
				TriConfig::basculerJaugeShulker);
		y += 24;
		option(0, y, col, Langue.t("Aperçu au survol : ", "Preview on hover: ") + (TriConfig.apercuShulker() ? Langue.t("Oui", "Yes") : Langue.t("Non", "No")),
				Component.literal(Langue.t("Au survol d'une boîte de Shulker, une grille avec les icônes de son contenu et un résumé.", "When hovering a shulker box, a grid with its contents and a summary.")),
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
		boutons.add(BoutonModerne.icone(new ItemStack(Items.COMPARATOR), Component.literal(Langue.t("Réglages", "Settings")), b -> {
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
		section(g, Langue.t("Barre de l'inventaire", "Inventory bar"), x0, HAUT);
		section(g, Langue.t("Aperçu", "Preview"), x0, yApercu);
		section(g, Langue.t("Tri des coffres et de l'inventaire", "Chest and inventory sorting"), x0, yTri);
		section(g, Langue.t("Boîtes de Shulker", "Shulker boxes"), x0, yShulker);
	}
}
