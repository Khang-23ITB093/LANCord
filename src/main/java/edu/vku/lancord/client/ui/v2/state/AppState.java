package edu.vku.lancord.client.ui.v2.state;

import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.GroupDetail;
import edu.vku.lancord.common.model.NotificationItem;
import edu.vku.lancord.common.model.User;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;

public class AppState {
    private static final AppState INSTANCE = new AppState();

    public static AppState getInstance() {
        return INSTANCE;
    }

    private final ObjectProperty<User> currentUser = new SimpleObjectProperty<>();
    private final ObjectProperty<NavSection> currentSection = new SimpleObjectProperty<>(NavSection.CHATS);
    private final ObjectProperty<ConversationItem> selectedConversation = new SimpleObjectProperty<>();
    private final ObjectProperty<GroupDetail> selectedGroup = new SimpleObjectProperty<>();
    private final ObjectProperty<ChannelItem> selectedChannel = new SimpleObjectProperty<>();
    private final ObservableList<ConversationItem> conversations = FXCollections.observableArrayList();
    private final ObservableList<NotificationItem> notifications = FXCollections.observableArrayList();
    private final ObservableSet<Integer> onlineUserIds = FXCollections.observableSet();
    private final IntegerProperty totalUnread = new SimpleIntegerProperty(0);
    private final BooleanProperty disconnected = new SimpleBooleanProperty(false);
    private final StringProperty bannerMessage = new SimpleStringProperty(null);

    public ObjectProperty<User> currentUserProperty() { return currentUser; }
    public User getCurrentUser() { return currentUser.get(); }
    public void setCurrentUser(User user) { this.currentUser.set(user); }

    public ObjectProperty<NavSection> currentSectionProperty() { return currentSection; }
    public NavSection getCurrentSection() { return currentSection.get(); }
    public void setCurrentSection(NavSection section) { this.currentSection.set(section); }

    public ObjectProperty<ConversationItem> selectedConversationProperty() { return selectedConversation; }
    public ConversationItem getSelectedConversation() { return selectedConversation.get(); }
    public void setSelectedConversation(ConversationItem conv) { this.selectedConversation.set(conv); }

    public ObjectProperty<GroupDetail> selectedGroupProperty() { return selectedGroup; }
    public GroupDetail getSelectedGroup() { return selectedGroup.get(); }
    public void setSelectedGroup(GroupDetail group) { this.selectedGroup.set(group); }

    public ObjectProperty<ChannelItem> selectedChannelProperty() { return selectedChannel; }
    public ChannelItem getSelectedChannel() { return selectedChannel.get(); }
    public void setSelectedChannel(ChannelItem channel) { this.selectedChannel.set(channel); }

    public ObservableList<ConversationItem> getConversations() { return conversations; }
    public ObservableList<NotificationItem> getNotifications() { return notifications; }

    /** Thêm thông báo trong RAM (server chưa lưu notification). */
    public void addNotification(String kind, String title, String body, String contextType, int contextId) {
        NotificationItem item = new NotificationItem();
        item.setKind(kind);
        item.setTitle(title);
        item.setBody(body);
        item.setCreatedAt(new java.sql.Timestamp(System.currentTimeMillis()));
        item.setRead(false);
        item.setContextType(contextType);
        item.setContextId(contextId);
        notifications.add(0, item);
    }

    public int getUnreadNotificationCount() {
        int unread = 0;
        for (NotificationItem item : notifications) {
            if (!item.isRead()) {
                unread++;
            }
        }
        return unread;
    }
    public ObservableSet<Integer> getOnlineUserIds() { return onlineUserIds; }

    public IntegerProperty totalUnreadProperty() { return totalUnread; }
    public int getTotalUnread() { return totalUnread.get(); }
    public void setTotalUnread(int count) { this.totalUnread.set(count); }

    public BooleanProperty disconnectedProperty() { return disconnected; }
    public boolean isDisconnected() { return disconnected.get(); }
    public void setDisconnected(boolean dc) { this.disconnected.set(dc); }

    public StringProperty bannerMessageProperty() { return bannerMessage; }
    public String getBannerMessage() { return bannerMessage.get(); }
    public void setBannerMessage(String msg) { this.bannerMessage.set(msg); }
}
