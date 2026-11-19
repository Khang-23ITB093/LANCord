package edu.vku.lancord.client.ui.v2.state;

public enum NavSection {
    CHATS("chat", "Chats"),
    FRIENDS("users", "Friends"),
    GROUPS("groups", "Groups"),
    NOTIFICATIONS("bell", "Notifications"),
    SETTINGS("settings", "Settings");

    public final String iconName;
    public final String label;

    NavSection(String iconName, String label) {
        this.iconName = iconName;
        this.label = label;
    }
}
