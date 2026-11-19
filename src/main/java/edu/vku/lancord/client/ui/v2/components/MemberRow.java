package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.MemberItem;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;

import java.io.IOException;

public class MemberRow extends HBox {
    @FXML private AvatarView avatarView;
    @FXML private Label nameLabel;
    @FXML private Chip roleChip;
    @FXML private Label handleLabel;
    @FXML private IconButton moreBtn;

    private MemberItem member;

    public MemberRow() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/member-row.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load member-row.fxml", e);
        }
        avatarView.setSize(AvatarView.Size.SM);
        moreBtn.setIcon("more-horizontal", 16.0);
    }

    public void setMember(MemberItem member, boolean isSelf, boolean canManage, Runnable onKick, Runnable onRoleChange) {
        this.member = member;
        avatarView.setUser(member.getDisplayName(), member.getAvatarPath());
        avatarView.setShowStatus(true);
        avatarView.setOnline(member.isOnline());
        nameLabel.setText(member.getDisplayName());
        handleLabel.setText("@" + member.getUsername() + (member.isOnline() ? " · ● Active" : ""));

        // Role chip
        String role = member.getRole() != null ? member.getRole().toUpperCase() : "MEMBER";
        if ("OWNER".equals(role)) {
            roleChip.setText("Owner");
            roleChip.setVariant(Chip.Variant.OWNER);
            roleChip.setVisible(true);
            roleChip.setManaged(true);
        } else if ("ADMIN".equals(role)) {
            roleChip.setText("Admin");
            roleChip.setVariant(Chip.Variant.ADMIN);
            roleChip.setVisible(true);
            roleChip.setManaged(true);
        } else {
            roleChip.setVisible(false);
            roleChip.setManaged(false);
        }

        // More Actions menu
        boolean showActions = canManage && !isSelf && !"OWNER".equals(role);
        moreBtn.setVisible(showActions);
        moreBtn.setManaged(showActions);

        if (showActions) {
            ContextMenu menu = new ContextMenu();
            MenuItem adminItem = new MenuItem("ADMIN".equals(role) ? "Remove Admin" : "Make Admin");
            adminItem.setOnAction(e -> {
                member.setRole("ADMIN".equals(role) ? "MEMBER" : "ADMIN");
                ToastLayer.show(Toast.Kind.SUCCESS, "Role Updated", member.getDisplayName() + " role changed");
                if (onRoleChange != null) onRoleChange.run();
            });

            MenuItem transferItem = new MenuItem("Transfer Ownership");
            transferItem.setOnAction(e -> {
                boolean confirmed = ConfirmDialog.show(getScene().getWindow(), "Transfer Ownership",
                        "Are you sure you want to transfer group ownership to " + member.getDisplayName() + "? You will become an Admin.",
                        "Transfer", true).orElse(false);
                if (confirmed) {
                    member.setRole("OWNER");
                    ToastLayer.show(Toast.Kind.SUCCESS, "Ownership Transferred", member.getDisplayName() + " is now owner");
                    if (onRoleChange != null) onRoleChange.run();
                }
            });

            MenuItem kickItem = new MenuItem("Kick Member");
            kickItem.setStyle("-fx-text-fill: -zc-danger;");
            kickItem.setOnAction(e -> {
                boolean confirmed = ConfirmDialog.show(getScene().getWindow(), "Kick Member",
                        "Are you sure you want to kick " + member.getDisplayName() + " from the group?",
                        "Kick", true).orElse(false);
                if (confirmed) {
                    ToastLayer.show(Toast.Kind.INFO, "Member Kicked", "Kicked " + member.getDisplayName());
                    if (onKick != null) onKick.run();
                }
            });

            menu.getItems().addAll(adminItem, transferItem, kickItem);
            moreBtn.setOnAction(e -> menu.show(moreBtn, javafx.geometry.Side.BOTTOM, 0, 0));
        }
    }

    public MemberItem getMember() {
        return member;
    }
}
