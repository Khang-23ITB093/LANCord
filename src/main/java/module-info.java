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

    // ─── Client UI v2 packages ─────────────────────────────────────────────────
    exports edu.vku.lancord.client.ui.v2.api;
    exports edu.vku.lancord.client.ui.v2.auth;
    exports edu.vku.lancord.client.ui.v2.components;
    exports edu.vku.lancord.client.ui.v2.dev;
    exports edu.vku.lancord.client.ui.v2.dialogs;
    exports edu.vku.lancord.client.ui.v2.mock;
    exports edu.vku.lancord.client.ui.v2.net;
    exports edu.vku.lancord.client.ui.v2.overlays;
    exports edu.vku.lancord.client.ui.v2.pages.account;
    exports edu.vku.lancord.client.ui.v2.pages.chat;
    exports edu.vku.lancord.client.ui.v2.pages.friends;
    exports edu.vku.lancord.client.ui.v2.pages.groups;
    exports edu.vku.lancord.client.ui.v2.pages.notifications;
    exports edu.vku.lancord.client.ui.v2.pages.welcome;
    exports edu.vku.lancord.client.ui.v2.router;
    exports edu.vku.lancord.client.ui.v2.shell;
    exports edu.vku.lancord.client.ui.v2.shell.rail;
    exports edu.vku.lancord.client.ui.v2.shell.sidebar;
    exports edu.vku.lancord.client.ui.v2.state;

    opens edu.vku.lancord.client.ui.v2.auth to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.components to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.dev to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.dialogs to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.overlays to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.pages.account to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.pages.chat to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.pages.friends to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.pages.groups to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.pages.notifications to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.pages.welcome to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.router to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.shell to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.shell.rail to javafx.fxml;
    opens edu.vku.lancord.client.ui.v2.shell.sidebar to javafx.fxml;

    // Không có FXML nào trong package này (chỉ còn TCPConnection) nên không cần opens.
    exports edu.vku.lancord.client.network;

    // ─── Server packages ───────────────────────────────────────────────────────
    exports edu.vku.lancord.server;
    exports edu.vku.lancord.server.core;
    exports edu.vku.lancord.server.db;
    exports edu.vku.lancord.server.mail;
    exports edu.vku.lancord.server.observe;

    // Server console (FXML) — FXML loader cần quyền phản chiếu vào package này.
    exports edu.vku.lancord.server.ui;
    opens  edu.vku.lancord.server.ui to javafx.fxml;

    // ─── Common packages ───────────────────────────────────────────────────────
    exports edu.vku.lancord.common.model;
    opens  edu.vku.lancord.common.model to com.fasterxml.jackson.databind;

    exports edu.vku.lancord.common.protocol;
    opens  edu.vku.lancord.common.protocol to com.fasterxml.jackson.databind;
}