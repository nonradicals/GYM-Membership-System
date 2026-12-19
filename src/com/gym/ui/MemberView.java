package com.gym.ui;

import com.gym.exception.DataAccessException;
import com.gym.exception.MembershipExpiredException;
import com.gym.exception.SlotUnavailableException;
import com.gym.facade.GymFacade;
import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.Payment;
import com.gym.model.Session;
import com.gym.model.Trainer;
import com.gym.pricing.PricingStrategy;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public class MemberView extends StackPane {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    private final GymFacade facade;
    private final Member member;

    // membership
    private final StackPane cardHolder = new StackPane();
    private final Label visitsStat = new Label();
    private final Label monthStat = new Label();
    private final Label monthHint = new Label();
    private final Label daysStat = new Label();
    private final Label planLabel = new Label();
    private final Label perksLabel = new Label();
    private final Label validLabel = new Label();
    private final Label statusLabel = new Label();
    private final Label amountLabel = new Label();
    private final Label baseLabel = new Label();
    private final ComboBox<String> planBox = new ComboBox<>();
    private final ComboBox<PricingStrategy> pricingBox = new ComboBox<>();
    private final TableView<Payment> paymentTable = UiHelper.table("No payments yet. Pay for your plan to activate it.");

    // access
    private final Label accessMessage = new Label();
    private final Label accessStatus = new Label();
    private final StackPane gridHolder = new StackPane();
    private final TableView<AttendanceRecord> attendanceTable = UiHelper.table("No check-ins yet");

    // booking
    private final ToggleGroup trainerGroup = new ToggleGroup();
    private final ToggleGroup slotGroup = new ToggleGroup();
    private final FlowPane slotPane = new FlowPane(8, 8);
    private final TableView<Session> sessionTable = UiHelper.table("No sessions booked yet");

    public MemberView(GymFacade facade, Navigator navigator, Member member) {
        this.facade = facade;
        this.member = member;

        DashboardShell shell = new DashboardShell(facade, navigator, member.getName(), "Member \u00B7 " + member.getId());
        shell.addPage("Membership", Icons.CARD, membershipPage());
        shell.addPage("Gym access", Icons.DOOR, accessPage());
        shell.addPage("Book a session", Icons.CALENDAR, bookingPage());
        getChildren().add(shell);

        refresh();
    }

    // ---------- Membership ----------

    private VBox membershipPage() {
        planBox.getItems().addAll(facade.getPlanTypes());
        planBox.setOnAction(e -> updateAmount());
        pricingBox.getItems().addAll(facade.getPricingOptions());
        pricingBox.getSelectionModel().selectFirst();
        pricingBox.setOnAction(e -> updateAmount());

        amountLabel.getStyleClass().add("amount-big");
        baseLabel.getStyleClass().add("muted");
        Button payButton = new Button("Pay and renew");
        payButton.setOnAction(e -> pay());

        HBox selectors = new HBox(12, UiHelper.field("Plan", planBox), UiHelper.field("Pricing", pricingBox));
        HBox totalRow = new HBox(new VBox(4, UiHelper.fieldLabel("Amount to pay"), amountLabel, baseLabel),
                UiHelper.spacer(), payButton);
        totalRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox payCard = UiHelper.card("Pay or renew", "Student and senior discounts apply at checkout", selectors, totalRow);
        HBox.setHgrow(payCard, Priority.ALWAYS);

        cardHolder.setMinWidth(392);
        cardHolder.setAlignment(Pos.CENTER_LEFT);
        HBox top = new HBox(32, cardHolder, payCard);
        top.setAlignment(Pos.CENTER_LEFT);

        HBox stats = UiHelper.columns(
                UiHelper.stat("Total visits", visitsStat, "Since you joined"),
                UiHelper.stat("Visits this month", monthStat, null),
                UiHelper.stat("Days left on plan", daysStat, null));
        ((VBox) stats.getChildren().get(1)).getChildren().add(monthHint);
        monthHint.getStyleClass().add("stat-hint");

        GridPane details = new GridPane();
        details.setHgap(24);
        details.setVgap(12);
        addDetail(details, 0, "Plan", planLabel);
        addDetail(details, 1, "Perks", perksLabel);
        addDetail(details, 2, "Valid until", validLabel);
        details.add(key("Status"), 0, 3);
        details.add(statusLabel, 1, 3);
        perksLabel.setWrapText(true);
        VBox planCard = UiHelper.card("Plan details", null, details);
        planCard.setMinWidth(320);
        planCard.setMaxWidth(360);

        paymentTable.getColumns().add(UiHelper.monoColumn("Payment", Payment::getPaymentId));
        paymentTable.getColumns().add(UiHelper.monoColumn("Date", p -> p.getDate().format(DATE)));
        paymentTable.getColumns().add(UiHelper.column("Pricing", Payment::getPricingType));
        paymentTable.getColumns().add(UiHelper.monoColumn("Amount", p -> peso(p.getAmount())));
        paymentTable.getColumns().add(UiHelper.statusColumn("Status", p -> p.getStatus().name()));
        Button saveReceipt = new Button("Save receipt");
        saveReceipt.getStyleClass().add("secondary-button");
        saveReceipt.disableProperty().bind(paymentTable.getSelectionModel().selectedItemProperty().isNull());
        saveReceipt.setOnAction(e -> {
            Payment p = paymentTable.getSelectionModel().getSelectedItem();
            Exports.showReceipt(getScene().getWindow(), "Receipt " + p.getPaymentId(),
                    facade.receiptFor(member, p), facade.receiptFileName(p), false);
        });
        VBox historyCard = UiHelper.card("Payment history", "Select a payment to view or save its receipt",
                paymentTable, UiHelper.buttonRow(saveReceipt));
        HBox.setHgrow(historyCard, Priority.ALWAYS);

        HBox bottom = new HBox(16, planCard, historyCard);
        VBox.setVgrow(bottom, Priority.ALWAYS);
        return UiHelper.page(top, stats, bottom);
    }

    // ---------- Access ----------

    private VBox accessPage() {
        Button checkInButton = new Button("Check in");
        checkInButton.getStyleClass().add("big-button");
        checkInButton.setOnAction(e -> checkIn());

        Label hint = new Label("Your membership is checked at the door. Expired plans are turned away.");
        hint.getStyleClass().add("text-secondary");
        hint.setWrapText(true);

        accessMessage.setVisible(false);
        accessMessage.setManaged(false);

        HBox statusRow = new HBox(12, UiHelper.fieldLabel("Membership"), accessStatus);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        VBox checkCard = UiHelper.card("Front desk", null, statusRow, hint, UiHelper.spacer(), checkInButton, accessMessage);
        checkCard.setMinWidth(320);
        checkCard.setMaxWidth(360);

        VBox gridCard = UiHelper.card("Check-ins", "Every square is a day you trained", gridHolder);
        HBox.setHgrow(gridCard, Priority.ALWAYS);
        gridHolder.setAlignment(Pos.TOP_LEFT);

        attendanceTable.getColumns().add(UiHelper.monoColumn("Record", AttendanceRecord::getRecordId));
        attendanceTable.getColumns().add(UiHelper.monoColumn("Date", r -> r.getTimestamp().format(DATE)));
        attendanceTable.getColumns().add(UiHelper.monoColumn("Time", r -> r.getTimestamp().format(TIME)));
        VBox historyCard = UiHelper.card("Attendance", null, attendanceTable);
        VBox.setVgrow(historyCard, Priority.ALWAYS);

        return UiHelper.page(new HBox(16, checkCard, gridCard), historyCard);
    }

    // ---------- Booking ----------

    private VBox bookingPage() {
        HBox trainers = new HBox(12);
        for (Trainer t : facade.getTrainers()) {
            Label name = new Label(t.getName());
            name.getStyleClass().add("user-name");
            Label id = UiHelper.mono(t.getId(), "muted");
            HBox content = new HBox(12, UiHelper.avatar(t.getName(), 18), new VBox(2, name, id));
            content.setAlignment(Pos.CENTER_LEFT);
            ToggleButton pick = new ToggleButton(null, content);
            pick.setUserData(t);
            pick.setToggleGroup(trainerGroup);
            pick.getStyleClass().setAll("pick");
            pick.setMinWidth(220);
            trainers.getChildren().add(pick);
        }
        trainerGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                trainerGroup.selectToggle(old);
            } else {
                loadSlots();
            }
        });
        if (!trainerGroup.getToggles().isEmpty()) {
            trainerGroup.getToggles().get(0).setSelected(true);
        }

        Button bookButton = new Button("Request session");
        bookButton.setOnAction(e -> book());

        VBox bookCard = UiHelper.card("New booking", "Your trainer gets a notification and confirms the session",
                new VBox(8, UiHelper.fieldLabel("Trainer"), trainers),
                new VBox(8, UiHelper.fieldLabel("Open slots"), slotPane),
                UiHelper.buttonRow(bookButton));

        sessionTable.getColumns().add(UiHelper.monoColumn("Session", Session::getSessionId));
        sessionTable.getColumns().add(UiHelper.monoColumn("Slot", Session::getSlot));
        sessionTable.getColumns().add(UiHelper.column("Trainer", s -> s.getTrainer().getName()));
        sessionTable.getColumns().add(UiHelper.statusColumn("Status", s -> s.getStatus().name()));
        VBox sessionsCard = UiHelper.card("My sessions", null, sessionTable);
        VBox.setVgrow(sessionsCard, Priority.ALWAYS);

        loadSlots();
        return UiHelper.page(bookCard, sessionsCard);
    }

    // ---------- Helpers ----------

    private void addDetail(GridPane grid, int row, String key, Label value) {
        value.getStyleClass().add("detail-value");
        grid.add(key(key), 0, row);
        grid.add(value, 1, row);
    }

    private Label key(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("detail-key");
        l.setMinWidth(Label.USE_PREF_SIZE);
        return l;
    }

    private static String peso(double amount) {
        return "\u20B1" + String.format("%,.2f", amount);
    }

    private Trainer selectedTrainer() {
        return trainerGroup.getSelectedToggle() == null ? null : (Trainer) trainerGroup.getSelectedToggle().getUserData();
    }

    // ---------- Actions ----------

    private void pay() {
        PricingStrategy pricing = pricingBox.getValue();
        String chosenPlan = planBox.getValue();
        boolean active = facade.isMembershipActive(member);

        if (!active && chosenPlan != null && !chosenPlan.equals(member.getMembershipPlan().getPlanName())) {
            facade.changePlan(member, chosenPlan);
        } else if (active && chosenPlan != null && !chosenPlan.equals(member.getMembershipPlan().getPlanName())) {
            UiHelper.info("Plan change", "You can switch plans once the current one expires. "
                    + "Renewing your " + member.getMembershipPlan().getPlanName() + " plan instead.");
        }

        try {
            Payment payment = facade.payMembership(member, pricing);
            refresh();
            Exports.showReceipt(getScene().getWindow(), "Payment received",
                    facade.receiptFor(member, payment), facade.receiptFileName(payment), false);
        } catch (DataAccessException ex) {
            UiHelper.error("Payment failed", ex.getMessage());
        }
        refresh();
    }

    private void checkIn() {
        try {
            AttendanceRecord record = facade.checkIn(member);
            UiHelper.banner(accessMessage, "Checked in at " + record.getTimestamp().format(TIME), "success");
        } catch (MembershipExpiredException | DataAccessException ex) {
            UiHelper.banner(accessMessage, "Entry denied. " + ex.getMessage(), "error");
        }
        refresh();
    }

    private void book() {
        Trainer trainer = selectedTrainer();
        String slot = slotGroup.getSelectedToggle() == null ? null : (String) slotGroup.getSelectedToggle().getUserData();
        if (trainer == null || slot == null) {
            UiHelper.error("Booking", "Pick a trainer and an open slot.");
            return;
        }
        try {
            Session session = facade.bookSession(member, trainer, slot);
            UiHelper.info("Session requested", "Session " + session.getSessionId() + " is waiting for "
                    + trainer.getName() + " to confirm it.");
        } catch (MembershipExpiredException | SlotUnavailableException | DataAccessException ex) {
            UiHelper.error("Booking failed", ex.getMessage());
        }
        loadSlots();
        refresh();
    }

    private void loadSlots() {
        slotPane.getChildren().clear();
        slotGroup.getToggles().clear();
        Trainer trainer = selectedTrainer();
        if (trainer == null || trainer.getAvailability().isEmpty()) {
            Label none = new Label("No open slots for this trainer");
            none.getStyleClass().add("muted");
            slotPane.getChildren().add(none);
            return;
        }
        for (String slot : trainer.getAvailability()) {
            ToggleButton b = new ToggleButton(slot);
            b.setUserData(slot);
            b.setToggleGroup(slotGroup);
            b.getStyleClass().setAll("slot");
            slotPane.getChildren().add(b);
        }
        slotGroup.getToggles().get(0).setSelected(true);
    }

    private void updateAmount() {
        PricingStrategy pricing = pricingBox.getValue();
        String planType = planBox.getValue();
        if (pricing == null || planType == null) {
            amountLabel.setText("");
            baseLabel.setText("");
            return;
        }
        double base = facade.getPlanPrice(planType);
        amountLabel.setText(peso(pricing.apply(base)));
        baseLabel.setText(pricing.getName() + " \u00B7 base price " + peso(base));
    }

    private void refresh() {
        MembershipPlan plan = member.getMembershipPlan();
        boolean active = facade.isMembershipActive(member);
        String status = active ? "ACTIVE" : "EXPIRED";
        String valid = plan.getEndDate() == null ? "Not paid yet" : plan.getEndDate().format(DATE);

        cardHolder.getChildren().setAll(Moments.memberCard(member, active));
        gridHolder.getChildren().setAll(Moments.checkInGrid(member.getAttendanceRecords()));

        LocalDate today = LocalDate.now();
        YearMonth thisMonth = YearMonth.from(today);
        long now = member.getAttendanceRecords().stream()
                .filter(r -> YearMonth.from(r.getTimestamp()).equals(thisMonth)).count();
        long last = member.getAttendanceRecords().stream()
                .filter(r -> YearMonth.from(r.getTimestamp()).equals(thisMonth.minusMonths(1))).count();
        visitsStat.setText(String.valueOf(member.getAttendanceRecords().size()));
        monthStat.setText(String.valueOf(now));
        long diff = now - last;
        monthHint.setText(diff == 0 ? "Same as last month"
                : (diff > 0 ? diff + " more" : -diff + " fewer") + " than last month");
        long daysLeft = plan.getEndDate() == null ? 0 : Math.max(0, ChronoUnit.DAYS.between(today, plan.getEndDate()));
        daysStat.setText(String.valueOf(daysLeft));
        daysStat.getStyleClass().remove("stat-value-accent");
        if (active) {
            daysStat.getStyleClass().add("stat-value-accent");
        }

        UiHelper.setStatus(statusLabel, status);
        UiHelper.setStatus(accessStatus, status);
        planLabel.setText(plan.getPlanName() + " \u00B7 " + peso(plan.getPrice()));
        perksLabel.setText(plan.getPerks());
        validLabel.setText(valid);
        planBox.setValue(plan.getPlanName());
        updateAmount();

        paymentTable.getItems().setAll(member.getPaymentHistory());
        attendanceTable.getItems().setAll(member.getAttendanceRecords());
        sessionTable.getItems().setAll(facade.getSessionsOf(member));
    }
}
