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
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

public class MemberView extends BorderPane {
    private final GymFacade facade;
    private final Member member;

    private final Label planLabel = new Label();
    private final Label perksLabel = new Label();
    private final Label validLabel = new Label();
    private final Label statusLabel = new Label();
    private final Label amountLabel = new Label();
    private final ComboBox<String> planBox = new ComboBox<>();
    private final ComboBox<PricingStrategy> pricingBox = new ComboBox<>();
    private final ListView<Payment> paymentList = new ListView<>();

    private final Label accessMessage = new Label();
    private final ListView<AttendanceRecord> attendanceList = new ListView<>();

    private final ComboBox<Trainer> trainerBox = new ComboBox<>();
    private final ComboBox<String> slotBox = new ComboBox<>();
    private final ListView<Session> sessionList = new ListView<>();

    public MemberView(GymFacade facade, Navigator navigator, Member member) {
        this.facade = facade;
        this.member = member;

        setTop(UiHelper.header("Welcome, " + member.getName(), "Member " + member.getId(), navigator));

        TabPane tabs = new TabPane(membershipTab(), accessTab(), bookingTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);

        refresh();
    }

    private Tab membershipTab() {
        GridPane info = new GridPane();
        info.setHgap(12);
        info.setVgap(8);
        info.addRow(0, new Label("Current plan:"), planLabel);
        info.addRow(1, new Label("Perks:"), perksLabel);
        info.addRow(2, new Label("Valid until:"), validLabel);
        info.addRow(3, new Label("Status:"), statusLabel);
        info.getStyleClass().add("card");

        planBox.getItems().addAll(facade.getPlanTypes());
        planBox.setOnAction(e -> updateAmount());
        pricingBox.getItems().addAll(facade.getPricingOptions());
        pricingBox.getSelectionModel().selectFirst();
        pricingBox.setOnAction(e -> updateAmount());

        Button payButton = new Button("Pay / Renew");
        payButton.setOnAction(e -> pay());

        HBox payRow = new HBox(10, new Label("Plan:"), planBox, new Label("Pricing:"), pricingBox, payButton);
        payRow.setAlignment(Pos.CENTER_LEFT);

        Label historyTitle = new Label("Payment history");
        historyTitle.getStyleClass().add("section-title");
        paymentList.setPrefHeight(150);

        return new Tab("Membership", UiHelper.tabBody(info, payRow, amountLabel, historyTitle, paymentList));
    }

    private Tab accessTab() {
        Button checkInButton = new Button("Check in at gym");
        checkInButton.setOnAction(e -> checkIn());

        Label historyTitle = new Label("My attendance");
        historyTitle.getStyleClass().add("section-title");
        accessMessage.setWrapText(true);

        return new Tab("Gym Access", UiHelper.tabBody(checkInButton, accessMessage, historyTitle, attendanceList));
    }

    private Tab bookingTab() {
        trainerBox.getItems().addAll(facade.getTrainers());
        trainerBox.setOnAction(e -> loadSlots());
        trainerBox.getSelectionModel().selectFirst();

        Button bookButton = new Button("Book session");
        bookButton.setOnAction(e -> book());

        HBox row = new HBox(10, new Label("Trainer:"), trainerBox, new Label("Slot:"), slotBox, bookButton);
        row.setAlignment(Pos.CENTER_LEFT);

        Label sessionsTitle = new Label("My sessions");
        sessionsTitle.getStyleClass().add("section-title");

        loadSlots();
        return new Tab("Book Session", UiHelper.tabBody(row, sessionsTitle, sessionList));
    }

    private void pay() {
        PricingStrategy pricing = pricingBox.getValue();
        String chosenPlan = planBox.getValue();
        boolean active = facade.isMembershipActive(member);

        if (!active && chosenPlan != null && !chosenPlan.equals(member.getMembershipPlan().getPlanName())) {
            facade.changePlan(member, chosenPlan);
        } else if (active && chosenPlan != null && !chosenPlan.equals(member.getMembershipPlan().getPlanName())) {
            UiHelper.info("Plan change", "You can only switch plans once the current one expires. "
                    + "Renewing your " + member.getMembershipPlan().getPlanName() + " plan instead.");
        }

        try {
            Payment payment = facade.payMembership(member, pricing);
            UiHelper.info("Payment successful", "Paid P" + String.format("%,.2f", payment.getAmount())
                    + ". Membership is active until " + member.getMembershipPlan().getEndDate() + ".");
        } catch (DataAccessException ex) {
            UiHelper.error("Payment failed", ex.getMessage());
        }
        refresh();
    }

    private void checkIn() {
        try {
            AttendanceRecord record = facade.checkIn(member);
            accessMessage.getStyleClass().setAll("label", "success-text");
            accessMessage.setText("Access granted. Attendance logged at " + record.getTimestamp().toLocalTime().withNano(0) + ".");
        } catch (MembershipExpiredException | DataAccessException ex) {
            accessMessage.getStyleClass().setAll("label", "error-text");
            accessMessage.setText(ex.getMessage());
        }
        refresh();
    }

    private void book() {
        Trainer trainer = trainerBox.getValue();
        String slot = slotBox.getValue();
        if (trainer == null || slot == null) {
            UiHelper.error("Booking", "Please pick a trainer and an available slot.");
            return;
        }
        try {
            Session session = facade.bookSession(member, trainer, slot);
            UiHelper.info("Booking sent", "Session " + session.getSessionId() + " requested. "
                    + trainer.getName() + " has been notified and will confirm it.");
        } catch (MembershipExpiredException | SlotUnavailableException | DataAccessException ex) {
            UiHelper.error("Booking failed", ex.getMessage());
        }
        loadSlots();
        refresh();
    }

    private void loadSlots() {
        Trainer trainer = trainerBox.getValue();
        slotBox.getItems().clear();
        if (trainer != null) {
            slotBox.getItems().addAll(trainer.getAvailability());
            slotBox.getSelectionModel().selectFirst();
        }
    }

    private void updateAmount() {
        PricingStrategy pricing = pricingBox.getValue();
        String planType = planBox.getValue();
        if (pricing == null || planType == null) {
            amountLabel.setText("");
            return;
        }
        double base = facade.getPlanPrice(planType);
        amountLabel.setText("Amount to pay: P" + String.format("%,.2f", pricing.apply(base))
                + "  (base price P" + String.format("%,.2f", base) + ")");
    }

    private void refresh() {
        MembershipPlan plan = member.getMembershipPlan();
        boolean active = facade.isMembershipActive(member);
        planLabel.setText(plan.getPlanName() + " (P" + String.format("%,.2f", plan.getPrice()) + ")");
        perksLabel.setText(plan.getPerks());
        validLabel.setText(plan.getEndDate() == null ? "Not yet paid" : plan.getEndDate().toString());
        statusLabel.setText(active ? "ACTIVE" : "EXPIRED");
        statusLabel.getStyleClass().setAll("label", active ? "badge-active" : "badge-expired");
        planBox.setValue(plan.getPlanName());
        updateAmount();

        paymentList.getItems().setAll(member.getPaymentHistory());
        attendanceList.getItems().setAll(member.getAttendanceRecords());
        sessionList.getItems().setAll(facade.getSessionsOf(member));
    }
}
