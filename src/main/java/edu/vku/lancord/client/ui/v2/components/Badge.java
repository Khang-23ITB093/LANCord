package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

import java.io.IOException;

public class Badge extends StackPane {
    @FXML private Label countLabel;
    @FXML private Circle dotCircle;

    private boolean dotOnly = false;
    private int count = 0;

    public Badge() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/badge.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load badge.fxml", e);
        }
        // Badge nằm đè lên nút điều hướng: không được nuốt chuột, nếu không người dùng
        // bấm vào "Chats" mà không mở được khi có số chưa đọc.
        setMouseTransparent(true);
        setPickOnBounds(false);
        setCount(0);
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
        if (count <= 0) {
            setVisible(false);
            setManaged(false);
            return;
        }
        setVisible(true);
        setManaged(true);
        if (dotOnly) {
            dotCircle.setVisible(true);
            countLabel.setVisible(false);
        } else {
            dotCircle.setVisible(false);
            countLabel.setVisible(true);
            countLabel.setText(count > 99 ? "99+" : String.valueOf(count));
        }
    }

    public void setDotOnly(boolean dotOnly) {
        this.dotOnly = dotOnly;
    }
}
