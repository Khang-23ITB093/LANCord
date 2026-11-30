package edu.vku.lancord.client.ui.v2.pages.groups;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.GroupCard;
import edu.vku.lancord.client.ui.v2.components.SearchField;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Resumable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.GroupSummary;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Khám phá group: gọi {@code DirectoryApi.searchGroups} theo từ khoá + filter policy.
 */
public class DiscoverGroupsController implements Initializable, Disposable, Resumable {

    @FXML private Button createGroupBtn;
    @FXML private SearchField searchField;
    @FXML private ToggleGroup policyGroup;
    @FXML private ToggleButton chipAll;
    @FXML private ToggleButton chipOpen;
    @FXML private ToggleButton chipApproval;
    @FXML private FlowPane cardsGrid;
    @FXML private EmptyState emptyState;

    private final List<GroupSummary> groups = new ArrayList<>();
    private EventSubscription membershipSub;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        createGroupBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.CREATE_GROUP, null);
            }
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> loadGroups());
        searchField.onSubmit(q -> loadGroups());
        policyGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> renderGroups());

        subscribeMembership();
        loadGroups();
    }

    private void subscribeMembership() {
        if (membershipSub == null) {
            membershipSub = BackendProvider.backend().onGroupMembershipChanged(this::loadGroups);
        }
    }

    @Override
    public void onResume() {
        subscribeMembership();
        loadGroups();
    }

    private void loadGroups() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        BackendProvider.directory().searchGroups(query, true, items -> {
            groups.clear();
            groups.addAll(items);
            renderGroups();
        });
    }

    private void renderGroups() {
        stopCardTimers();
        cardsGrid.getChildren().clear();
        boolean openOnly = chipOpen.isSelected();
        boolean approvalOnly = chipApproval.isSelected();

        int matched = 0;
        for (GroupSummary group : groups) {
            String policy = group.getJoinPolicy() != null ? group.getJoinPolicy().toUpperCase() : "OPEN";
            if (openOnly && !"OPEN".equals(policy)) {
                continue;
            }
            if (approvalOnly && !"APPROVAL".equals(policy)) {
                continue;
            }

            GroupCard card = new GroupCard();
            card.setGroup(group, () -> openGroup(group.getId()));
            cardsGrid.getChildren().add(card);
            matched++;
        }

        boolean empty = matched == 0;
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        if (empty) {
            emptyState.setDetails("search", "No groups found",
                    "Try adjusting your search or filters to find what you're looking for.");
        }
    }

    private void openGroup(int groupId) {
        BackendProvider.directory().loadGroupDetail(groupId, detail -> {
            if (detail == null) {
                return;
            }
            AppState.getInstance().setSelectedGroup(detail);
            AppState.getInstance().setSelectedConversation(null);
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.GROUP_MANAGE, null);
            }
        });
    }

    private void stopCardTimers() {
        if (cardsGrid == null) {
            return;
        }
        for (Node child : cardsGrid.getChildren()) {
            if (child instanceof GroupCard gc) {
                gc.stopPendingTimer();
            }
        }
    }

    @Override
    public void onDispose() {
        stopCardTimers();
        if (membershipSub != null) {
            membershipSub.close();
            membershipSub = null;
        }
    }
}
