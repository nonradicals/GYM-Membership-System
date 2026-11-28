package com.gym.ui;

import com.gym.exception.DataAccessException;
import com.gym.facade.GymFacade;
import com.gym.model.Admin;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

import java.util.function.Function;

public class AdminView extends BorderPane {
    private final GymFacade facade;

    private final TableView<Member> memberTable = new TableView<>();
    private final ListView<AttendanceRecord> logList = new ListView<>();
    private final TextArea reportArea = new TextArea();

    public AdminView(GymFacade facade, Navigator navigator, Admin admin) {
        this.facade = facade;

        setTop(UiHelper.header("Admin Dashboard", admin.getName() + " (" + admin.getId() + ")", navigator));

        TabPane tabs = new TabPane(membersTab(), logsTab(), reportTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);

        refresh();
    }

    private Tab membersTab() {
        memberTable.getColumns().add(column("ID", Member::getId, 70));
        memberTable.getColumns().add(column("Name", Member::getName, 170));
        memberTable.getColumns().add(column("Plan", m -> m.getMembershipPlan().getPlanName(), 90));
        memberTable.getColumns().add(column("Status", m -> facade.isMembershipActive(m) ? "ACTIVE" : "EXPIRED", 90));
        memberTable.getColumns().add(column("Valid until", m -> {
            var end = m.getMembershipPlan().getEndDate();
            return end == null ? "Not paid" : end.toString();
        }, 110));
        memberTable.getColumns().add(column("Visits", m -> String.valueOf(m.getAttendanceRecords().size()), 60));

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> refresh());

        Button deleteButton = new Button("Delete selected member");
        deleteButton.getStyleClass().add("secondary-button");
        deleteButton.setOnAction(e -> deleteSelected());

        Label title = new Label("All members");
        title.getStyleClass().add("section-title");
        return new Tab("Members", UiHelper.tabBody(title, memberTable, new HBox(10, refreshButton, deleteButton)));
    }

    private void deleteSelected() {
        Member selected = memberTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.error("Delete member", "Select a member first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete " + selected.getName() + "? Their payments, sessions and attendance will also be removed.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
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

    private Tab logsTab() {
        Label title = new Label("Attendance logs (all members)");
        title.getStyleClass().add("section-title");
        return new Tab("Attendance Logs", UiHelper.tabBody(title, logList));
    }

    private Tab reportTab() {
        reportArea.setEditable(false);
        reportArea.getStyleClass().add("report-area");
        reportArea.setPrefHeight(320);

        Button generateButton = new Button("Generate report");
        generateButton.setOnAction(e -> reportArea.setText(facade.generateReport()));

        Label title = new Label("Attendance report");
        title.getStyleClass().add("section-title");
        return new Tab("Reports", UiHelper.tabBody(title, generateButton, reportArea));
    }

    private TableColumn<Member, String> column(String name, Function<Member, String> value, double width) {
        TableColumn<Member, String> col = new TableColumn<>(name);
        col.setCellValueFactory(data -> new SimpleStringProperty(value.apply(data.getValue())));
        col.setPrefWidth(width);
        return col;
    }

    private void refresh() {
        memberTable.getItems().setAll(facade.getMembers());
        memberTable.refresh();
        logList.getItems().setAll(facade.getAllAttendance());
        reportArea.setText(facade.generateReport());
    }
}
