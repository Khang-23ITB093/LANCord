package edu.vku.lancord.client;

import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Entry point của client UI v2.
 *
 * <p>Luôn bắt đầu ở màn đăng nhập. Chỉ sau khi server trả {@code LOGIN_RESP} thành công
 * mới vào {@code app-shell}. Không còn chế độ "preview" gán sẵn user giả.</p>
 */
public class ClientV2App extends Application {

    @Override
    public void start(Stage stage) {
        System.setProperty("lancord.ui", "v2");
        AppBootstrap.boot(stage);
    }

    private String resolveShotTarget() {
        return null;
    }

    @Override
    public void stop() {
        ConnectionManager.close();
    }

    public static void main(String[] args) {
        System.setProperty("lancord.ui", "v2");
        launch(args);
    }
}
