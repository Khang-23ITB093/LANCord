package edu.vku.lancord.client.ui.v2.app;

import atlantafx.base.theme.PrimerLight;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/**
 * Vòng đời scene của client v2: font + stylesheet + chuyển giữa Auth và App.
 *
 * <p>Đây là chỗ sửa gốc lỗi "chạy app chỉ thấy bản có sẵn": trước đây entry point gán
 * {@code MockData.CURRENT_USER} rồi nạp thẳng AppShell, bỏ qua đăng nhập và không mở socket.</p>
 */
public final class AppBootstrap {

    private static final String FONT_DIR = "/fonts/BeVietnamPro-";

    private static Stage stage;
    private static Scene scene;
    private static Object rootController;

    private AppBootstrap() {
    }

    public static void boot(Stage primaryStage) {
        stage = primaryStage;
        loadFonts();

        scene = new Scene(new javafx.scene.layout.StackPane(), 1280, 800);
        applyStylesheets(scene);

        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(640);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(event -> {
            disposeRootController();
            ConnectionManager.close();
        });

        showAuth();
        primaryStage.show();
    }

    /** Màn đăng nhập (mặc định của app). */
    public static void showAuth() {
        setRoot(Route.AUTH_SHELL, "LANCord — Sign in");
    }

    /** Vào app sau khi LOGIN thành công. */
    public static void showApp() {
        setRoot(Route.APP_SHELL, "LANCord");
    }

    /** Đăng xuất: đóng socket, xoá state, về màn đăng nhập. */
    public static void signOut() {
        disposeRootController();
        ConnectionManager.close();
        showAuth();
    }

    private static void disposeRootController() {
        if (rootController instanceof Disposable d) {
            try {
                d.onDispose();
            } catch (Exception e) {
                System.err.println("[AppBootstrap] Lỗi giải phóng controller: " + e.getMessage());
            }
        }
        rootController = null;
    }

    private static void setRoot(Route route, String title) {
        if (scene == null) {
            throw new IllegalStateException("AppBootstrap.boot() chưa được gọi");
        }
        URL url = AppBootstrap.class.getResource(route.fxmlPath);
        if (url == null) {
            throw new IllegalStateException("Không tìm thấy FXML: " + route.fxmlPath);
        }
        try {
            disposeRootController();
            FXMLLoader loader = new FXMLLoader(url);
            Parent root = loader.load();
            rootController = loader.getController();
            scene.setRoot(root);
            stage.setTitle(title);
        } catch (IOException e) {
            throw new IllegalStateException("Không nạp được màn " + route + ": " + e.getMessage(), e);
        }
    }

    public static void applyStylesheets(Scene target) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        addStylesheet(target, "/edu/vku/lancord/client/ui/v2/theme/tokens.css");
        addStylesheet(target, "/edu/vku/lancord/client/ui/v2/theme/zalo-light.css");
        addStylesheet(target, "/edu/vku/lancord/client/ui/v2/theme/components.css");
    }

    private static void addStylesheet(Scene target, String path) {
        URL url = AppBootstrap.class.getResource(path);
        if (url == null) {
            System.err.println("[AppBootstrap] Thiếu stylesheet: " + path);
            return;
        }
        target.getStylesheets().add(url.toExternalForm());
    }

    public static void loadFonts() {
        for (String style : new String[]{"Regular", "Medium", "SemiBold", "Bold"}) {
            try (InputStream is = AppBootstrap.class.getResourceAsStream(FONT_DIR + style + ".ttf")) {
                if (is == null) {
                    System.err.println("[AppBootstrap] Thiếu font BeVietnamPro-" + style + ".ttf (dùng font hệ thống)");
                    continue;
                }
                Font.loadFont(is, 13);
            } catch (IOException e) {
                System.err.println("[AppBootstrap] Lỗi nạp font " + style + ": " + e.getMessage());
            }
        }
    }

    public static Stage getStage() {
        return stage;
    }

    public static Scene getScene() {
        return scene;
    }
}
