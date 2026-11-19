package edu.vku.lancord.client.ui.v2.components;

import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class StatusDot extends Circle {
    public StatusDot() {
        this(5.0);
    }

    public StatusDot(double radius) {
        super(radius);
        getStyleClass().add("status-dot");
        setStroke(Color.WHITE);
        setStrokeWidth(2.0);
        setOnline(false);
    }

    public void setOnline(boolean online) {
        setFill(online ? Color.web("#18A957") : Color.web("#9AA0AA"));
    }

    public void setBusy(boolean busy) {
        setFill(busy ? Color.web("#F5325B") : Color.web("#9AA0AA"));
    }
}
