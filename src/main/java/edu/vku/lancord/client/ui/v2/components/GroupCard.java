package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.GroupSummary;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.io.IOException;

public class GroupCard extends VBox {
    @FXML private AvatarView avatarView;
    @FXML private Label nameLabel;
    @FXML private Chip policyChip;
    @FXML private Label descLabel;
    @FXML private Label statsLabel;
    @FXML private Button actionBtn;

    private GroupSummary group;

    public GroupCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/group-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load group-card.fxml", e);
        }
        avatarView.setSize(AvatarView.Size.MD);
    }

    public void setGroup(GroupSummary group, Runnable onOpenGroup) {
        this.group = group;
        avatarView.setUser(group.getName(), group.getAvatarPath());
        nameLabel.setText(group.getName());
        descLabel.setText(group.getDescription() != null ? group.getDescription() : "No description provided");
        statsLabel.setText(group.getMemberCount() + " members" + (group.getRoomCount() > 0 ? " · " + group.getRoomCount() + " rooms" : ""));

        // Policy Chip
        String policy = group.getJoinPolicy() != null ? group.getJoinPolicy().toUpperCase() : "OPEN";
        if ("OPEN".equals(policy)) {
            policyChip.setText("Open");
            policyChip.setVariant(Chip.Variant.SUCCESS);
        } else if ("APPROVAL".equals(policy)) {
            policyChip.setText("Approval");
            policyChip.setVariant(Chip.Variant.PENDING);
        } else {
            policyChip.setText("Invite only");
            policyChip.setVariant(Chip.Variant.NEUTRAL);
        }

        // Membership action
        updateActionState(group.getMembership(), onOpenGroup);
    }

    private void updateActionState(String membership, Runnable onOpenGroup) {
        DelayedActionButton.stopIfRunning(actionBtn);
        String m = membership != null ? membership.toUpperCase() : "NONE";
        actionBtn.getStyleClass().removeAll("btn-primary", "btn-secondary", "btn-outline");

        if ("MEMBER".equals(m) || "OWNER".equals(m) || "ADMIN".equals(m)) {
            actionBtn.setText("Joined");
            actionBtn.getStyleClass().add("btn-secondary");
            actionBtn.setDisable(false);
            actionBtn.setOnAction(e -> {
                if (onOpenGroup != null) onOpenGroup.run();
            });
        } else if ("BANNED".equals(m)) {
            actionBtn.setText("Banned");
            actionBtn.getStyleClass().add("btn-secondary");
            actionBtn.setDisable(true);
        } else if ("PENDING".equals(m) || "REQUESTED".equals(m)) {
            actionBtn.setText("Cancel request");
            actionBtn.getStyleClass().add("btn-outline");
            actionBtn.setDisable(false);
            actionBtn.setOnAction(e -> performCancelJoin(onOpenGroup));
        } else {
            String policy = group.getJoinPolicy() != null ? group.getJoinPolicy().toUpperCase() : "OPEN";
            if ("OPEN".equals(policy)) {
                actionBtn.setText("Join");
                actionBtn.getStyleClass().add("btn-primary");
                actionBtn.setDisable(false);
                actionBtn.setOnAction(e -> DelayedActionButton.trigger(actionBtn, 3, () -> performJoin(onOpenGroup)));
            } else if ("APPROVAL".equals(policy)) {
                actionBtn.setText("Request");
                actionBtn.getStyleClass().add("btn-primary");
                actionBtn.setDisable(false);
                actionBtn.setOnAction(e -> DelayedActionButton.trigger(actionBtn, 3, () -> performJoin(onOpenGroup)));
            } else {
                actionBtn.setText("Private");
                actionBtn.getStyleClass().add("btn-secondary");
                actionBtn.setDisable(true);
            }
        }
    }

    private void performCancelJoin(Runnable onOpenGroup) {
        if (group == null || !edu.vku.lancord.client.ui.v2.app.BackendProvider.isReady()) {
            return;
        }
        actionBtn.setDisable(true);
        edu.vku.lancord.client.ui.v2.app.BackendProvider.directory().cancelGroupJoinStatus(group.getId(), status -> {
            actionBtn.setDisable(false);
            if ("JOINED".equalsIgnoreCase(status)) {
                group.setMembership("MEMBER");
                ToastLayer.show(Toast.Kind.INFO, "Group", "You are already a member of " + group.getName());
                updateActionState("MEMBER", onOpenGroup);
            } else if (status != null && status.startsWith("ERROR")) {
                ToastLayer.show(Toast.Kind.ERROR, "Group request", status.replaceFirst("^ERROR:", ""));
                updateActionState(group.getMembership(), onOpenGroup);
            } else {
                group.setMembership("NONE");
                ToastLayer.show(Toast.Kind.INFO, "Group request", "Cancelled join request for " + group.getName());
                updateActionState("NONE", onOpenGroup);
            }
        });
    }

    private void performJoin(Runnable onOpenGroup) {
        if (group == null || !edu.vku.lancord.client.ui.v2.app.BackendProvider.isReady()) {
            return;
        }
        actionBtn.setDisable(true);
        edu.vku.lancord.client.ui.v2.app.BackendProvider.directory().joinGroup(group.getId(), status -> {
            actionBtn.setDisable(false);
            if ("JOINED".equalsIgnoreCase(status)) {
                boolean wasJoined = "MEMBER".equalsIgnoreCase(group.getMembership())
                        || "OWNER".equalsIgnoreCase(group.getMembership())
                        || "ADMIN".equalsIgnoreCase(group.getMembership());
                group.setMembership("MEMBER");
                if (!wasJoined) {
                    group.setMemberCount(group.getMemberCount() + 1);
                    statsLabel.setText(group.getMemberCount() + " members"
                            + (group.getRoomCount() > 0 ? " · " + group.getRoomCount() + " rooms" : ""));
                }
                ToastLayer.show(Toast.Kind.SUCCESS, "Joined Group", "You joined " + group.getName());
                updateActionState("MEMBER", onOpenGroup);
            } else if ("PENDING".equalsIgnoreCase(status)) {
                group.setMembership("PENDING");
                ToastLayer.show(Toast.Kind.INFO, "Request Sent", "Requested to join " + group.getName());
                updateActionState("PENDING", onOpenGroup);
            } else {
                String msg = status != null ? status.replaceFirst("^ERROR:", "") : "Cannot join group";
                ToastLayer.show(Toast.Kind.ERROR, "Group", msg);
                updateActionState(group.getMembership(), onOpenGroup);
            }
        });
    }

    public void stopPendingTimer() {
        DelayedActionButton.stopIfRunning(actionBtn);
    }

    public GroupSummary getGroup() {
        return group;
    }
}
