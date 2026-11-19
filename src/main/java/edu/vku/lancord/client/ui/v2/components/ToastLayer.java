package edu.vku.lancord.client.ui.v2.components;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ToastLayer extends StackPane {
    private static ToastLayer activeInstance;

    private final VBox toastBox = new VBox(8);

    public ToastLayer() {
        setPickOnBounds(false);
        toastBox.setPickOnBounds(false);
        toastBox.setAlignment(Pos.BOTTOM_RIGHT);
        toastBox.setPadding(new Insets(0, 24, 24, 0));
        StackPane.setAlignment(toastBox, Pos.BOTTOM_RIGHT);
        getChildren().add(toastBox);
        activeInstance = this;
    }

    public static void show(Toast.Kind kind, String title, String detail) {
        show(kind, title, detail, null);
    }

    public static void show(Toast.Kind kind, String title, String detail, Runnable onClick) {
        Platform.runLater(() -> {
            if (activeInstance != null) {
                activeInstance.display(kind, title, detail, onClick);
            }
        });
    }

    private void display(Toast.Kind kind, String title, String detail, Runnable onClick) {
        final Toast[] toastRef = new Toast[1];
        toastRef[0] = new Toast(kind, title, detail, onClick, () -> {
            Platform.runLater(() -> toastBox.getChildren().remove(toastRef[0]));
        });
        toastBox.getChildren().add(toastRef[0]);
    }
}
