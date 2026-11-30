package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.components.ChatHeader;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import edu.vku.lancord.client.ui.v2.components.TypingIndicator;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.GroupDetail;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Trang kênh text của group: nội dung lấy từ {@link AppState#getSelectedChannel()},
 * tin nhắn đi qua {@code ChatApi} với {@code contextType = GROUP} và {@code contextId = channelId}.
 */
public class GroupPageController implements Initializable, Disposable {

    @FXML private ChatHeader header;
    @FXML private ScrollPane scrollPane;
    @FXML private VBox threadBox;
    @FXML private TypingIndicator typingIndicator;
    @FXML private MessageComposer composer;

    private ChatThreadBinder binder;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ChannelItem channel = AppState.getInstance().getSelectedChannel();
        GroupDetail group = AppState.getInstance().getSelectedGroup();

        int channelId = 0;
        String channelName;
        String topic = "";
        int memberCount = 0;

        if (channel != null && !"ROOM".equalsIgnoreCase(channel.getKind())) {
            channelId = channel.getId();
            channelName = channel.getName();
            topic = channel.getTopic() == null ? "" : channel.getTopic();
        } else {
            ConversationItem conversation = AppState.getInstance().getSelectedConversation();
            if (conversation != null && "GROUP".equalsIgnoreCase(conversation.getContextType())) {
                channelId = conversation.getContextId();
                channelName = conversation.getTitle();
            } else {
                channelName = "general";
            }
        }

        if (group != null) {
            memberCount = group.getMemberCount();
        }

        header.setGroupChannel(channelName, topic, memberCount);
        header.setOnMembersAction(() -> {
            if (group != null && ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.GROUP_MANAGE, null);
            }
        });
        header.setOnMoreAction(() -> {
            if (group != null && ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.GROUP_MANAGE, null);
            }
        });
        composer.setPlaceholder("Message #" + channelName + "…");

        if (channelId <= 0) {
            composer.setDisable(true);
            return;
        }

        binder = new ChatThreadBinder("GROUP", channelId, threadBox, scrollPane, composer)
                .setTypingIndicator(typingIndicator);
        binder.bind();
        composer.setOnAttach(binder::attach);
        composer.setOnVoiceRecorded(binder::attach);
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
