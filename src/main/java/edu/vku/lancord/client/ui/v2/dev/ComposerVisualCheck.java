package edu.vku.lancord.client.ui.v2.dev;

import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextArea;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Công cụ kiểm thử trực quan độc lập cho {@link MessageComposer} giao diện Zalo 2 tầng:
 * kiểm tra ẩn text gốc (opacity=0), con trỏ caret hiển thị rõ (stroke != transparent),
 * khung composer giãn thật sự theo nhiều dòng (không đẩy chữ chạy lên), không có scrollbar giả,
 * và chụp ảnh PNG ra {@code build/ui-shots/} để nghiệm thu bằng mắt.
 */
public final class ComposerVisualCheck {

    private ComposerVisualCheck() {
    }

    public static void main(String[] args) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicInteger failures = new AtomicInteger();

        Platform.startup(() -> {
            try {
                AppBootstrap.loadFonts();
                Stage stage = new Stage();
                VBox root = new VBox(0);
                root.setStyle("-fx-background-color: #E8ECF1;");

                Region fakeThread = new Region();
                VBox.setVgrow(fakeThread, Priority.ALWAYS);

                MessageComposer composer = new MessageComposer();
                composer.setPlaceholder("Nhập tin nhắn tới Võ Quốc Khang...");
                root.getChildren().addAll(fakeThread, composer);

                Scene scene = new Scene(root, 780, 420);
                AppBootstrap.applyStylesheets(scene);
                stage.setScene(scene);
                stage.show();

                java.nio.file.Path outDir = Paths.get("build", "ui-shots");
                Files.createDirectories(outDir);

                runCase(composer, scene, outDir.resolve("composer-check-1-empty.png"), "", failures, false, false);
                runCase(composer, scene, outDir.resolve("composer-check-2-emoji.png"),
                        "😁😁😁 Xin chào ❤️🚀", failures, true, false);
                runCase(composer, scene, outDir.resolve("composer-check-3-multiline.png"),
                        "Dòng 1 có emoji 😀🎉\nDòng 2 gõ tiếng Việt có dấu\nDòng 3 kết thúc 👍", failures, true, true);
                runCase(composer, scene, outDir.resolve("composer-check-4-scroll.png"),
                        "Dòng 1 😀\nDòng 2 😂\nDòng 3 😍\nDòng 4 🔥\nDòng 5 🚀\nDòng 6 ❤️\nDòng 7 cuối cùng\nDòng 8 dài hơn nữa",
                        failures, true, true);

                stage.close();
            } catch (Exception e) {
                e.printStackTrace();
                failures.incrementAndGet();
            } finally {
                done.countDown();
            }
        });

