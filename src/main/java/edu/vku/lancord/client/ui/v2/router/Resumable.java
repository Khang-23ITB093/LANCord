package edu.vku.lancord.client.ui.v2.router;

/**
 * Controller nhận thông báo khi {@link ViewRouter#pop()} quay lại màn hình này.
 */
public interface Resumable {
    void onResume();
}
