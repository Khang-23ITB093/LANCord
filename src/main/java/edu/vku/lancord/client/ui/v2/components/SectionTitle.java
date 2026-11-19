package edu.vku.lancord.client.ui.v2.components;

import javafx.scene.control.Label;

public class SectionTitle extends Label {
    public SectionTitle() {
        this("");
    }

    public SectionTitle(String text) {
        super(text);
        getStyleClass().addAll("t-micro");
        setStyle("-fx-text-fill: -zc-ink-3; -fx-padding: 8px 16px 4px 16px; -fx-font-weight: bold;");
    }
}
