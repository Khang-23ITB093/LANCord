package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;

import java.io.IOException;
import java.util.function.Consumer;

public class OtpInput extends HBox {
    @FXML private TextField box0;
    @FXML private TextField box1;
    @FXML private TextField box2;
    @FXML private TextField box3;
    @FXML private TextField box4;
    @FXML private TextField box5;

    private TextField[] boxes;
    private Consumer<String> onComplete;
    private Consumer<String> onChanged;

    public OtpInput() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/otp-input.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load otp-input.fxml", e);
        }

        boxes = new TextField[]{box0, box1, box2, box3, box4, box5};
        for (int i = 0; i < boxes.length; i++) {
            final int index = i;
            TextField tf = boxes[i];

            tf.textProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && newVal.length() > 1) {
                    String pasted = newVal.replaceAll("\\D", "");
                    if (index == 0 && pasted.length() >= 6) {
                        for (int j = 0; j < Math.min(boxes.length, pasted.length()); j++) {
                            boxes[j].setText(String.valueOf(pasted.charAt(j)));
                        }
                        boxes[Math.min(boxes.length - 1, pasted.length() - 1)].requestFocus();
                        checkComplete();
                        return;
                    }
                    String lastChar = pasted.isEmpty() ? "" : pasted.substring(pasted.length() - 1);
                    tf.setText(lastChar);
                    return;
                }
                if (newVal != null && !newVal.isEmpty()) {
                    if (!Character.isDigit(newVal.charAt(0))) {
                        tf.setText("");
                        return;
                    }
                    setError(false);
                    if (index < boxes.length - 1) {
                        boxes[index + 1].requestFocus();
                    }
                }
                checkComplete();
            });

            tf.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.BACK_SPACE) {
                    if (tf.getText().isEmpty() && index > 0) {
                        boxes[index - 1].requestFocus();
                        boxes[index - 1].clear();
                        event.consume();
                    }
                }
            });
        }
    }

    public String getCode() {
        StringBuilder sb = new StringBuilder();
        for (TextField tf : boxes) {
            sb.append(tf.getText());
        }
        return sb.toString();
    }

    public void clear() {
        for (TextField tf : boxes) {
            tf.clear();
        }
        setError(false);
        boxes[0].requestFocus();
    }

    public void setError(boolean error) {
        for (TextField tf : boxes) {
            if (error) {
                if (!tf.getStyleClass().contains("otp-box-error")) {
                    tf.getStyleClass().add("otp-box-error");
                }
            } else {
                tf.getStyleClass().remove("otp-box-error");
            }
        }
    }

    public void setError(String errorMessage) {
        setError(errorMessage != null && !errorMessage.isEmpty());
    }

    public void setOnComplete(Consumer<String> consumer) {
        this.onComplete = consumer;
    }

    public void setOnChanged(Consumer<String> consumer) {
        this.onChanged = consumer;
    }

    private void checkComplete() {
        String code = getCode();
        if (onChanged != null) {
            onChanged.accept(code);
        }
        if (code.length() == boxes.length) {
            if (onComplete != null) {
                onComplete.accept(code);
            }
        }
    }
}
