package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

public class EmojiPicker extends VBox {
    @FXML private SearchField searchField;
    @FXML private ToggleGroup categoryGroup;
    @FXML private ToggleButton tabSmileys, tabPeople, tabNature, tabFood, tabActivity, tabTravel, tabObjects, tabSymbols;
    @FXML private FlowPane emojiGrid;

    private Consumer<String> onPickCallback;
    private final Map<String, List<String>> categories = new LinkedHashMap<>();

    public EmojiPicker() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/emoji-picker.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load emoji-picker.fxml", e);
        }
        initCategories();
        setupListeners();
        showCategory("Smileys");
    }

    public void setOnPick(Consumer<String> callback) {
        this.onPickCallback = callback;
    }

    private void setupListeners() {
        tabSmileys.setOnAction(e -> showCategory("Smileys"));
        tabPeople.setOnAction(e -> showCategory("People"));
        tabNature.setOnAction(e -> showCategory("Nature"));
        tabFood.setOnAction(e -> showCategory("Food"));
        tabActivity.setOnAction(e -> showCategory("Activity"));
        tabTravel.setOnAction(e -> showCategory("Travel"));
        tabObjects.setOnAction(e -> showCategory("Objects"));
        tabSymbols.setOnAction(e -> showCategory("Symbols"));

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.trim().isEmpty()) {
                showCurrentTab();
            } else {
                searchEmojis(newVal.trim().toLowerCase());
            }
        });
    }

    private void showCurrentTab() {
        if (tabPeople.isSelected()) showCategory("People");
        else if (tabNature.isSelected()) showCategory("Nature");
        else if (tabFood.isSelected()) showCategory("Food");
        else if (tabActivity.isSelected()) showCategory("Activity");
        else if (tabTravel.isSelected()) showCategory("Travel");
        else if (tabObjects.isSelected()) showCategory("Objects");
        else if (tabSymbols.isSelected()) showCategory("Symbols");
        else showCategory("Smileys");
    }

    private void showCategory(String cat) {
        emojiGrid.getChildren().clear();
        List<String> list = categories.getOrDefault(cat, Collections.emptyList());
        for (String emo : list) {
            emojiGrid.getChildren().add(createEmojiBtn(emo));
        }
    }

    private void searchEmojis(String query) {
        emojiGrid.getChildren().clear();
        for (List<String> list : categories.values()) {
            for (String emo : list) {
                emojiGrid.getChildren().add(createEmojiBtn(emo));
            }
        }
    }

    private Button createEmojiBtn(String emoji) {
        Button btn = new Button();
        btn.setGraphic(EmojiRenderer.nodeFor(emoji, 22.0));
        btn.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-min-width: 36px; -fx-min-height: 36px; -fx-padding: 0; -fx-alignment: CENTER;");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: -zc-surface-2; -fx-background-radius: 8px; -fx-cursor: hand; -fx-min-width: 36px; -fx-min-height: 36px; -fx-padding: 0; -fx-alignment: CENTER;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-min-width: 36px; -fx-min-height: 36px; -fx-padding: 0; -fx-alignment: CENTER;"));
        btn.setOnAction(e -> {
            if (onPickCallback != null) onPickCallback.accept(emoji);
        });
        return btn;
    }

    private void initCategories() {
        categories.put("Smileys", List.of("😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","😉","😊","😇","🥰","😍","🤩","😘","😗","😚","😙","😋","😛","😜","🤪","😝","🤑","🤗","🤭","🤫","🤔","🤐","🤨","😐","😑","😶","😏","😒","🙄","😬","🤥","😌","😔","😪","🤤","😴","😷","🤒","🤕","🤢","🤮","🤧","🥵","🥶","🥴","😵","🤯","🤠","🥳","😎","🤓","🧐"));
        categories.put("People", List.of("👋","🤚","🖐️","✋","🖖","👌","🤌","🤏","✌️","🤞","🤟","🤘","🤙","👈","👉","👆","🖕","👇","☝️","👍","👎","✊","👊","🤛","🤜","👏","🙌","👐","🤲","🤝","🙏","✍️","💅","🤳","💪","👂","👃","👀","👁️","👶","🧒","👦","👧","🧑","👱","👨","👩","🧓","👴","👵"));
        categories.put("Nature", List.of("🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐮","🐷","🐸","🐵","🐔","🐧","🐦","🦆","🦅","🦉","🦇","🐺","🐗","🐴","🦄","🐝","🐛","🦋","🐌","🐞","🐜","🐢","🐍","🦎","🐙","🦑","🦐","🦀","🐡","🐠","🐟","🐬","🐳","🦈","🐊","🐅","🐆","🦓","🐘","🌸","🌹","🌺","🌻","🌼","🌷","🌱","🌲","🌳","🌴","🍀"));
        categories.put("Food", List.of("🍏","🍎","🍐","🍊","🍋","🍌","🍉","🍇","🍓","🫐","🍒","🍑","🥭","🍍","🥥","🥝","🍅","🥑","🥦","🥒","🌶️","🌽","🥕","🥔","🥐","🍞","🥖","🥨","🧀","🥚","🍳","🥞","🧇","🥓","🥩","🍗","🍖","🌭","🍔","🍟","🍕","🥪","🌮","🌯","🥗","🍝","🍜","🍲","🍣","🍱","🥟","🍤","🍙","🍚","🍰","🎂","🍩","🍪","🍫","☕","🍵","🧃","🍺","🍷"));
        categories.put("Activity", List.of("⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🥏","🎱","🏓","🏸","🏒","⛳","🎯","🥊","🥋","🛹","🛼","🛷","⛸️","🎿","🏂","🏋️","🤸","⛹️","🤺","🏄","🏊","🧗","🚴","🏆","🥇","🥈","🥉","🏅","🎖️","🎫","🎟️","🎪","🎭","🎨","🎬","🎤","🎧","🎼","🎹","🥁","🎷","🎺","🎸","🎮","🎰","🧩"));
        categories.put("Travel", List.of("🚗","🚕","🚙","🚌","🚎","🏎️","🚓","🚑","🚒","🚐","🚚","🚛","🚜","🛴","🚲","🛵","🏍️","🚨","🚠","🚂","🚆","🚇","🚊","🚉","✈️","🛫","🛬","🚀","🛸","🚁","🛶","⛵","🚤","🛳️","⛴️","🚢","⚓","⛽","🚧","🚦","🚥","🗺️","🗿","🗽","🗼","🏰","🏟️","🎡","🎢","🏕️","🏠","🏢","🏦","🏨","🏪","🏫","🏭"));
        categories.put("Objects", List.of("⌚","📱","📲","💻","⌨️","🖥️","🖨️","🖱️","💽","💾","💿","📀","📷","📸","📹","🎥","📞","☎️","📟","📠","📺","📻","🎙️","⏱️","⏲️","⏰","🕰️","⌛","⏳","📡","🔋","🔌","💡","🔦","🕯️","💸","💵","💰","💳","💎","⚖️","🧰","🔧","🔨","⛏️","🔩","⚙️","🧱","⛓️","🧲","💣","🛡️","🔮","💈","🔭","🔬","💊","💉","🧬"));
        categories.put("Symbols", List.of("❤️","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔","❣️","💕","💞","💓","💗","💖","💘","💝","☮️","✝️","☪️","🕉️","☸️","✡️","☯️","♈","♉","♊","♋","♌","♍","♎","♏","♐","♑","♒","♓","🆔","☢️","☣️","❌","⭕","🛑","⛔","💯","💢","♨️","❗","❕","❓","❔","‼️","⁉️","⚠️","♻️","✅","🌐","Ⓜ️","💤","♿","🅿️","🚹","🚺","🚻","💬","💭","🗯️","♠️","♣️","♥️","♦️"));
    }
}
