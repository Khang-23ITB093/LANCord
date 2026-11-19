package edu.vku.lancord.client.ui.v2.mock;

import edu.vku.lancord.common.model.*;

import java.sql.Timestamp;
import java.util.*;

public class MockData {
    public static final User CURRENT_USER = new User(1, "khang", "Khang Vo", null);
    public static final User USER_ALICE = new User(2, "alice", "Alice Nguyen", null);
    public static final User USER_BOB = new User(3, "bob", "Bob Tran", null);
    public static final User USER_CAROL = new User(4, "carol", "Carol Le", null);
    public static final User USER_DAVE = new User(5, "dave", "Dave Pham", null);
    public static final User USER_ERIN = new User(6, "erin", "Erin Hoang", null);

    public static final List<User> ALL_USERS = List.of(
        CURRENT_USER, USER_ALICE, USER_BOB, USER_CAROL, USER_DAVE, USER_ERIN
    );

    public static final List<GroupSummary> GROUPS = new ArrayList<>();
    public static final Map<Integer, GroupDetail> GROUP_DETAILS = new HashMap<>();
    public static final Map<Integer, List<MemberItem>> GROUP_MEMBERS = new HashMap<>();
    public static final Map<Integer, List<JoinRequestItem>> JOIN_REQUESTS = new HashMap<>();

    public static final List<FriendItem> FRIENDS = new ArrayList<>();
    public static final List<FriendRequestItem> FRIEND_REQUESTS = new ArrayList<>();

    public static final List<ConversationItem> CONVERSATIONS = new ArrayList<>();
    public static final Map<String, List<ChatMessage>> MESSAGE_HISTORY = new HashMap<>();
    public static final List<NotificationItem> NOTIFICATIONS = new ArrayList<>();

    static {
        Timestamp now = new Timestamp(System.currentTimeMillis());

        // Groups & Channels
        ChannelItem c1 = new ChannelItem(1, 1, "general", "TEXT", "Public text channel", false, 0, 0, 0);
        ChannelItem c2 = new ChannelItem(2, 2, "general", "TEXT", "VKU Network general", false, 0, 0, 0);
        ChannelItem c3 = new ChannelItem(3, 2, "homework", "TEXT", "Homework discussions", false, 1, 0, 0);
        ChannelItem c4 = new ChannelItem(4, 2, "Room A", "ROOM", "Voice and video room A", false, 2, 2, 1);
        ChannelItem c5 = new ChannelItem(5, 2, "Study room", "ROOM", "Silent study room", false, 3, 0, 0);

        GroupDetail g1 = new GroupDetail(1, "General", "Open to all network users", null, "OPEN", true, 6, 0, "MEMBER", 1, "khang", List.of(c1));
        GroupDetail g2 = new GroupDetail(2, "VKU Network", "Computer Network class", null, "APPROVAL", true, 5, 2, "MEMBER", 2, "alice", List.of(c2, c3, c4, c5));
        GroupDetail g3 = new GroupDetail(3, "Design Team", "UI/UX design workspace", null, "INVITE_ONLY", false, 2, 0, "OWNER", 1, "khang", List.of());
        GroupDetail g4 = new GroupDetail(4, "LAN Gamers", "Weekend tournaments and gaming", null, "OPEN", true, 4, 0, "NONE", 3, "bob", List.of());

        GROUPS.addAll(List.of(g1, g2, g3, g4));
        GROUP_DETAILS.put(1, g1);
        GROUP_DETAILS.put(2, g2);
        GROUP_DETAILS.put(3, g3);
        GROUP_DETAILS.put(4, g4);

        // Group members for VKU Network
        GROUP_MEMBERS.put(2, List.of(
            new MemberItem(2, "alice", "Alice Nguyen", null, "OWNER", "ACTIVE", now, true),
            new MemberItem(1, "khang", "Khang Vo", null, "MEMBER", "ACTIVE", now, true),
            new MemberItem(3, "bob", "Bob Tran", null, "MEMBER", "ACTIVE", now, true),
            new MemberItem(4, "carol", "Carol Le", null, "MEMBER", "ACTIVE", now, false)
        ));

        JOIN_REQUESTS.put(2, List.of(
            new JoinRequestItem(2, 5, "dave", "Dave Pham", null, now),
            new JoinRequestItem(2, 6, "erin", "Erin Hoang", null, now)
        ));

        // Friends
        FRIENDS.add(new FriendItem(2, "alice", "Alice Nguyen", null, true, now));
        FRIENDS.add(new FriendItem(3, "bob", "Bob Tran", null, true, now));
        FRIENDS.add(new FriendItem(4, "carol", "Carol Le", null, false, now));

        FRIEND_REQUESTS.add(new FriendRequestItem(1, 5, "dave", "Dave Pham", null, now));

        // Conversations
        CONVERSATIONS.add(new ConversationItem("DM", 2, 0, "Alice Nguyen", null, "Are you working on UI v2?", now, 102, 2, true));
        CONVERSATIONS.add(new ConversationItem("DM", 3, 0, "Bob Tran", null, "See you at the lab tomorrow!", now, 98, 0, true));
        CONVERSATIONS.add(new ConversationItem("GROUP", 1, 1, "#general", null, "Welcome to LANCord!", now, 50, 0, false));
        CONVERSATIONS.add(new ConversationItem("GROUP", 2, 2, "VKU Network", null, "Don't forget assignment deadline", now, 88, 3, false));

        // Messages for DM Bob (12 messages)
        List<ChatMessage> bobMsgs = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            boolean fromMe = (i % 2 == 1);
            int sender = fromMe ? 1 : 3;
            String senderName = fromMe ? "khang" : "bob";
            ChatMessage m = new ChatMessage(i, sender, "DM", fromMe ? 3 : 1, "Mock message #" + i + (fromMe ? " from Khang" : " from Bob"));
            m.setSenderName(senderName);
            m.setSenderDisplayName(fromMe ? "Khang Vo" : "Bob Tran");
            m.setCreatedAt(now);
            bobMsgs.add(m);
        }
        MESSAGE_HISTORY.put("DM:3", bobMsgs);

