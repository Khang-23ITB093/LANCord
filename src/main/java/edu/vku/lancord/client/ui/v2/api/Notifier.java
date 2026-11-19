package edu.vku.lancord.client.ui.v2.api;

/**
 * Toast and user alerts notification service.
 */
public interface Notifier {
    void notifyInfo(String title, String message);
    void notifySuccess(String title, String message);
    void notifyError(String title, String message);
    void notifyMessage(String senderName, String preview, Runnable onClick);
}
