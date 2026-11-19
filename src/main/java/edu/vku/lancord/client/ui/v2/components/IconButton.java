package edu.vku.lancord.client.ui.v2.components;

import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

public class IconButton extends Button {
    private String iconName;
    private double iconSize = 18.0;

    public IconButton() {
        getStyleClass().addAll("icon-btn");
    }

    public IconButton(String iconName, String accessibleText, Runnable action) {
        this();
        this.iconName = iconName;
        setAccessibleText(accessibleText);
        updateGraphic(false);
        if (action != null) {
            setOnAction(e -> action.run());
        }
    }

    public void setIcon(String iconName, double size) {
        this.iconName = iconName;
        this.iconSize = size;
        updateGraphic(false);
    }

    public void setIcon(String iconName, double size, Color color) {
        this.iconName = iconName;
        this.iconSize = size;
        if (iconName != null) {
            SVGPath svg = Icon.of(iconName, iconSize, color != null ? color : Color.web("#6B7280"));
            setGraphic(svg);
        }
    }

    public void setActive(boolean active) {
        updateGraphic(active);
    }

    private void updateGraphic(boolean active) {
        if (iconName != null) {
            Color color = active ? Color.web("#0068FF") : Color.web("#6B7280");
            SVGPath svg = Icon.of(iconName, iconSize, color);
            setGraphic(svg);
        }
    }
}
