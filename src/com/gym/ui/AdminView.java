package com.gym.ui;

import com.gym.exception.DataAccessException;
import com.gym.facade.GymFacade;
import com.gym.model.Admin;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AdminView extends StackPane {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter FEED = DateTimeFormatter.ofPattern("MMM d \u00B7 h:mm a");

    private final GymFacade facade;

    private final Label totalStat = new Label();
    private final Label activeStat = new Label();
    private final Label expiredStat = new Label();
    private final Label todayStat = new Label();
    private final StackPane chartHolder = new StackPane();
    private final VBox feed = new VBox();

    private final ObservableList<Member> members = FXCollections.observableArrayList();
    private final FilteredList<Member> filteredMembers = new FilteredList<>(members, m -> true);
    private final TableView<Member> memberTable = UiHelper.table("No members match");
    private final TableView<AttendanceRecord> logTable = UiHelper.table("No check-ins yet");
    private final TextArea reportArea = new TextArea();

    public AdminView(GymFacade facade, Navigator navigator, Admin admin) {
        this.facade = facade;

        DashboardShell shell = new DashboardShell(facade, navigator, admin.getName(), "Admin \u00B7 " + admin.getId());
        shell.addPage("Members", Icons.USERS, membersPage());
        shell.addPage("Attendance logs", Icons.LIST, logsPage());
        shell.addPage("Reports", Icons.CHART, reportPage());
        getChildren().add(shell);

        refresh();
    }

    private VBox membersPage() {
        HBox stats = UiHelper.columns(
                UiHelper.stat("Members", totalStat, null),
                UiHelper.stat("Active", activeStat, null),
                UiHelper.stat("Expired or unpaid", expiredStat, null),
                UiHelper.stat("Check-ins today", todayStat, null));
        todayStat.getStyleClass().add("stat-value-accent");

        VBox chartCard = UiHelper.card("Check-ins, last 7 days", null, chartHolder);
        HBox.setHgrow(chartCard, Priority.ALWAYS);
        VBox feedCard = UiHelper.card("Latest check-ins", null, feed);
        feedCard.setMinWidth(320);
        feedCard.setMaxWidth(360);
        HBox overview = new HBox(16, chartCard, feedCard);

        memberTable.setItems(filteredMembers);
        memberTable.getColumns().add(UiHelper.monoColumn("ID", Member::getId));
        memberTable.getColumns().add(UiHelper.column("Name", Member::getName));
        memberTable.getColumns().add(UiHelper.column("Email", Member::getEmail));
        memberTable.getColumns().add(UiHelper.column("Plan", m -> m.getMembershipPlan().getPlanName()));
        memberTable.getColumns().add(UiHelper.statusColumn("Status", m -> facade.isMembershipActive(m) ? "ACTIVE" : "EXPIRED"));
        memberTable.getColumns().add(UiHelper.monoColumn("Valid until", m -> {
            LocalDate end = m.getMembershipPlan().getEndDate();
            return end == null ? "Not paid" : end.format(DATE);
        }));
        memberTable.getColumns().add(UiHelper.monoColumn("Visits", m -> String.valueOf(m.getAttendanceRecords().size())));

        TextField search = new TextField();
        search.setPromptText("Search");
        search.setPrefWidth(280);
        search.textProperty().addListener((obs, old, text) -> {
            String q = text == null ? "" : text.trim().toLowerCase();
            filteredMembers.setPredicate(m -> q.isEmpty()
                    || m.getName().toLowerCase().contains(q)
                    || m.getId().toLowerCase().contains(q)
                    || (m.getEmail() != null && m.getEmail().toLowerCase().contains(q)));
        });
        HBox searchBox = new HBox(8, Icons.of(Icons.SEARCH, 16), search);
        searchBox.setAlignment(Pos.CENTER_LEFT);

        Button refreshButton = new Button("Refresh");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setOnAction(e -> refresh());

        Button deleteButton = new Button("Delete member");
        deleteButton.getStyleClass().add("danger-button");
        deleteButton.setOnAction(e -> deleteSelected());

        Label title = new Label("All members");
        title.getStyleClass().add("card-title");
        HBox toolbar = UiHelper.buttonRow(title, UiHelper.spacer(), searchBox, refreshButton, deleteButton);
        VBox tableCard = UiHelper.card(null, null, toolbar, memberTable);
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        return UiHelper.page(stats, overview, tableCard);
    }

    private void deleteSelected() {
        Member selected = memberTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.error("Delete member", "Select a member first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Their payments, sessions and attendance will also be removed.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Delete member");
        confirm.setHeaderText("Delete " + selected.getName() + "?");
        UiHelper.style(confirm);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            facade.deleteMember(selected);
        } catch (DataAccessException ex) {
            UiHelper.error("Delete member", ex.getMessage());
        }
        refresh();
    }

    private VBox logsPage() {
        logTable.getColumns().add(UiHelper.monoColumn("Record", AttendanceRecord::getRecordId));
        logTable.getColumns().add(UiHelper.column("Member", r -> r.getMember().getName()));
        logTable.getColumns().add(UiHelper.monoColumn("Member ID", r -> r.getMember().getId()));
        logTable.getColumns().add(UiHelper.monoColumn("Date", r -> r.getTimestamp().format(DATE)));
        logTable.getColumns().add(UiHelper.monoColumn("Time", r -> r.getTimestamp().format(TIME)));
        VBox card = UiHelper.card("Every check-in", "All members, newest last", logTable);
        VBox.setVgrow(card, Priority.ALWAYS);
        return UiHelper.page(card);
    }

    private VBox reportPage() {
        reportArea.setEditable(false);
        reportArea.getStyleClass().add("report-area");
        VBox.setVgrow(reportArea, Priority.ALWAYS);
        reportArea.setMinHeight(320);

        Button generateButton = new Button("Generate report");
        generateButton.setOnAction(e -> reportArea.setText(facade.generateReport()));

        VBox card = UiHelper.card("Attendance report", "Visits per member and gym totals",
                reportArea, UiHelper.buttonRow(generateButton));
        VBox.setVgrow(card, Priority.ALWAYS);
        return UiHelper.page(card);
    }

    private Node feedRow(AttendanceRecord r) {
        Label name = new Label(r.getMember().getName());
        name.getStyleClass().add("detail-value");
        Label time = new Label(r.getTimestamp().format(FEED));
        time.getStyleClass().add("feed-time");
        HBox row = new HBox(12, UiHelper.avatar(r.getMember().getName(), 16), new VBox(2, name, time));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 8 0 8 0;");
        return row;
    }

    private void refresh() {
        List<Member> all = facade.getMembers();
        members.setAll(all);
        memberTable.refresh();

        long active = all.stream().filter(facade::isMembershipActive).count();
        LocalDate today = LocalDate.now();
        List<AttendanceRecord> logs = facade.getAllAttendance();
        long todayCount = logs.stream().filter(r -> r.getTimestamp().toLocalDate().equals(today)).count();

        totalStat.setText(String.valueOf(all.size()));
        activeStat.setText(String.valueOf(active));
        expiredStat.setText(String.valueOf(all.size() - active));
        todayStat.setText(String.valueOf(todayCount));

        chartHolder.getChildren().setAll(Moments.weekChart(logs));
        List<AttendanceRecord> latest = logs.stream()
                .sorted(Comparator.comparing(AttendanceRecord::getTimestamp).reversed())
                .limit(5).collect(Collectors.toList());
        feed.getChildren().clear();
        if (latest.isEmpty()) {
            Label none = new Label("No check-ins yet");
            none.getStyleClass().add("muted");
            feed.getChildren().add(none);
        }
        latest.forEach(r -> feed.getChildren().add(feedRow(r)));

        logTable.getItems().setAll(logs);
        reportArea.setText(facade.generateReport());
    }
}
