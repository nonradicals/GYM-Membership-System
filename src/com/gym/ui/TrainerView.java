package com.gym.ui;

import com.gym.exception.DataAccessException;
import com.gym.facade.GymFacade;
import com.gym.model.AttendanceRecord;
import com.gym.model.Session;
import com.gym.model.SessionStatus;
import com.gym.model.Trainer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

public class TrainerView extends StackPane {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    private final GymFacade facade;
    private final Trainer trainer;

    private final Label pendingStat = new Label();
    private final Label confirmedStat = new Label();
    private final Label slotsStat = new Label();

    private final ListView<String> availabilityList = new ListView<>();
    private final TableView<Session> bookingTable = UiHelper.table("No session requests yet");
    private final ListView<String> notificationList = new ListView<>();
    private final TableView<AttendanceRecord> clientAttendanceTable =
            UiHelper.table("None of your clients have checked in yet");
    private final Label notificationCount = new Label();

    public TrainerView(GymFacade facade, Navigator navigator, Trainer trainer) {
        this.facade = facade;
        this.trainer = trainer;

        DashboardShell shell = new DashboardShell(facade, navigator, trainer.getName(), "Trainer \u00B7 " + trainer.getId());
        shell.addPage("Bookings", Icons.CALENDAR, bookingsPage());
        shell.addPage("Availability", Icons.CLOCK, availabilityPage());
        Button notificationsNav = shell.addPage("Notifications", Icons.BELL, notificationsPage());
        shell.addPage("Client attendance", Icons.ACTIVITY, clientAttendancePage());
        getChildren().add(shell);

        // Quiet count at the end of the nav row.
        notificationCount.getStyleClass().add("nav-count");
        HBox navContent = new HBox(12, notificationsNav.getGraphic(), new Label("Notifications"), UiHelper.spacer(), notificationCount);
        navContent.setAlignment(Pos.CENTER_LEFT);
        navContent.prefWidthProperty().bind(notificationsNav.widthProperty().subtract(24));
        notificationsNav.setText(null);
        notificationsNav.setGraphic(navContent);

        refresh();
    }

    private VBox bookingsPage() {
        HBox stats = UiHelper.columns(
                UiHelper.stat("Waiting for you", pendingStat, "Requests to confirm"),
                UiHelper.stat("Confirmed", confirmedStat, "Sessions on your schedule"),
                UiHelper.stat("Open slots", slotsStat, "Members can book these"));

        bookingTable.getColumns().add(UiHelper.monoColumn("Session", Session::getSessionId));
        bookingTable.getColumns().add(UiHelper.monoColumn("Slot", Session::getSlot));
        bookingTable.getColumns().add(UiHelper.column("Member", s -> s.getMember().getName()));
        bookingTable.getColumns().add(UiHelper.statusColumn("Status", s -> s.getStatus().name()));

        Button confirmButton = new Button("Confirm session");
        confirmButton.setOnAction(e -> resolveSelected(true));
        Button decline = new Button("Decline");
        decline.getStyleClass().add("secondary-button");
        decline.setOnAction(e -> resolveSelected(false));

        VBox card = UiHelper.card("Session requests", "Declining a request reopens the slot",
                bookingTable, UiHelper.buttonRow(confirmButton, decline));
        VBox.setVgrow(card, Priority.ALWAYS);
        return UiHelper.page(stats, card);
    }

    private void resolveSelected(boolean confirm) {
        String action = confirm ? "Confirm session" : "Decline session";
        Session selected = bookingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiHelper.error(action, "Select a session first.");
            return;
        }
        if (selected.getStatus() != SessionStatus.REQUESTED) {
            UiHelper.info(action, "Select a pending request.");
            return;
        }
        try {
            if (confirm) facade.confirmSession(selected);
            else facade.declineSession(selected);
        } catch (DataAccessException ex) {
            UiHelper.error(action, ex.getMessage());
        }
        refresh();
    }

    private VBox availabilityPage() {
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

        HBox form = new HBox(12, UiHelper.field("Day", dayBox), UiHelper.field("Time", timeBox), addButton);
        form.setAlignment(Pos.BOTTOM_LEFT);
        VBox addCard = UiHelper.card("Add a slot", null, form);

        Button removeButton = new Button("Remove slot");
        removeButton.getStyleClass().add("danger-button");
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

        placeholder(availabilityList, "No open slots. Add one above.");
        availabilityList.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(null);
                setText(null);
                if (!empty && item != null) {
                    setGraphic(row(Icons.of(Icons.CLOCK, 16), UiHelper.mono(item)));
                }
            }
        });
        VBox listCard = UiHelper.card("Open slots", "Members see these when they book you",
                availabilityList, UiHelper.buttonRow(removeButton));
        VBox.setVgrow(listCard, Priority.ALWAYS);
        return UiHelper.page(addCard, listCard);
    }

    private VBox notificationsPage() {
        placeholder(notificationList, "No notifications yet");
        notificationList.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(null);
                setText(null);
                if (!empty && item != null) {
                    Label text = new Label(item);
                    text.setWrapText(true);
                    HBox.setHgrow(text, Priority.ALWAYS);
                    setGraphic(row(Icons.of(Icons.BELL, 16), text));
                }
            }
        });
        VBox card = UiHelper.card("Booking notifications", "Sent to you when a member requests a session", notificationList);
        VBox.setVgrow(card, Priority.ALWAYS);
        return UiHelper.page(card);
    }

    private VBox clientAttendancePage() {
        clientAttendanceTable.getColumns().add(UiHelper.column("Member", r -> r.getMember().getName()));
        clientAttendanceTable.getColumns().add(UiHelper.monoColumn("Date", r -> r.getTimestamp().format(DATE)));
        clientAttendanceTable.getColumns().add(UiHelper.monoColumn("Time", r -> r.getTimestamp().format(TIME)));
        VBox card = UiHelper.card("Client check-ins", "Members who booked you", clientAttendanceTable);
        VBox.setVgrow(card, Priority.ALWAYS);
        return UiHelper.page(card);
    }

    private static HBox row(Node icon, Node text) {
        HBox row = new HBox(12, icon, text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static void placeholder(ListView<?> list, String text) {
        Label l = new Label(text);
        l.getStyleClass().add("empty-state");
        list.setPlaceholder(l);
        list.setMinHeight(220);
        VBox.setVgrow(list, Priority.ALWAYS);
    }

    private void refresh() {
        availabilityList.getItems().setAll(trainer.getAvailability());
        bookingTable.getItems().setAll(trainer.getAssignedSessions());
        bookingTable.refresh();
        notificationList.getItems().setAll(trainer.getNotifications());
        clientAttendanceTable.getItems().setAll(facade.getClientAttendance(trainer));

        long pending = trainer.getAssignedSessions().stream().filter(s -> s.getStatus() == SessionStatus.REQUESTED).count();
        long confirmed = trainer.getAssignedSessions().stream().filter(s -> s.getStatus() == SessionStatus.CONFIRMED).count();
        pendingStat.setText(String.valueOf(pending));
        pendingStat.getStyleClass().remove("stat-value-accent");
        if (pending > 0) {
            pendingStat.getStyleClass().add("stat-value-accent");
        }
        confirmedStat.setText(String.valueOf(confirmed));
        slotsStat.setText(String.valueOf(trainer.getAvailability().size()));
        int n = trainer.getNotifications().size();
        notificationCount.setText(n == 0 ? "" : String.valueOf(n));
    }
}
