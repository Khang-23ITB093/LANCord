package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.ChatMessage;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.MessageReaction;
import edu.vku.lancord.common.model.ReadReceipt;
import edu.vku.lancord.common.model.TypingStatus;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Chat messaging, history, unread counts, and receipts service.
 * All callbacks run on the JavaFX Application Thread.
 */
public interface ChatApi {
    void loadConversations(Consumer<List<ConversationItem>> done);
    void loadHistory(String contextType, int contextId, int limit, Consumer<List<ChatMessage>> done);
    void sendText(String contextType, int contextId, String content, Consumer<ChatMessage> done);
    void sendSticker(String contextType, int contextId, String stickerId, Consumer<ChatMessage> done);
    void markRead(String contextType, int contextId, int lastMessageId);
    void sendTyping(String contextType, int contextId, boolean typing);
    void toggleReaction(int messageId, String contextType, int contextId, String reaction);

    EventSubscription onMessage(Consumer<ChatMessage> listener);
    EventSubscription onReadReceipt(Consumer<ReadReceipt> listener);
    EventSubscription onUnreadUpdate(Consumer<ConversationItem> listener);
    EventSubscription onTyping(Consumer<TypingStatus> listener);
    EventSubscription onReaction(BiConsumer<Integer, List<MessageReaction>> listener);
}
