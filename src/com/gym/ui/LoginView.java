package com.gym.ui;

import com.gym.exception.DataAccessException;
import com.gym.facade.GymFacade;
import com.gym.model.Admin;
import com.gym.model.Member;
import com.gym.model.Person;
import com.gym.model.Trainer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.List;

public class LoginView extends GridPane {
    private final GymFacade facade;
    private final Navigator navigator;
    private final ComboBox<String> roleBox = new ComboBox<>();
    private final ComboBox<Person> accountBox = new ComboBox<>();
    private final Text message = new Text();

    public LoginView(GymFacade facade, Navigator navigator) {
        this.facade = facade;
        this.navigator = navigator;

        setAlignment(Pos.CENTER);
        setHgap(10);
        setVgap(12);
        setPadding(new Insets(25));
        getStyleClass().add("login-pane");

        Text title = new Text("Gym Membership System");
        title.setId("login-title");
        add(title, 0, 0, 2, 1);

        Label subtitle = new Label("Choose your role and account to continue");
        subtitle.getStyleClass().add("muted");
        add(subtitle, 0, 1, 2, 1);

        add(new Label("Login as:"), 0, 2);
        roleBox.getItems().addAll("Member", "Trainer", "Admin");
        roleBox.setValue("Member");
        roleBox.setMaxWidth(Double.MAX_VALUE);
        roleBox.setOnAction(e -> loadAccounts());
        add(roleBox, 1, 2);

        add(new Label("Account:"), 0, 3);
        accountBox.setMaxWidth(Double.MAX_VALUE);
        accountBox.setPrefWidth(240);
        add(accountBox, 1, 3);

        Button registerButton = new Button("Register new member");
        registerButton.getStyleClass().add("secondary-button");
        registerButton.setOnAction(e -> openRegistration());

        Button continueButton = new Button("Continue");
        continueButton.setDefaultButton(true);
        continueButton.setOnAction(e -> continueLogin());

        HBox buttons = new HBox(10, registerButton, continueButton);
        buttons.setAlignment(Pos.BOTTOM_RIGHT);
        add(buttons, 1, 4);

        message.setId("login-message");
        add(message, 1, 5);

        Label dataSource = new Label(facade.getDataSourceStatus());
        boolean online = facade.getStartupWarning() == null && !facade.getDataSourceStatus().startsWith("Offline");
        dataSource.getStyleClass().add(online ? "db-online" : "db-offline");
        add(dataSource, 0, 6, 2, 1);
        if (facade.getStartupWarning() != null) {
            Label warning = new Label(facade.getStartupWarning());
            warning.setWrapText(true);
            warning.setMaxWidth(380);
            warning.getStyleClass().add("error-text");
            add(warning, 0, 7, 2, 1);
        }

        loadAccounts();
    }

    private void loadAccounts() {
        List<Person> accounts = new ArrayList<>();
        switch (roleBox.getValue()) {
            case "Trainer": accounts.addAll(facade.getTrainers()); break;
            case "Admin":   accounts.addAll(facade.getAdmins()); break;
            default:        accounts.addAll(facade.getMembers()); break;
        }
        accountBox.getItems().setAll(accounts);
        if (!accounts.isEmpty()) {
            accountBox.setValue(accounts.get(0));
        }
    }

    private void continueLogin() {
        Person selected = accountBox.getValue();
        if (selected == null) {
            message.setText("Please select an account.");
            return;
        }
        if (selected instanceof Member) {
            navigator.showMemberDashboard((Member) selected);
        } else if (selected instanceof Trainer) {
            navigator.showTrainerDashboard((Trainer) selected);
        } else if (selected instanceof Admin) {
            navigator.showAdminDashboard((Admin) selected);
        }
    }

    private void openRegistration() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Register Membership");
        dialog.setHeaderText("New member sign-up");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField nameField = new TextField();
        TextField emailField = new TextField();
        TextField contactField = new TextField();
        ComboBox<String> planBox = new ComboBox<>();
        planBox.getItems().addAll(facade.getPlanTypes());
        planBox.setValue("Monthly");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(10));
        form.addRow(0, new Label("Full name:"), nameField);
        form.addRow(1, new Label("Email:"), emailField);
        form.addRow(2, new Label("Contact no.:"), contactField);
        form.addRow(3, new Label("Plan:"), planBox);
        dialog.getDialogPane().setContent(form);

        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) {
                return;
            }
            try {
                Member member = facade.registerMember(nameField.getText(), emailField.getText(),
                        contactField.getText(), planBox.getValue());
                roleBox.setValue("Member");
                loadAccounts();
                accountBox.setValue(member);
                message.setText("Registered " + member.getName() + ". Pay for the plan to activate it.");
            } catch (IllegalArgumentException | DataAccessException ex) {
                UiHelper.error("Registration failed", ex.getMessage());
            }
        });
    }
}
