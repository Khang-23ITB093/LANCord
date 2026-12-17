package edu.vku.lancord.client.ui.v2.api;

/** Thông tin server gửi kèm STREAM_STARTED. */
public class StreamInfo {
    public int channelId;
    public int groupId;
    public String multicastIp;
    public int multicastPort = 9999;
    public String mediaKey;
    public int senderId;
    public int userId;
    public int otherUserId;
    public String peerIp;

    public boolean isDirectMessage() {
        return groupId == 0;
    }
}
