module edu.vku.lancord {
    // Core Java modules
    requires java.sql;
    requires java.desktop;
    requires java.prefs;

    // JavaFX modules - explicit to prevent visibility errors
    requires javafx.base;
    requires javafx.graphics;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires javafx.swing;

    // Third-party
    requires atlantafx.base;
    requires com.fasterxml.jackson.core;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.annotation;
    requires jbcrypt;
    requires webcam.capture;

    // ─── Client packages ───────────────────────────────────────────────────────
    exports edu.vku.lancord.client;
    opens  edu.vku.lancord.client to javafx.fxml;

    exports edu.vku.lancord.client.ui;
    opens  edu.vku.lancord.client.ui to javafx.fxml;

    exports edu.vku.lancord.client.ui.components;
    opens  edu.vku.lancord.client.ui.components to javafx.fxml;

    // Không có FXML nào trong package này (chỉ còn TCPConnection) nên không cần opens.
    exports edu.vku.lancord.client.network;

    // ─── Server packages ───────────────────────────────────────────────────────
    exports edu.vku.lancord.server;
    exports edu.vku.lancord.server.core;
    exports edu.vku.lancord.server.db;

    // Server console (FXML) — FXML loader cần quyền phản chiếu vào package này.
    exports edu.vku.lancord.server.ui;
    opens  edu.vku.lancord.server.ui to javafx.fxml;

    // ─── Common packages ───────────────────────────────────────────────────────
    exports edu.vku.lancord.common.model;
    opens  edu.vku.lancord.common.model to com.fasterxml.jackson.databind;

    exports edu.vku.lancord.common.protocol;
    opens  edu.vku.lancord.common.protocol to com.fasterxml.jackson.databind;
}