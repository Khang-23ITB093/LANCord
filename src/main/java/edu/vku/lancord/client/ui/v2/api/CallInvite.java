package edu.vku.lancord.client.ui.v2.api;

/** Lời mời gọi đến (CALL_INCOMING). */
public class CallInvite {
    public final int callerId;
    public final String callerName;
    public final boolean video;

    public CallInvite(int callerId, String callerName, boolean video) {
        this.callerId = callerId;
        this.callerName = callerName;
        this.video = video;
    }
}
