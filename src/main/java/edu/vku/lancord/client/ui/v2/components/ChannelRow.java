package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.ChannelItem;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.io.IOException;

public class ChannelRow extends HBox {
    @FXML private StackPane accentBar;
    @FXML private StackPane iconHost;
    @FXML private Label nameLabel;
    @FXML private StackPane badgeHost;

    private ChannelItem channel;
    private boolean active;

    public ChannelRow() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/channel-row.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load channel-row.fxml", e);
        }
        updateVisuals();
    }

    public void setChannel(ChannelItem channel, Runnable onClick) {
        this.channel = channel;
        nameLabel.setText("# " + channel.getName());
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
        Color c = active ? Color.web("#0068FF") : Color.web("#6B7280");
        iconHost.getChildren().setAll(Icon.of("hash", 16.0, c));
    }

    public ChannelItem getChannel() {
        return channel;
    }
}
