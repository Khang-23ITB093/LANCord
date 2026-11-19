package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.ChannelItem;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.io.IOException;

public class RoomRow extends HBox {
    @FXML private StackPane accentBar;
    @FXML private StackPane iconHost;
    @FXML private Label nameLabel;
    @FXML private Label countLabel;

    private ChannelItem room;
    private boolean active;

    public RoomRow() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/room-row.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load room-row.fxml", e);
        }
        updateVisuals();
    }

    public void setRoom(ChannelItem room, Runnable onClick) {
        this.room = room;
        nameLabel.setText(room.getName());
        int count = room.getMemberCount();
        if (count > 0) {
            countLabel.setText(count + " ●");
            countLabel.setStyle("-fx-text-fill: -zc-success; -fx-font-weight: 600; -fx-font-size: 11px;");
        } else {
            countLabel.setText("Empty");
            countLabel.setStyle("-fx-text-fill: -zc-ink-4; -fx-font-size: 11px;");
        }
        if (onClick != null) {
            setOnMouseClicked(e -> onClick.run());
        }
        updateVisuals();
    }

    public void setActive(boolean active) {
        this.active = active;
        accentBar.setVisible(active);
        accentBar.setManaged(active);
        if (active) {
            if (!getStyleClass().contains("channel-active")) {
                getStyleClass().add("channel-active");
            }
        } else {
            getStyleClass().remove("channel-active");
        }
        updateVisuals();
    }

    private void updateVisuals() {
        Color c = active ? Color.web("#0068FF") : (room != null && room.getMemberCount() > 0 ? Color.web("#10B981") : Color.web("#6B7280"));
        iconHost.getChildren().setAll(Icon.of("mic", 16.0, c));
    }

    public ChannelItem getRoom() {
        return room;
    }
}
