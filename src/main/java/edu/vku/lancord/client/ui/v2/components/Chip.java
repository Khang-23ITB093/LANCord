package edu.vku.lancord.client.ui.v2.components;

import javafx.scene.control.Label;

public class Chip extends Label {
    public enum Variant {
        NEUTRAL("chip-neutral"),
        SUCCESS("chip-success"),
        PENDING("chip-pending"),
        OWNER("chip-owner"),
        ADMIN("chip-admin");

        public final String styleClass;
        Variant(String styleClass) { this.styleClass = styleClass; }
    }

    public Chip() {
        this("", Variant.NEUTRAL);
    }

    public Chip(String text) {
        this(text, Variant.NEUTRAL);
    }

    public Chip(String text, Variant variant) {
        super(text);
        getStyleClass().add("chip");
        setVariant(variant);
    }

    public void setVariant(Variant variant) {
        for (Variant v : Variant.values()) {
            getStyleClass().remove(v.styleClass);
        }
        if (variant != null) {
            getStyleClass().add(variant.styleClass);
        }
    }
}
