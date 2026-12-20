package fr.raccourcis.chat;

import fr.raccourcis.Langue;
import fr.raccourcis.gui.BoutonModerne;
import fr.raccourcis.gui.EcranModerne;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Onglet « Chat » des réglages. */
public class EcranChat extends EcranModerne {
	private int x0;
	private int largeur;

	public EcranChat(Screen parent) {
		super(Onglet.CHAT, parent);
	}

	private static String ouiNon(boolean valeur) {
		return valeur ? Langue.t("Oui", "Yes") : Langue.t("Non", "No");
	}

	@Override
	protected void initContenu() {
		largeur = Math.min(this.width - 20, 400);
		x0 = (this.width - largeur) / 2;
		int col = (largeur - 4) / 2;
		int y = HAUT + 14;
		option(0, y, col, Langue.t("Heure des messages : ", "Message time: ") + ouiNon(ChatConfig.heure()),
				Component.literal(Langue.t("L'heure de réception devant chaque nouveau message : [14:32].",
						"The time each new message was received: [14:32].")), ChatConfig::basculerHeure);
		option(1, y, col, Langue.t("Regrouper les répétitions : ", "Group repeats: ") + ouiNon(ChatConfig.regrouper()),
				Component.literal(Langue.t("Un message identique au précédent ne prend pas une nouvelle ligne : il devient « (x2) », « (x3) »…",
						"A message identical to the previous one doesn't take a new line: it becomes \"(x2)\", \"(x3)\"…")),
				ChatConfig::basculerRegrouper);
		y += 24;
		option(0, y, col, Langue.t("Historique : ", "History: ") + ChatConfig.historique() + Langue.t(" lignes", " lines"),
				Component.literal(Langue.t("Nombre de lignes gardées dans le chat (le jeu en garde 100). Molette pour remonter.",
						"Number of lines kept in the chat (the game keeps 100). Scroll to go back.")), ChatConfig::historiqueSuivant);
		option(1, y, col, Langue.t("Ctrl + clic pour copier : ", "Ctrl + click to copy: ") + ouiNon(ChatConfig.copier()),
				Component.literal(Langue.t("Chat ouvert, Ctrl + clic gauche sur une ligne : son texte est copié dans le presse-papier (sans l'heure).",
						"With the chat open, Ctrl + left click on a line copies its text to the clipboard (without the time).")),
				ChatConfig::basculerCopier);
		y = HAUT + 108;
		option(0, y, col, Langue.t("Enregistrer le chat : ", "Save the chat: ") + ouiNon(ChatConfig.enregistrer()),
				Component.literal(Langue.t("Écrit les messages reçus dans un fichier texte par jour, dans config/raccourcis-commandes/logs/. Rien n'est envoyé : tout reste sur votre disque.",
						"Writes received messages to one text file per day in config/raccourcis-commandes/logs/. Nothing is sent: it all stays on your disk.")),
				ChatConfig::basculerEnregistrer);
		option(1, y, col, Langue.t("Messages privés : ", "Private messages: ") + ouiNon(ChatConfig.prives()),
				Component.literal(Langue.t("Inclure les messages privés (/msg) dans les fichiers. Désactivé par défaut.",
						"Include private messages (/msg) in the files. Off by default.")), ChatConfig::basculerPrives);
		y += 24;
		int jours = ChatConfig.conservationJours();
		option(0, y, col, Langue.t("Conserver : ", "Keep: ") + (jours == 0 ? Langue.t("toujours", "forever") : jours + Langue.t(" jours", " days")),
				Component.literal(Langue.t("Les fichiers plus vieux sont supprimés au lancement du jeu (uniquement dans le dossier des logs).",
						"Older files are deleted when the game starts (only inside the logs folder).")), ChatConfig::conservationSuivante);
		option(1, y, col, Langue.t("Taille maximale : ", "Maximum size: ") + ChatConfig.tailleMaxMo() + " Mo",
				Component.literal(Langue.t("Au-delà, les fichiers les plus anciens sont supprimés au lancement.",
						"Beyond that, the oldest files are deleted at launch.")), ChatConfig::tailleSuivante);
		y += 24;
		BoutonModerne ouvrir = BoutonModerne.texte(Component.literal(Langue.t("Ouvrir le dossier des logs", "Open the logs folder")), col, b -> JournalChat.ouvrirDossier());
		ouvrir.setX(x0);
		ouvrir.setY(y);
		addRenderableWidget(ouvrir);
		BoutonModerne vider = BoutonModerne.texte(Component.literal(Langue.t("Vider les logs", "Clear the logs")), col, b -> this.minecraft.gui.setScreen(
				new ConfirmScreen(ok -> {
					if (ok) {
						JournalChat.vider();
					}
					this.minecraft.gui.setScreen(this);
				}, Component.literal(Langue.t("Vider les logs du chat ?", "Clear the chat logs?")),
						Component.literal(Langue.t("Tous les fichiers du dossier des logs seront supprimés. C'est définitif.",
								"All files in the logs folder will be deleted. This cannot be undone.")))));
		vider.setX(x0 + col + 4);
		vider.setY(y);
		addRenderableWidget(vider);
		boutonTermine(x0 + largeur - 90, this.height - 30, 90);
	}

	private void option(int colonne, int y, int largeurCol, String texte, Component aide, Runnable action) {
		BoutonModerne bouton = BoutonModerne.texte(Component.literal(texte), largeurCol, b -> {
			action.run();
			rebuildWidgets();
		});
		bouton.setX(x0 + colonne * (largeurCol + 4));
		bouton.setY(y);
		bouton.setTooltip(Tooltip.create(aide));
		addRenderableWidget(bouton);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		section(g, Langue.t("Chat", "Chat"), x0, HAUT);
		g.text(this.font, Langue.t("Tout se passe dans votre jeu : le serveur et les autres joueurs ne voient rien de différent.",
				"Everything happens in your game: the server and other players see nothing different."), x0, HAUT + 66, GRIS);
		g.text(this.font, Langue.t("Les réglages s'appliquent aux nouveaux messages.", "Settings apply to new messages."),
				x0, HAUT + 78, GRIS);
		section(g, Langue.t("Enregistrement du chat", "Chat logging"), x0, HAUT + 94);
		g.text(this.font, Langue.t("Taille actuelle des logs : ", "Current size of the logs: ")
				+ String.format("%.1f Mo", JournalChat.tailleTotale() / 1048576.0), x0, HAUT + 184, GRIS);
	}
}
