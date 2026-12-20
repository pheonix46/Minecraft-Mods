package fr.raccourcis.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

/** Accès aux lignes affichées du chat et à leur disposition, pour savoir quelle ligne est sous la souris. */
@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
	@Accessor("trimmedMessages")
	List<GuiMessage.Line> raccourcis$getTrimmedMessages();

	@Accessor("chatScrollbarPos")
	int raccourcis$getChatScrollbarPos();

	@Invoker("getScale")
	double raccourcis$getScale();

	@Invoker("getWidth")
	int raccourcis$getWidth();

	@Invoker("getLineHeight")
	int raccourcis$getLineHeight();
}
