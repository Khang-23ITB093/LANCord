package edu.vku.lancord.client.ui.v2.api;

/**
 * Handle to an active event subscription that can be canceled.
 * Callers must call close() (or use try-with-resources / onDispose)
 * to unsubscribe and prevent listener leaks.
 */
public interface EventSubscription extends AutoCloseable {
    @Override
    void close();
}
