package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.components.ChatHeader;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import edu.vku.lancord.client.ui.v2.components.TypingIndicator;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ConversationItem;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Trang DM thật: lấy hội thoại đang chọn trong {@link AppState}, tải lịch sử từ server,
 * nhận tin đẩy và gửi tin qua {@code ChatApi}.
 */
public class DmPageController implements Initializable, Disposable {

    @FXML private ChatHeader header;
    @FXML private ScrollPane scrollPane;
    @FXML private VBox threadBox;
    @FXML private TypingIndicator typingIndicator;
    @FXML private MessageComposer composer;

    private ChatThreadBinder binder;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ConversationItem conversation = resolveConversation();
        if (conversation == null) {
            header.setDm("No conversation", null, false);
            composer.setDisable(true);
            composer.setPlaceholder("Select a conversation");
            return;
        }

        header.setDm(conversation.getContextId(), conversation.getTitle(), conversation.getAvatarPath(), conversation.isOnline());
        composer.setPlaceholder("Message " + conversation.getTitle() + "…");

        int peerId = conversation.getContextId();
        String peerName = conversation.getTitle();
        edu.vku.lancord.client.ui.v2.media.MediaEngine.get().bindBackend();
        header.setOnVoiceCall(() ->
                edu.vku.lancord.client.ui.v2.media.MediaEngine.get().startDirectCall(peerId, peerName, false));
        header.setOnVideoCall(() ->
                edu.vku.lancord.client.ui.v2.media.MediaEngine.get().startDirectCall(peerId, peerName, true));

        binder = new ChatThreadBinder("DM", conversation.getContextId(), threadBox, scrollPane, composer)
                .setShowSenderNames(false)
                .setTypingIndicator(typingIndicator);
        binder.bind();
        composer.setOnAttach(binder::attach);
        composer.setOnVoiceRecorded(binder::attach);
    }

    private ConversationItem resolveConversation() {
        ConversationItem selected = AppState.getInstance().getSelectedConversation();
        if (selected != null && "DM".equalsIgnoreCase(selected.getContextType())) {
            return selected;
        }
        for (ConversationItem item : AppState.getInstance().getConversations()) {
            if ("DM".equalsIgnoreCase(item.getContextType())) {
                return item;
            }
        }
        return null;
    }

    @Override
    public void onDispose() {
        if (binder != null) {
            binder.onDispose();
        } else {
            composer.closeDrawer();
        }
    }
}
