package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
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
import javafx.beans.value.ChangeListener;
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
    private EventSubscription membershipSub;
    private ChangeListener<GroupDetail> selectedGroupListener;
    private int watchingGroupId;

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
            watchingGroupId = channel.getGroupId() > 0 ? channel.getGroupId()
                    : (group != null ? group.getId() : 0);
        } else {
            ConversationItem conversation = AppState.getInstance().getSelectedConversation();
            if (conversation != null && "GROUP".equalsIgnoreCase(conversation.getContextType())) {
                channelId = conversation.getContextId();
                channelName = conversation.getTitle();
                watchingGroupId = conversation.getGroupId();
            } else {
                channelName = "general";
            }
        }

        if (group != null) {
            memberCount = group.getMemberCount();
            if (watchingGroupId <= 0) {
                watchingGroupId = group.getId();
            }
        }

        final int activeChannelId = channelId;
        final String activeChannelName = channelName;
        header.setGroupChannel(activeChannelName, topic, memberCount);
        header.setOnMembersAction(() -> openGroupManage(activeChannelId));
        header.setOnMoreAction(() -> openGroupManage(activeChannelId));
        composer.setPlaceholder("Message #" + activeChannelName + "…");

        if (activeChannelId <= 0) {
            composer.setDisable(true);
            return;
        }

        binder = new ChatThreadBinder("GROUP", activeChannelId, threadBox, scrollPane, composer)
                .setTypingIndicator(typingIndicator);
        binder.bind();
        composer.setOnAttach(binder::attach);
        composer.setOnVoiceRecorded(binder::attach);

        selectedGroupListener = (obs, ov, nv) -> {
            if (ov != null && ov.getId() == watchingGroupId && nv == null) {
                exitGroupChat();
            }
        };
        AppState.getInstance().selectedGroupProperty().addListener(selectedGroupListener);
        membershipSub = BackendProvider.backend().onGroupMembershipChanged(() -> {
            if (watchingGroupId <= 0) {
                return;
            }
            BackendProvider.directory().loadGroupDetail(watchingGroupId, detail -> {
                if (detail == null || !isJoinedRole(detail.getMembership())) {
                    exitGroupChat();
                } else {
                    GroupDetail currentSel = AppState.getInstance().getSelectedGroup();
                    if (currentSel != null && currentSel.getId() == detail.getId()) {
                        AppState.getInstance().setSelectedGroup(detail);
                    }
                    header.setGroupChannel(activeChannelName, detail.getDescription() == null ? "" : detail.getDescription(), detail.getMemberCount());
                }
            });
        });
    }

    private void openGroupManage(int channelId) {
        GroupDetail current = AppState.getInstance().getSelectedGroup();
        if (current != null && (watchingGroupId <= 0 || current.getId() == watchingGroupId)) {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.GROUP_MANAGE, null);
            }
        } else if (watchingGroupId > 0) {
            BackendProvider.directory().loadGroupDetail(watchingGroupId, detail -> {
                if (detail != null && isJoinedRole(detail.getMembership())) {
                    AppState.getInstance().setSelectedGroup(detail);
                    if (ViewRouter.getMainRouter() != null) {
                        ViewRouter.getMainRouter().push(Route.GROUP_MANAGE, null);
                    }
                }
            });
        }
    }

    private void exitGroupChat() {
        composer.setDisable(true);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.GROUPS_DISCOVER, null);
        }
    }

    private static boolean isJoinedRole(String m) {
        return "OWNER".equalsIgnoreCase(m) || "ADMIN".equalsIgnoreCase(m) || "MEMBER".equalsIgnoreCase(m);
    }

    @Override
    public void onDispose() {
        if (selectedGroupListener != null) {
            AppState.getInstance().selectedGroupProperty().removeListener(selectedGroupListener);
            selectedGroupListener = null;
        }
        if (membershipSub != null) {
            membershipSub.close();
            membershipSub = null;
        }
        if (binder != null) {
            binder.onDispose();
        } else {
            composer.closeDrawer();
        }
    }
}
