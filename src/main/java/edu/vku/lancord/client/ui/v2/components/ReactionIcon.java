package edu.vku.lancord.client.ui.v2.components;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Bộ icon cảm xúc vector nhiều màu theo phong cách Google Noto Emoji
 * cho 4 trạng thái: HEART, HAHA, ANGRY, SAD (tránh lỗi emoji đơn sắc của font hệ thống trên JavaFX).
 */
public final class ReactionIcon {

    private ReactionIcon() {
    }

    public static Node of(String reactionKey, double size) {
        Group g = switch (reactionKey == null ? "" : reactionKey.toUpperCase()) {
            case "HEART" -> buildHeart();
            case "HAHA" -> buildHaha();
            case "ANGRY" -> buildAngry();
            case "SAD" -> buildSad();
            default -> buildHeart();
        };

        Rectangle boundsPad = new Rectangle(0, 0, 24, 24);
        boundsPad.setFill(Color.TRANSPARENT);
        g.getChildren().add(0, boundsPad);

        double scale = size / 24.0;
        g.setScaleX(scale);
        g.setScaleY(scale);

        StackPane wrapper = new StackPane(g);
        wrapper.setMinSize(size, size);
        wrapper.setPrefSize(size, size);
        wrapper.setMaxSize(size, size);
        wrapper.setMouseTransparent(true);
        return wrapper;
    }

    private static Group buildHeart() {
        SVGPath heart = new SVGPath();
        heart.setContent("M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 "
                + "2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09"
                + "C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5"
                + "c0 3.78-3.4 6.86-8.55 11.54L12 21.35z");
        heart.setFill(new LinearGradient(0, 0, 0.3, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#FF5E7E")),
                new Stop(1, Color.web("#E11D48"))));
        heart.setStroke(Color.web("#BE123C"));
        heart.setStrokeWidth(0.6);

        Ellipse shine = new Ellipse(7.4, 7.2, 2.0, 1.1);
        shine.setRotate(-30);
        shine.setFill(Color.rgb(255, 255, 255, 0.42));

        return new Group(heart, shine);
    }

    private static Group buildHaha() {
        Circle face = yellowFace();

        SVGPath eyes = new SVGPath();
        eyes.setContent("M6.6 10.6 Q8.5 8.1 10.4 10.6 M13.6 10.6 Q15.5 8.1 17.4 10.6");
        eyes.setFill(Color.TRANSPARENT);
        eyes.setStroke(Color.web("#451A03"));
        eyes.setStrokeWidth(1.8);
        eyes.setStrokeLineCap(StrokeLineCap.ROUND);

        Circle leftCheek = new Circle(6.3, 13.0, 1.8, Color.rgb(251, 113, 133, 0.45));
        Circle rightCheek = new Circle(17.7, 13.0, 1.8, Color.rgb(251, 113, 133, 0.45));

        SVGPath mouth = new SVGPath();
        mouth.setContent("M6.5 13.4 Q12 20.8 17.5 13.4 Z");
        mouth.setFill(Color.web("#7C2D12"));

        SVGPath teeth = new SVGPath();
        teeth.setContent("M7.3 13.4 L16.7 13.4 L16.1 15.1 L7.9 15.1 Z");
        teeth.setFill(Color.WHITE);

        SVGPath tongue = new SVGPath();
        tongue.setContent("M9.3 17.0 Q12 15.4 14.7 17.0 Q12 19.0 9.3 17.0 Z");
        tongue.setFill(Color.web("#FB7185"));

        return new Group(face, leftCheek, rightCheek, eyes, mouth, teeth, tongue);
    }

    private static Group buildAngry() {
        Circle face = new Circle(12, 12, 10.2);
        face.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#FF8A4C")),
                new Stop(0.55, Color.web("#EF4444")),
                new Stop(1, Color.web("#B91C1C"))));
        face.setStroke(Color.web("#991B1B"));
        face.setStrokeWidth(0.6);

        SVGPath brows = new SVGPath();
        brows.setContent("M6.4 8.6 L10.3 10.7 M17.6 8.6 L13.7 10.7");
        brows.setFill(Color.TRANSPARENT);
        brows.setStroke(Color.web("#450A0A"));
        brows.setStrokeWidth(1.8);
        brows.setStrokeLineCap(StrokeLineCap.ROUND);
        brows.setStrokeLineJoin(StrokeLineJoin.ROUND);

        Circle leftEye = new Circle(8.6, 12.1, 1.35, Color.web("#450A0A"));
        Circle rightEye = new Circle(15.4, 12.1, 1.35, Color.web("#450A0A"));

        SVGPath mouth = new SVGPath();
        mouth.setContent("M8.2 16.8 Q12 13.8 15.8 16.8");
        mouth.setFill(Color.TRANSPARENT);
        mouth.setStroke(Color.web("#450A0A"));
        mouth.setStrokeWidth(1.8);
        mouth.setStrokeLineCap(StrokeLineCap.ROUND);

        return new Group(face, brows, leftEye, rightEye, mouth);
    }

    private static Group buildSad() {
        Circle face = yellowFace();

        SVGPath brows = new SVGPath();
        brows.setContent("M6.4 9.8 Q8.2 8.2 10.0 8.8 M17.6 9.8 Q15.8 8.2 14.0 8.8");
        brows.setFill(Color.TRANSPARENT);
        brows.setStroke(Color.web("#451A03"));
        brows.setStrokeWidth(1.5);
        brows.setStrokeLineCap(StrokeLineCap.ROUND);

        Circle leftEye = new Circle(8.8, 11.6, 1.35, Color.web("#451A03"));
        Circle rightEye = new Circle(15.2, 11.6, 1.35, Color.web("#451A03"));

        SVGPath mouth = new SVGPath();
        mouth.setContent("M8.6 16.9 Q12 14.2 15.4 16.9");
        mouth.setFill(Color.TRANSPARENT);
        mouth.setStroke(Color.web("#451A03"));
        mouth.setStrokeWidth(1.7);
        mouth.setStrokeLineCap(StrokeLineCap.ROUND);

        SVGPath tear = new SVGPath();
        tear.setContent("M16.8 12.8 C16.8 12.8 18.8 15.3 18.8 16.6 "
                + "A2.0 2.0 0 1 1 14.8 16.6 C14.8 15.3 16.8 12.8 16.8 12.8 Z");
        tear.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#7DD3FC")),
                new Stop(1, Color.web("#0284C7"))));

        Rectangle boundsPad = new Rectangle(0, 0, 24, 24);
        boundsPad.setFill(Color.TRANSPARENT);
        return new Group(boundsPad, face, brows, leftEye, rightEye, mouth, tear);
    }

    private static Circle yellowFace() {
        Circle face = new Circle(12, 12, 10.2);
        face.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#FFE57F")),
                new Stop(1, Color.web("#F59E0B"))));
        face.setStroke(Color.web("#D97706"));
        face.setStrokeWidth(0.6);
        return face;
    }
}
