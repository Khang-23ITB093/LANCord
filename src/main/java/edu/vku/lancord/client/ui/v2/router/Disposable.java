package edu.vku.lancord.client.ui.v2.router;

/**
 * Interface implemented by view controllers that hold resources,
 * media streams, or event subscriptions that must be disposed
 * when navigating away from the route.
 */
public interface Disposable {
    void onDispose();
}
