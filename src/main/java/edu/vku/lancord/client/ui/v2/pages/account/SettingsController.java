package edu.vku.lancord.client.ui.v2.pages.account;

import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.Chip;
import edu.vku.lancord.client.ui.v2.components.ConfirmDialog;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Resumable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ProfileView;
import edu.vku.lancord.common.model.User;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Cài đặt 3 pane: Profile (đổi tên thật), Security (email/mật khẩu), Preferences.
 */
public class SettingsController implements Initializable, Disposable, Resumable {

    @FXML private IconButton backBtn;
    @FXML private ToggleGroup tabsGroup;
    @FXML private ToggleButton tabProfile;
    @FXML private ToggleButton tabSecurity;
    @FXML private ToggleButton tabPreferences;

    @FXML private VBox paneProfile;
    @FXML private VBox paneSecurity;
    @FXML private VBox panePreferences;

    @FXML private AvatarView avatarBig;
    @FXML private Button changePhotoBtn;
    @FXML private TextField displayNameField;
    @FXML private TextField usernameField;
    @FXML private Label profileEmailLabel;
    @FXML private Chip profileEmailChip;
    @FXML private Button saveProfileBtn;

    @FXML private Label securityEmailLabel;
    @FXML private Chip securityEmailChip;
    @FXML private Button changeEmailBtn;
    @FXML private Button changePasswordBtn;
    @FXML private Button sendResetBtn;

    @FXML private CheckBox toastCheck;
    @FXML private CheckBox soundCheck;
    @FXML private CheckBox compactCheck;
    @FXML private Label serverIpLabel;
    @FXML private Label serverPortLabel;
    @FXML private Button signOutBtn;

