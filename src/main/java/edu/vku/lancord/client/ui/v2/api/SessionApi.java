package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.User;

import java.util.function.Consumer;

/**
 * Authentication and session lifecycle service.
 * All callbacks run on the JavaFX Application Thread.
 */
public interface SessionApi {
    void signIn(String username, String password, Consumer<Boolean> onSuccess, Consumer<String> onError);
    void signUp(String username, String displayName, String password, Consumer<Boolean> onSuccess, Consumer<String> onError);
    void requestPasswordReset(String username, Consumer<String> onMaskedEmailSent, Consumer<String> onError);
    void checkPasswordResetCode(String username, String code, Consumer<Boolean> onSuccess, Consumer<String> onError);
    void verifyPasswordReset(String username, String code, String newPassword, Consumer<Boolean> onSuccess, Consumer<String> onError);
    void signOut(Runnable onComplete);
    User getCurrentUser();
}
