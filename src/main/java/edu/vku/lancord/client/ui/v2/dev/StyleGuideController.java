package edu.vku.lancord.client.ui.v2.dev;

import edu.vku.lancord.client.ui.v2.components.*;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;

import java.net.URL;
import java.util.ResourceBundle;

public class StyleGuideController implements Initializable {
    @FXML private IconButton chatIconBtn;
    @FXML private IconButton settingsIconBtn;
    @FXML private IconButton phoneIconBtn;

    @FXML private SearchField sampleSearchField;

    @FXML private StatusDot dotOnline;
    @FXML private StatusDot dotOffline;
    @FXML private StatusDot dotBusy;

    @FXML private Badge badge3;
    @FXML private Badge badge25;
    @FXML private Badge badge120;

    @FXML private Chip chipOwner;
    @FXML private Chip chipAdmin;
    @FXML private Chip chipSuccess;
    @FXML private Chip chipPending;
    @FXML private Chip chipNeutral;

    @FXML private AvatarView avSm;
    @FXML private AvatarView avMd;
    @FXML private AvatarView avRow;
    @FXML private AvatarView avLg;
    @FXML private AvatarView avXl;

    @FXML private DaySeparator daySep;
    @FXML private EmptyState emptyStateSample;

    @FXML private Button btnToastInfo;
    @FXML private Button btnToastSuccess;
    @FXML private Button btnToastError;
    @FXML private Button btnConfirmDialog;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Setup IconButtons
        chatIconBtn.setIcon("chat", 18.0);
        chatIconBtn.setActive(true);
        settingsIconBtn.setIcon("settings", 18.0);
        phoneIconBtn.setIcon("phone", 18.0);

        // Setup SearchField
        sampleSearchField.setPrompt("Type to search people & groups...");

        // Setup StatusDots
        dotOnline.setOnline(true);
        dotOffline.setOnline(false);
        dotBusy.setBusy(true);

        // Setup Badges
        badge3.setCount(3);
        badge25.setCount(25);
        badge120.setCount(120);

        // Setup Chips
        chipOwner.setVariant(Chip.Variant.OWNER);
        chipAdmin.setVariant(Chip.Variant.ADMIN);
        chipSuccess.setVariant(Chip.Variant.SUCCESS);
        chipPending.setVariant(Chip.Variant.PENDING);
        chipNeutral.setVariant(Chip.Variant.NEUTRAL);

        // Setup Avatars with different users & sizes
        avSm.setSize(AvatarView.Size.SM);
        avSm.setUser("Khang Vo", null);
        avSm.setShowStatus(true);
        avSm.setOnline(true);

        avMd.setSize(AvatarView.Size.MD);
        avMd.setUser("Alice Nguyen", null);
        avMd.setShowStatus(true);
        avMd.setOnline(true);

        avRow.setSize(AvatarView.Size.ROW);
        avRow.setUser("Bob Tran", null);
        avRow.setShowStatus(true);
        avRow.setOnline(false);

        avLg.setSize(AvatarView.Size.LG);
        avLg.setUser("Carol Le", null);

        avXl.setSize(AvatarView.Size.XL);
        avXl.setUser("Dave Pham", null);

        // Setup DaySeparator & EmptyState
        daySep.setText("TODAY • NOVEMBER 18, 2026");
        emptyStateSample.setDetails("chat", "No Conversations Yet", "Start a new conversation with your classmates or join a group to begin chatting.");

        // Setup Feedback actions
        btnToastInfo.setOnAction(e -> ToastLayer.show(Toast.Kind.INFO, "Information", "This is an informative toast notification."));
        btnToastSuccess.setOnAction(e -> ToastLayer.show(Toast.Kind.SUCCESS, "Success", "Changes were successfully saved to your profile."));
        btnToastError.setOnAction(e -> ToastLayer.show(Toast.Kind.ERROR, "Error Occurred", "Failed to connect to media multicast channel."));

        btnConfirmDialog.setOnAction(e -> {
            ConfirmDialog.show(
                btnConfirmDialog.getScene().getWindow(),
                "Delete Channel",
                "Are you sure you want to delete this channel? All messages will be permanently lost.",
                "Delete",
                true
            );
        });
    }
}
