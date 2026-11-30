package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.ProfileView;

import java.util.function.Consumer;

/**
 * Account profile and security management service.
 * All callbacks run on the JavaFX Application Thread.
 */
public interface ProfileApi {
    void loadProfile(Consumer<ProfileView> done);
    void updateProfile(String displayName, String avatarPath, Consumer<ProfileView> done, Consumer<String> onError);
    void requestEmailBind(String email, Consumer<String> onMaskedEmailSent, Consumer<String> onError);
    void verifyEmailBind(String code, Consumer<ProfileView> done, Consumer<String> onError);
    void requestCurrentEmailVerification(Consumer<String> onMaskedEmailSent, Consumer<String> onError);
    void verifyCurrentEmailCode(String code, Runnable onVerified, Consumer<String> onError);
    void requestPasswordChange(String currentPassword, Consumer<String> onMaskedEmailSent, Consumer<String> onError);
    void changePassword(String currentPassword, String code, String newPassword, Consumer<Boolean> done, Consumer<String> onError);
}
