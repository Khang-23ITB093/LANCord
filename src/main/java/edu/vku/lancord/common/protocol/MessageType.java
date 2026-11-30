package edu.vku.lancord.common.protocol;

public enum MessageType {
    LOGIN,
    LOGIN_RESP,
    REGISTER,
    REGISTER_RESP,
    ONLINE_USERS_UPDATE,
    CREATE_GROUP,
    CREATE_GROUP_RESP,
    GROUP_INVITE,
    GROUP_INVITE_RESP,
    CREATE_CHANNEL,
    CREATE_CHANNEL_RESP,
    SEND_DM,
    SEND_GROUP_MSG,
    NEW_MESSAGE_NOTIFY,
    UPLOAD_FILE_INIT,
    UPLOAD_FILE_RESP,
    FILE_CHUNK,
    FILE_UPLOAD_COMPLETE,
    DOWNLOAD_FILE_REQ,
    DOWNLOAD_FILE_RESP,
    STREAM_START,
    STREAM_STARTED, // Contains multicast IP and port
    ERROR,
    GET_CHAT_HISTORY,
    CHAT_HISTORY_RESP,
    FILE_UPLOAD_NOTIFY,        // Server broadcasts to others when a file upload completes
    GET_FILES_IN_CONTEXT,      // Client requests list of files in a DM or Group
    FILES_IN_CONTEXT_RESP,     // Server responds with list of FileMetadata
    CALL_REQUEST,              // Caller -> Server
    CALL_INCOMING,             // Server -> Receiver
    CALL_ACCEPT,               // Receiver -> Server
    CALL_REJECT,               // Receiver -> Server
    CALL_REJECTED,             // Server -> Caller
    STREAM_STOP,               // Client -> Server
    STREAM_STOPPED,            // Server -> Clients

    // --- Account & Profile (UI v2) ---
    PROFILE_UPDATE,
    PROFILE_UPDATE_RESP,
    EMAIL_BIND_REQ,
    EMAIL_BIND_SENT,
    EMAIL_BIND_VERIFY,
    PASSWORD_CHANGE_REQ,
    PASSWORD_CHANGE_VERIFY,
    FORGOT_PASSWORD_REQ,
    FORGOT_PASSWORD_VERIFY,
    AVATAR_SET,

    // --- Friends & Directory (UI v2) ---
    USER_SEARCH_REQ,
    USER_SEARCH_RESP,
    FRIEND_REQUEST_SEND,
    FRIEND_REQUEST_CANCEL,
    FRIEND_REQUEST_NOTIFY,
    FRIEND_RESPOND,
    FRIEND_LIST_REQ,
    FRIEND_LIST_RESP,

    // --- Conversations & Unread (UI v2) ---
    GET_CONVERSATIONS,
    CONVERSATIONS_RESP,
    MARK_READ,
    READ_RECEIPT,
    UNREAD_UPDATE,

    // --- Groups, Channels & Rooms (UI v2) ---
    GROUP_SEARCH_REQ,
    GROUP_SEARCH_RESP,
    GROUP_DETAIL_REQ,
    GROUP_DETAIL_RESP,
    GROUP_JOIN_REQ,
    GROUP_JOIN_CANCEL,
    GROUP_JOIN_RESP,
    GROUP_JOIN_REQUEST_NOTIFY,
    GROUP_JOIN_DECISION,
    GROUP_JOIN_DECISION_NOTIFY,
    GROUP_MEMBERS_REQ,
    GROUP_MEMBERS_RESP,
    GROUP_KICK,
    GROUP_KICK_NOTIFY,
    GROUP_LEAVE,
    GROUP_MEMBER_LEFT,
    GROUP_SETTINGS_UPDATE,
    GROUP_JOIN_REQUESTS_REQ,
    GROUP_JOIN_REQUESTS_RESP,
    CHANNEL_LIST_REQ,
    CHANNEL_LIST_RESP,
    CHANNEL_CREATE,
    ROOM_JOIN,
    ROOM_LEAVE,
    ROOM_STATE,
    ROOM_MEDIA_UPDATE,

    // --- Interactive Chat (Typing & Reactions) ---
    TYPING_START,
    TYPING_STOP,
    MESSAGE_REACTION_REQ,
    MESSAGE_REACTION_NOTIFY
}
