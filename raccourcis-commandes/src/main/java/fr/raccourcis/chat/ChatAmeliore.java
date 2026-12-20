package fr.raccourcis.chat;

import fr.raccourcis.Langue;
import fr.raccourcis.mixin.ChatComponentAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Chat amélioré : heure de réception, messages répétés regroupés, et Ctrl + clic pour copier une ligne.
 * Tout se passe dans le jeu : le serveur ne voit rien de différent.
 */
public final class ChatAmeliore {
	private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");
	private static final Pattern PREFIXE_HEURE = Pattern.compile("^\\[\\d{2}:\\d{2}] ");
	private static final Pattern SUFFIXE_REPETITION = Pattern.compile(" \\(x\\d+\\)$");

	/** Le dernier message ajouté, son texte d'origine et le nombre de fois qu'il est arrivé de suite. */
	private static GuiMessage dernier;
	private static String dernierTexte;
	private static int repetitions;

	private ChatAmeliore() {
	}

	/**
	 * Appelé juste avant l'ajout d'un message. Si c'est le même que le précédent, l'ancien est retiré du chat
	 * et le nouveau porte « (x2) », « (x3) »… Renvoie le texte à afficher, avec l'heure devant.
	 */
	public static Component preparer(List<GuiMessage> messages, List<GuiMessage.Line> lignes, Component contenu) {
		JournalChat.enregistrer(contenu);
		String texte = contenu.getString();
		int fois = 1;
		if (ChatConfig.regrouper() && dernier != null && texte.equals(dernierTexte)
				&& !messages.isEmpty() && messages.get(0) == dernier) {
			fois = repetitions + 1;
			GuiMessage ancien = dernier;
			messages.remove(0);
			lignes.removeIf(ligne -> ligne.parent() == ancien);
		}
		dernierTexte = texte;
		repetitions = fois;
		if (!ChatConfig.heure() && fois == 1) {
			return contenu;
		}
		MutableComponent resultat = Component.empty();
		if (ChatConfig.heure()) {
			resultat.append(Component.literal("[" + LocalTime.now().format(FORMAT_HEURE) + "] ").withStyle(ChatFormatting.GRAY));
		}
		resultat.append(contenu);
		if (fois > 1) {
			resultat.append(Component.literal(" (x" + fois + ")").withStyle(ChatFormatting.GRAY));
		}
		return resultat;
	}

	/** Appelé juste après l'ajout : retient le message ajouté, pour reconnaître une répétition. */
	public static void apresAjout(List<GuiMessage> messages) {
		dernier = messages.isEmpty() ? null : messages.get(0);
	}

	/** Le texte de la ligne du chat sous la souris (sans l'heure ni « (x3) »), ou null. */
	public static String texteSous(ChatComponent chat, double sourisX, double sourisY) {
		ChatComponentAccessor acces = (ChatComponentAccessor) chat;
		List<GuiMessage.Line> lignes = acces.raccourcis$getTrimmedMessages();
		double echelle = acces.raccourcis$getScale();
		int hauteurEcran = Minecraft.getInstance().getWindow().getGuiScaledHeight();
		int bas = Mth.floor((hauteurEcran - 40) / (float) echelle);
		int hauteurLigne = acces.raccourcis$getLineHeight();
		double x = sourisX / echelle - 4;
		double y = sourisY / echelle;
		int largeur = Mth.ceil(acces.raccourcis$getWidth() / (float) echelle);
		if (x < -4 || x > largeur + 8 || y > bas || hauteurLigne <= 0) {
			return null;
		}
		int ligne = Mth.floor((bas - y) / hauteurLigne);
		int defilement = acces.raccourcis$getChatScrollbarPos();
		int visibles = Math.min(chat.getLinesPerPage(), lignes.size() - defilement);
		if (ligne < 0 || ligne >= visibles) {
			return null;
		}
		String texte = lignes.get(ligne + defilement).parent().content().getString();
		texte = PREFIXE_HEURE.matcher(texte).replaceFirst("");
		return SUFFIXE_REPETITION.matcher(texte).replaceFirst("");
	}

	/** Ctrl + clic dans le chat : copie la ligne. Renvoie true si une ligne a été copiée. */
	public static boolean copier(double sourisX, double sourisY) {
		Minecraft minecraft = Minecraft.getInstance();
		String texte = texteSous(minecraft.gui.hud.getChat(), sourisX, sourisY);
		if (texte == null || texte.isBlank()) {
			return false;
		}
		minecraft.keyboardHandler.setClipboard(texte);
		if (minecraft.player != null) {
			minecraft.player.sendOverlayMessage(Component.literal(Langue.t("Message copié", "Message copied")));
		}
		return true;
	}
}