        if (!done.await(20, TimeUnit.SECONDS)) {
            System.err.println("FAIL ComposerVisualCheck timeout");
            System.exit(1);
        }
        System.out.println("== ComposerVisualCheck failures: " + failures.get() + " ==");
        Platform.exit();
        System.exit(failures.get() == 0 ? 0 : 1);
    }

    private static void runCase(MessageComposer composer, Scene scene, java.nio.file.Path outPath,
                                String content, AtomicInteger failures,
                                boolean expectText, boolean expectTall) throws Exception {
        TextArea ta = composer.getTextAreaForTest();
        TextFlow flow = composer.getEmojiOverlayForTest();

        ta.setText(content);
        ta.requestFocus();
        ta.positionCaret(content.length());
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        composer.layoutNowForTest();
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        composer.layoutNowForTest();
        scene.getRoot().layout();

        double taH = ta.getHeight();
        double composerH = composer.getHeight();
        double scrollTop = ta.getScrollTop();
        double clipYInScene = flow.getParent().localToScene(0, 0).getY();
        double clipBottomInScene = flow.getParent().localToScene(0, ((Region) flow.getParent()).getHeight()).getY();
        double barYInScene = composer.getInputBarForTest().localToScene(0, 0).getY();
        double barBottomInScene = composer.getInputBarForTest().localToScene(0, composer.getInputBarForTest().getHeight()).getY();

        // 1. Check original TextArea .text is hidden via opacity=0 (not visible)
        for (Node n : ta.lookupAll(".text")) {
            if (n instanceof Text t) {
                boolean hiddenByOpacity = t.getOpacity() <= 0.05;
                boolean hiddenByFill = t.getFill() instanceof Color c && c.getOpacity() <= 0.05;
                if (!hiddenByOpacity && !hiddenByFill) {
                    System.err.println("FAIL [" + outPath.getFileName() + "] TextArea .text is still visible! opacity="
                            + t.getOpacity() + " fill=" + t.getFill());
                    failures.incrementAndGet();
                }
            }
        }

        // 2. Check Caret Path exists and has visible stroke (not transparent!)
        int visibleCarets = 0;
        double caretSceneX = Double.NaN;
        double caretSceneY = Double.NaN;
        for (Node n : ta.lookupAll(".content *")) {
            if (n instanceof javafx.scene.shape.Path p && !(n instanceof Text)) {
                if (p.getStroke() instanceof Color c && c.getOpacity() > 0.5) {
                    visibleCarets++;
                    javafx.geometry.Bounds b = p.localToScene(p.getBoundsInLocal());
                    caretSceneX = b.getMinX();
                    caretSceneY = b.getMinY();
                }
            }
        }
        double dx = Double.NaN;
        double dy = Double.NaN;
        if (!flow.getChildren().isEmpty() && !Double.isNaN(caretSceneX)) {
            Node lastChild = flow.getChildren().get(flow.getChildren().size() - 1);
            javafx.geometry.Bounds lb = lastChild.localToScene(lastChild.getBoundsInLocal());
            dx = caretSceneX - lb.getMaxX();
            dy = caretSceneY - lb.getMinY();
        }
        if (visibleCarets == 0) {
            System.err.println("FAIL [" + outPath.getFileName() + "] Caret Path is missing or transparent!");
            failures.incrementAndGet();
        }

        // 3. Check single vs multi-line expansion & no scrollTop drift on 1-3 lines
        if (!expectTall) {
            for (Node n : ta.lookupAll(".scroll-bar")) {
                if (n instanceof ScrollBar sb && sb.isVisible()) {
                    System.err.println("FAIL [" + outPath.getFileName() + "] Unexpected scrollbar visible on single line!");
                    failures.incrementAndGet();
                }
            }
            if (taH > 40.0) {
                System.err.println("FAIL [" + outPath.getFileName() + "] Single-line TextArea expanded while typing: " + taH);
                failures.incrementAndGet();
            }
            if (scrollTop > 0.5) {
                System.err.println("FAIL [" + outPath.getFileName() + "] Single-line scrolled vertically: " + scrollTop);
                failures.incrementAndGet();
            }
        } else {
            if (taH <= 66.0) {
                System.err.println("FAIL [" + outPath.getFileName() + "] Multi-line TextArea did not expand: " + taH);
                failures.incrementAndGet();
            }
            if (taH < 142.0 && scrollTop > 1.0) {
                System.err.println("FAIL [" + outPath.getFileName() + "] 3-line editor scrolled instead of expanding! scrollTop=" + scrollTop);
                failures.incrementAndGet();
            }
        }

        // 4. Check overlayClipPane is strictly inside inputBar bounds vertically
        if (expectText && (clipYInScene < barYInScene - 1.0 || clipBottomInScene > barBottomInScene + 1.0)) {
            System.err.println("FAIL [" + outPath.getFileName() + "] OverlayClip outside inputBar! clipY="
                    + clipYInScene + ".." + clipBottomInScene + " barY=" + barYInScene + ".." + barBottomInScene);
            failures.incrementAndGet();
        }

        System.out.printf("PASS-CHECK [%s] taH=%.1f composerH=%.1f scrollTop=%.1f carets=%d dx=%.2f dy=%.2f flowChildren=%d%n",
                outPath.getFileName(), taH, composerH, scrollTop, visibleCarets, dx, dy, flow.getChildren().size());

        WritableImage img = composer.snapshot(new SnapshotParameters(), null);
        ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", outPath.toFile());
    }
}
