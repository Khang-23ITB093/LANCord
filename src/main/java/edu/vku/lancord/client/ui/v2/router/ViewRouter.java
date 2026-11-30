package edu.vku.lancord.client.ui.v2.router;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.Deque;

public class ViewRouter {
    private static ViewRouter mainRouter;

    public static void setMainRouter(ViewRouter router) {
        mainRouter = router;
    }

    public static ViewRouter getMainRouter() {
        return mainRouter;
    }

    private static class Entry {
        final Route route;
        final Node node;
        final Object controller;
        final RouteArgs args;

        Entry(Route route, Node node, Object controller, RouteArgs args) {
            this.route = route;
            this.node = node;
            this.controller = controller;
            this.args = args;
        }
    }

    private final StackPane host;
    private final Deque<Entry> stack = new ArrayDeque<>();

    public ViewRouter(StackPane host) {
        this.host = host;
    }

    public void navigate(Route route, RouteArgs args) {
        Platform.runLater(() -> {
            disposeCurrent();
            stack.clear();
            loadAndDisplay(route, args, false);
        });
    }

    public void push(Route route, RouteArgs args) {
        Platform.runLater(() -> {
            disposeCurrent();
            loadAndDisplay(route, args, true);
        });
    }

    public void pop() {
        Platform.runLater(() -> {
            if (stack.size() <= 1) {
                return;
            }
            disposeCurrent();
            stack.pop();
            Entry previous = stack.peek();
            if (previous != null) {
                host.getChildren().setAll(previous.node);
                if (previous.controller instanceof Resumable r) {
                    r.onResume();
                }
            }
        });
    }

    public Route getCurrentRoute() {
        Entry top = stack.peek();
        return top != null ? top.route : null;
    }

    public Object getCurrentController() {
        Entry top = stack.peek();
        return top != null ? top.controller : null;
    }

    private void disposeCurrent() {
        Entry current = stack.peek();
        if (current != null && current.controller instanceof Disposable d) {
            try {
                d.onDispose();
            } catch (Exception ignored) {
            }
        }
    }

    private void loadAndDisplay(Route route, RouteArgs args, boolean pushToStack) {
        try {
            URL url = getClass().getResource(route.fxmlPath);
            if (url == null) {
                throw new IllegalStateException("FXML not found: " + route.fxmlPath);
            }
            FXMLLoader loader = new FXMLLoader(url);
            Node node = loader.load();
            Object controller = loader.getController();

            Entry entry = new Entry(route, node, controller, args != null ? args : RouteArgs.EMPTY);
            if (pushToStack) {
                stack.push(entry);
            } else {
                stack.clear();
                stack.push(entry);
            }
            host.getChildren().setAll(node);
        } catch (IOException e) {
            throw new RuntimeException("Failed to navigate to route: " + route, e);
        }
    }
}
