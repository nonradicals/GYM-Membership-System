package com.gym.ui;

import com.gym.exception.DataAccessException;
import com.gym.facade.GymFacade;
import com.gym.model.AttendanceRecord;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

public class TrainerView extends BorderPane {
    private final GymFacade facade;
    private final Trainer trainer;

    private final ListView<String> availabilityList = new ListView<>();
    private final ListView<Session> bookingList = new ListView<>();
    private final ListView<String> notificationList = new ListView<>();
    private final ListView<AttendanceRecord> clientAttendanceList = new ListView<>();
    private final Tab notificationsTab = new Tab();

    public TrainerView(GymFacade facade, Navigator navigator, Trainer trainer) {
        this.facade = facade;
        this.trainer = trainer;

        setTop(UiHelper.header("Coach " + trainer.getName(), "Trainer " + trainer.getId(), navigator));

        TabPane tabs = new TabPane(bookingsTab(), availabilityTab(), notificationsTab(), clientAttendanceTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);

        refresh();
    }

    private Tab availabilityTab() {
        ComboBox<String> dayBox = new ComboBox<>();
        dayBox.getItems().addAll("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");
        dayBox.setValue("Mon");
        ComboBox<String> timeBox = new ComboBox<>();
        timeBox.getItems().addAll("6:00 AM", "7:00 AM", "9:00 AM", "12:00 PM", "3:00 PM", "5:00 PM", "7:00 PM");
        timeBox.setValue("6:00 AM");

        Button addButton = new Button("Add slot");
        addButton.setOnAction(e -> {
            try {
                facade.addSlot(trainer, dayBox.getValue() + " " + timeBox.getValue());
            } catch (DataAccessException ex) {
                UiHelper.error("Add slot", ex.getMessage());
            }
            refresh();
        });

        Button removeButton = new Button("Remove selected");
        removeButton.getStyleClass().add("secondary-button");
        removeButton.setOnAction(e -> {
            String selected = availabilityList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                try {
                    facade.removeSlot(trainer, selected);
                } catch (DataAccessException ex) {
                    UiHelper.error("Remove slot", ex.getMessage());
                }
                refresh();
            }
        });

        HBox row = new HBox(10, new Label("Day:"), dayBox, new Label("Time:"), timeBox, addButton, removeButton);
        row.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Open slots members can book");
        title.getStyleClass().add("section-title");
        return new Tab("Availability", UiHelper.tabBody(row, title, availabilityList));
    }

    private Tab bookingsTab() {
        Button confirmButton = new Button("Confirm selected session");
        confirmButton.setOnAction(e -> {
            Session selected = bookingList.getSelectionModel().getSelectedItem();
            if (selected == null) {
                UiHelper.error("Confirm session", "Select a session first.");
                return;
            }
            if (selected.getStatus() == SessionStatus.CONFIRMED) {
                UiHelper.info("Confirm session", "That session is already confirmed.");
                return;
            }
            try {
                facade.confirmSession(selected);
            } catch (DataAccessException ex) {
                UiHelper.error("Confirm session", ex.getMessage());
            }
            refresh();
        });

        Label title = new Label("Session requests");
        title.getStyleClass().add("section-title");
        return new Tab("Bookings", UiHelper.tabBody(title, bookingList, confirmButton));
    }

    private Tab notificationsTab() {
        Label title = new Label("Booking notifications");
        title.getStyleClass().add("section-title");
        notificationsTab.setContent(UiHelper.tabBody(title, notificationList));
        return notificationsTab;
    }

    private Tab clientAttendanceTab() {
        Label title = new Label("Attendance of my clients");
        title.getStyleClass().add("section-title");
        return new Tab("Client Attendance", UiHelper.tabBody(title, clientAttendanceList));
    }

    private void refresh() {
        availabilityList.getItems().setAll(trainer.getAvailability());
        bookingList.getItems().setAll(trainer.getAssignedSessions());
        notificationList.getItems().setAll(trainer.getNotifications());
        clientAttendanceList.getItems().setAll(facade.getClientAttendance(trainer));
        notificationsTab.setText("Notifications (" + trainer.getNotifications().size() + ")");
    }
}