    private final javafx.beans.value.ChangeListener<User> userChangeListener = (obs, ov, nv) -> renderUser();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().pop();
            }
        });

        avatarBig.setSize(AvatarView.Size.XL);
        tabsGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> switchTab(newVal));

        renderUser();
        AppState.getInstance().currentUserProperty().addListener(userChangeListener);
        loadProfileDetails();

        changePhotoBtn.setOnAction(e -> pickAvatar());
        saveProfileBtn.setOnAction(e -> saveProfile());
        changeEmailBtn.setOnAction(e -> push(Route.ADD_EMAIL));
        changePasswordBtn.setOnAction(e -> push(Route.CHANGE_PASSWORD));
        sendResetBtn.setOnAction(e -> sendResetCode());
        signOutBtn.setOnAction(e -> confirmSignOut());

        serverIpLabel.setText(edu.vku.lancord.client.ui.v2.app.ServerConfig.getHost() + ":" +
                edu.vku.lancord.client.ui.v2.app.ServerConfig.getPort());
        serverPortLabel.setText("TCP " + edu.vku.lancord.client.ui.v2.app.ServerConfig.getPort());
        soundCheck.setDisable(true);

        applyRequestedTab();
    }

    private void renderUser() {
        User user = AppState.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        String name = user.getDisplayName() != null ? user.getDisplayName() : user.getUsername();
        avatarBig.setUser(user.getId(), name, user.getAvatarPath());
        displayNameField.setText(name);
        usernameField.setText(user.getUsername());
        profileEmailLabel.setText("No email linked");
        securityEmailLabel.setText("No email linked");
        profileEmailChip.setText("Missing");
        profileEmailChip.setVariant(Chip.Variant.NEUTRAL);
        if (securityEmailChip != null) {
            securityEmailChip.setText("Missing");
            securityEmailChip.setVariant(Chip.Variant.NEUTRAL);
        }
        if (user instanceof ProfileView profile) {
            applyEmail(profile);
        }
    }

    private void applyEmail(ProfileView profile) {
        boolean hasEmail = profile.getEmail() != null && !profile.getEmail().isBlank();
        String email = hasEmail ? profile.getEmail() : "No email linked";
        profileEmailLabel.setText(email);
        securityEmailLabel.setText(email);
        String chipText;
        Chip.Variant chipVariant;
        if (hasEmail && profile.isEmailVerified()) {
            chipText = "Verified";
            chipVariant = Chip.Variant.SUCCESS;
        } else if (hasEmail) {
            chipText = "Not verified";
            chipVariant = Chip.Variant.PENDING;
        } else {
            chipText = "Missing";
            chipVariant = Chip.Variant.NEUTRAL;
        }
        profileEmailChip.setText(chipText);
        profileEmailChip.setVariant(chipVariant);
        if (securityEmailChip != null) {
            securityEmailChip.setText(chipText);
            securityEmailChip.setVariant(chipVariant);
        }
    }

    private void loadProfileDetails() {
        BackendProvider.profile().loadProfile(profile -> {
            if (profile == null) {
                return;
            }
            applyEmail(profile);
            if (profile.getDisplayName() != null) {
                displayNameField.setText(profile.getDisplayName());
            }
            avatarBig.setUser(profile.getId(), profile.getDisplayName(), profile.getAvatarPath());
        });
    }

    private void saveProfile() {
        String name = displayNameField.getText() == null ? "" : displayNameField.getText().trim();
        if (name.isEmpty()) {
            ToastLayer.show(Toast.Kind.ERROR, "Profile", "Display name cannot be empty");
            return;
        }
        saveProfileBtn.setDisable(true);
        BackendProvider.profile().updateProfile(name, null, profile -> {
            saveProfileBtn.setDisable(false);
            User user = AppState.getInstance().getCurrentUser();
            if (user != null) {
                user.setDisplayName(profile.getDisplayName());
            }
            avatarBig.setUser(profile.getId(), profile.getDisplayName(), profile.getAvatarPath());
            ToastLayer.show(Toast.Kind.SUCCESS, "Profile updated", "Display name saved");
        }, err -> {
            saveProfileBtn.setDisable(false);
            ToastLayer.show(Toast.Kind.ERROR, "Profile", err);
        });
    }

    /** Chọn ảnh → center-crop 1:1 256×256 → xem trước. Upload ảnh sẽ bật ở bước sau (cần file service). */
    private void pickAvatar() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose avatar");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(backBtn.getScene().getWindow());
        if (file == null) {
            return;
        }
        if (file.length() > 2L * 1024 * 1024) {
            ToastLayer.show(Toast.Kind.ERROR, "Avatar", "Image must be 2 MB or smaller");
            return;
        }
        try {
            BufferedImage source = ImageIO.read(file);
            if (source == null) {
                ToastLayer.show(Toast.Kind.ERROR, "Avatar", "Unsupported image format");
                return;
            }
            BufferedImage cropped = centerCropSquare(source, 256);
            avatarBig.setImage(SwingFXUtils.toFXImage(cropped, null));

            // Lưu PNG 256×256 → upload → AVATAR_SET để server lưu đường dẫn.
            java.nio.file.Path local = edu.vku.lancord.client.ui.v2.app.FileStore.avatarDir()
                    .resolve("avatar-" + System.currentTimeMillis() + ".png");
            ImageIO.write(cropped, "png", local.toFile());

            User me = AppState.getInstance().getCurrentUser();
            String displayName = me == null ? "me" : me.getDisplayName();
            edu.vku.lancord.client.ui.v2.app.AvatarCache.put(displayName, local);

            int myId = me == null ? 0 : me.getId();
            changePhotoBtn.setDisable(true);
            BackendProvider.file().upload(local.toFile(), "DM", myId,
                    meta -> {
                        edu.vku.lancord.client.ui.v2.app.AvatarRegistry.seedLocalFile(
                                myId, displayName, "avatar-file:" + meta.getId(), local);
                        BackendProvider.backend().setAvatarFile(meta.getId(),
                                profile -> {
                                    changePhotoBtn.setDisable(false);
                                    edu.vku.lancord.client.ui.v2.app.AvatarCache.put(displayName, local);
                                    avatarBig.setUser(myId, displayName, profile.getAvatarPath());
                                    ToastLayer.show(Toast.Kind.SUCCESS, "Avatar", "Avatar updated");
                                },
                                err -> {
                                    changePhotoBtn.setDisable(false);
                                    ToastLayer.show(Toast.Kind.ERROR, "Avatar", err);
                                });
                    },
                    err -> {
                        changePhotoBtn.setDisable(false);
                        ToastLayer.show(Toast.Kind.ERROR, "Avatar", err);
                    });
        } catch (Exception e) {
            changePhotoBtn.setDisable(false);
            ToastLayer.show(Toast.Kind.ERROR, "Avatar", "Cannot read image: " + e.getMessage());
        }
    }

    private void sendResetCode() {
        User user = AppState.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        sendResetBtn.setDisable(true);
        BackendProvider.session().requestPasswordReset(user.getUsername(),
                masked -> {
                    sendResetBtn.setDisable(false);
                    ToastLayer.show(Toast.Kind.INFO, "Password recovery", "Code sent to " + masked);
                },
                err -> {
                    sendResetBtn.setDisable(false);
                    ToastLayer.show(Toast.Kind.ERROR, "Password recovery", err);
                });
    }

    private void confirmSignOut() {
        boolean confirmed = ConfirmDialog.show(backBtn.getScene().getWindow(), "Sign out",
                "Are you sure you want to sign out of LANCord?", "Sign out", true).orElse(false);
        if (confirmed) {
            AppBootstrap.signOut();
        }
    }

    private void push(Route route) {
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().push(route, null);
        }
    }

    private void applyRequestedTab() {
        String banner = AppState.getInstance().getBannerMessage();
        if (banner != null && banner.startsWith("settings:")) {
            String pane = banner.substring("settings:".length());
            if ("security".equalsIgnoreCase(pane)) {
                tabSecurity.setSelected(true);
            } else if ("preferences".equalsIgnoreCase(pane)) {
                tabPreferences.setSelected(true);
            }
            AppState.getInstance().setBannerMessage(null);
        }
    }

    public void selectProfileTab() { tabProfile.setSelected(true); }
    public void selectSecurityTab() { tabSecurity.setSelected(true); }
    public void selectPreferencesTab() { tabPreferences.setSelected(true); }

    private void switchTab(Toggle selected) {
        setPane(paneProfile, selected == tabProfile);
        setPane(paneSecurity, selected == tabSecurity);
        setPane(panePreferences, selected == tabPreferences);
    }

    private void setPane(VBox pane, boolean visible) {
        pane.setVisible(visible);
        pane.setManaged(visible);
    }

    /** Center-crop 1:1 rồi scale về {@code targetSize}. */
    public static BufferedImage centerCropSquare(BufferedImage source, int targetSize) {
        if (source == null) {
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        int min = Math.min(width, height);
        int x = (width - min) / 2;
        int y = (height - min) / 2;
        BufferedImage square = source.getSubimage(x, y, min, min);
        BufferedImage scaled = new BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(square, 0, 0, targetSize, targetSize, null);
        g.dispose();
        return scaled;
    }

    @Override
    public void onResume() {
        AppState.getInstance().currentUserProperty().removeListener(userChangeListener);
        AppState.getInstance().currentUserProperty().addListener(userChangeListener);
        renderUser();
    }

    @Override
    public void onDispose() {
        AppState.getInstance().currentUserProperty().removeListener(userChangeListener);
    }
}