        // Messages for VKU Network #general (channelId 2, 8 messages)
        List<ChatMessage> g2Msgs = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            ChatMessage m = new ChatMessage(200 + i, 2, "GROUP", 2, "VKU discussion message " + i);
            m.setSenderName("alice");
            m.setSenderDisplayName("Alice Nguyen");
            m.setCreatedAt(now);
            g2Msgs.add(m);
        }
        MESSAGE_HISTORY.put("GROUP:2", g2Msgs);

        // Messages for Room A (channelId 4, 3 messages)
        List<ChatMessage> r4Msgs = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            ChatMessage m = new ChatMessage(300 + i, 1, "GROUP", 4, "Room A note " + i);
            m.setSenderName("khang");
            m.setSenderDisplayName("Khang Vo");
            m.setCreatedAt(now);
            r4Msgs.add(m);
        }
        MESSAGE_HISTORY.put("GROUP:4", r4Msgs);

        // Notifications
        NOTIFICATIONS.add(new NotificationItem(1, "MESSAGE", "Alice Nguyen", "Sent you a message", now, false, "DM", 2));
        NOTIFICATIONS.add(new NotificationItem(2, "FRIEND_REQUEST", "Dave Pham", "Sent you a friend request", now, false, null, 0));
        NOTIFICATIONS.add(new NotificationItem(3, "JOIN_DECISION", "VKU Network", "Approved your join request", now, true, "GROUP", 2));
        NOTIFICATIONS.add(new NotificationItem(4, "MESSAGE", "Bob Tran", "See you at the lab", now, true, "DM", 3));
        NOTIFICATIONS.add(new NotificationItem(5, "JOIN_REQUEST", "Erin Hoang", "Requested to join VKU Network", now, true, "GROUP", 2));
    }
}
