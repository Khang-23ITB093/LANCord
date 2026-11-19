package edu.vku.lancord.client.ui.v2.router;

public enum Route {
    STYLE_GUIDE("Style Guide", "/edu/vku/lancord/client/ui/v2/dev/style-guide.fxml"),
    AUTH_SHELL("Authentication", "/edu/vku/lancord/client/ui/v2/auth/auth-shell.fxml"),
    AUTH_SIGN_IN("Sign In", "/edu/vku/lancord/client/ui/v2/auth/sign-in.fxml"),
    AUTH_SIGN_UP("Sign Up", "/edu/vku/lancord/client/ui/v2/auth/sign-up.fxml"),
    AUTH_RESET_PASSWORD("Reset Password", "/edu/vku/lancord/client/ui/v2/auth/reset-password.fxml"),
    APP_SHELL("App Shell", "/edu/vku/lancord/client/ui/v2/shell/app-shell.fxml"),
    WELCOME("Welcome", "/edu/vku/lancord/client/ui/v2/pages/welcome/welcome.fxml"),
    CHAT_DM("Direct Message", "/edu/vku/lancord/client/ui/v2/pages/chat/dm-page.fxml"),
    CHAT_GROUP("Group Chat", "/edu/vku/lancord/client/ui/v2/pages/chat/group-page.fxml"),
    CHAT_ROOM("Voice/Video Room", "/edu/vku/lancord/client/ui/v2/pages/chat/room-page.fxml"),
    FRIENDS("Friends", "/edu/vku/lancord/client/ui/v2/pages/friends/friends.fxml"),
    SEARCH("Search", "/edu/vku/lancord/client/ui/v2/pages/friends/search-results.fxml"),
    ADD_FRIEND("Add Friend", "/edu/vku/lancord/client/ui/v2/dialogs/add-friend.fxml"),
    GROUPS_DISCOVER("Discover Groups", "/edu/vku/lancord/client/ui/v2/pages/groups/discover.fxml"),
    GROUP_MANAGE("Group Details", "/edu/vku/lancord/client/ui/v2/pages/groups/group-manage.fxml"),
    CREATE_GROUP("Create Group", "/edu/vku/lancord/client/ui/v2/dialogs/create-group.fxml"),
    CREATE_ROOM("Create Room", "/edu/vku/lancord/client/ui/v2/dialogs/create-room.fxml"),
    SETTINGS("Settings", "/edu/vku/lancord/client/ui/v2/pages/account/settings.fxml"),
    ADD_EMAIL("Add Email", "/edu/vku/lancord/client/ui/v2/dialogs/add-email.fxml"),
    CHANGE_PASSWORD("Change Password", "/edu/vku/lancord/client/ui/v2/dialogs/change-password.fxml"),
    INCOMING_CALL("Incoming Call", "/edu/vku/lancord/client/ui/v2/overlays/incoming-call.fxml"),
    CALL_WINDOW("Call Window", "/edu/vku/lancord/client/ui/v2/overlays/call-window.fxml"),
    NOTIFICATIONS("Notifications", "/edu/vku/lancord/client/ui/v2/pages/notifications/notifications.fxml");

    public final String title;
    public final String fxmlPath;

    Route(String title, String fxmlPath) {
        this.title = title;
        this.fxmlPath = fxmlPath;
    }
}
