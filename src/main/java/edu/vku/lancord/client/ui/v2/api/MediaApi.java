package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.RoomState;
import edu.vku.lancord.common.model.User;

import java.util.function.Consumer;

/**
 * Voice, video, screen share, and room conference service.
 * All callbacks run on the JavaFX Application Thread.
 */
public interface MediaApi {
    void joinRoom(int channelId, Consumer<RoomState> done);
    void leaveRoom(int channelId, Runnable done);
    default void updateRoomMedia(int channelId, boolean camOn, boolean micOn, boolean sharing) {}
    void startStream(int channelId, String type, Consumer<Boolean> done);
    void stopStream(int channelId, Runnable done);

    EventSubscription onRoomState(Consumer<RoomState> listener);
    EventSubscription onIncomingCall(Consumer<User> listener);
}
