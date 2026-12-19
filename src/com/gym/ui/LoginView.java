package com.gym.ui;

import com.gym.exception.AuthenticationException;
import com.gym.exception.DataAccessException;
import com.gym.facade.GymFacade;
import com.gym.model.Admin;
import com.gym.model.Member;
import com.gym.model.Person;
import com.gym.model.Trainer;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView extends HBox {
    private final GymFacade facade;
    private final Navigator navigator;
    private final ToggleGroup roleGroup = new ToggleGroup();
    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Label error = new Label();
    private final Label message = new Label();

    public LoginView(GymFacade facade, Navigator navigator) {
        this.facade = facade;
        this.navigator = navigator;
        getStyleClass().add("login");

        StackPane visual = visual();
        VBox form = form();
        Button themeButton = Theme.toggleButton();
        StackPane formSide = new StackPane(form, themeButton);
        StackPane.setAlignment(themeButton, Pos.TOP_RIGHT);
        StackPane.setMargin(themeButton, new Insets(-16, -40, 0, 0));
        formSide.setAlignment(Pos.CENTER_LEFT);
        formSide.setPadding(new Insets(48, 64, 48, 32));

        UiHelper.grow(visual);
        UiHelper.grow(formSide);
        getChildren().addAll(visual, formSide);
    }

    /** The membership card, large, on its own calm field. */
    private StackPane visual() {
        Member sample = facade.getMembers().isEmpty() ? null : facade.getMembers().get(0);
        boolean active = sample != null && facade.isMembershipActive(sample);
        StackPane card = Moments.memberCard(sample, active);
        card.setScaleX(1.2);
        card.setScaleY(1.2);
        card.setRotate(-6);

        Node mark = Icons.of(Icons.DUMBBELL, 24);
        mark.getStyleClass().add("logo-mark");
        Label name = new Label("Gym Membership");
        name.getStyleClass().add("brand-name");
        HBox brand = new HBox(12, mark, name);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);
        StackPane.setAlignment(brand, Pos.TOP_LEFT);
        StackPane.setMargin(brand, new Insets(40, 0, 0, 48));

        StackPane visual = new StackPane(card, brand);
        visual.getStyleClass().add("login-visual");
        return visual;
    }

    private VBox form() {
        Label headline = new Label("Memberships, door check-ins and trainer bookings in one place");
        headline.getStyleClass().add("login-headline");
        headline.setWrapText(true);
        headline.setMinHeight(Label.USE_PREF_SIZE);
        Label sub = new Label("Log in with your gym account");
        sub.getStyleClass().add("login-sub");

        HBox roles = new HBox(4);
        roles.getStyleClass().add("segmented");
        for (String role : new String[] {"Member", "Trainer", "Admin"}) {
            ToggleButton t = new ToggleButton(role);
            t.setUserData(role);
            t.setToggleGroup(roleGroup);
            t.getStyleClass().setAll("segment");
            t.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(t, Priority.ALWAYS);
            roles.getChildren().add(t);
        }
        roleGroup.getToggles().get(0).setSelected(true);
        // Keep one role selected at all times.
        roleGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                roleGroup.selectToggle(old);
            }
            clearError();
        });

        usernameField.setPromptText("Username");
        passwordField.setPromptText("Password");
        usernameField.textProperty().addListener((o, a, b) -> clearError());
        passwordField.textProperty().addListener((o, a, b) -> clearError());
        usernameField.setOnAction(e -> passwordField.requestFocus());

        error.setWrapText(true);
        error.getStyleClass().add("error-line");
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.textProperty().isNotEmpty());

        Button continueButton = new Button("Log in");
        continueButton.getStyleClass().add("big-button");
        continueButton.setDefaultButton(true);
        continueButton.setMaxWidth(Double.MAX_VALUE);
        continueButton.setOnAction(this::login);

        Button registerButton = new Button("Register a new member");
        registerButton.getStyleClass().addAll("secondary-button", "big-button");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setOnAction(e -> openRegistration());

        message.setWrapText(true);
        message.getStyleClass().add("login-note");
        message.managedProperty().bind(message.textProperty().isNotEmpty());

        Label demoHint = new Label("Demo accounts are listed in demo-accounts.txt");
        demoHint.getStyleClass().add("source-line");
        Label sourceLine = UiHelper.dataSource(facade);
        if (facade.getStartupWarning() != null) {
            // The full database error is long; keep it one hover away.
            javafx.scene.control.Tooltip tip = new javafx.scene.control.Tooltip(facade.getStartupWarning());
            tip.setWrapText(true);
            tip.setMaxWidth(420);
            sourceLine.setTooltip(tip);
        }
        VBox source = new VBox(8, demoHint, sourceLine);

        VBox form = new VBox(24,
                new VBox(12, headline, sub),
                new VBox(16,
                        new VBox(8, UiHelper.fieldLabel("Log in as"), roles),
                        new VBox(8, UiHelper.fieldLabel("Username"), usernameField),
                        new VBox(8, UiHelper.fieldLabel("Password"), passwordField),
                        error),
                new VBox(12, continueButton, registerButton, message),
                source);
        form.setMaxWidth(420);
        form.setMaxHeight(VBox.USE_PREF_SIZE);
        return form;
    }

    private String selectedRole() {
        return (String) roleGroup.getSelectedToggle().getUserData();
    }

    private void clearError() {
        error.setText("");
        usernameField.getStyleClass().remove("invalid");
        passwordField.getStyleClass().remove("invalid");
    }

    private void login(ActionEvent e) {
        clearError();
        message.setText("");
        try {
            Person person = facade.login(selectedRole(), usernameField.getText(), passwordField.getText());
            if (person instanceof Member) {
                navigator.showMemberDashboard((Member) person);
            } else if (person instanceof Trainer) {
                navigator.showTrainerDashboard((Trainer) person);
            } else if (person instanceof Admin) {
                navigator.showAdminDashboard((Admin) person);
            }
        } catch (AuthenticationException ex) {
            error.setText(ex.getMessage());
            switch (ex.getField()) {
                case USERNAME:
                    usernameField.getStyleClass().add("invalid");
                    usernameField.requestFocus();
                    break;
                case PASSWORD:
                    passwordField.clear(); // clearing fires the listener that wipes the error, so set it after
                    error.setText(ex.getMessage());
                    passwordField.getStyleClass().add("invalid");
                    passwordField.requestFocus();
                    break;
                default:
                    break;
            }
        }
    }

    private void openRegistration() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Register a new member");
        dialog.setHeaderText("Register a new member");
        ButtonType registerType = new ButtonType("Register", ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().addAll(registerType, ButtonType.CANCEL);
        UiHelper.style(dialog);

        TextField nameField = new TextField();
        nameField.setPromptText("Full name");
        TextField emailField = new TextField();
        emailField.setPromptText("name@email.com");
        TextField contactField = new TextField();
        contactField.setPromptText("09XXXXXXXXX");
        ComboBox<String> planBox = new ComboBox<>();
        planBox.getItems().addAll(facade.getPlanTypes());
        planBox.setValue("Monthly");
        TextField userField = new TextField();
        userField.setPromptText("3 to 20 characters");
        PasswordField passField = new PasswordField();
        passField.setPromptText("At least 6 characters");
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Repeat password");

        Label formError = new Label();
        formError.setWrapText(true);
        formError.setMaxWidth(420);
        formError.getStyleClass().add("error-line");

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(12);
        form.addRow(0, UiHelper.fieldLabel("Full name"), nameField);
        form.addRow(1, UiHelper.fieldLabel("Email"), emailField);
        form.addRow(2, UiHelper.fieldLabel("Contact number"), contactField);
        form.addRow(3, UiHelper.fieldLabel("Plan"), planBox);
        form.addRow(4, UiHelper.fieldLabel("Username"), userField);
        form.addRow(5, UiHelper.fieldLabel("Password"), passField);
        form.addRow(6, UiHelper.fieldLabel("Confirm password"), confirmField);
        form.add(formError, 0, 7, 2, 1);
        nameField.setPrefWidth(280);
        planBox.setMaxWidth(Double.MAX_VALUE);
        dialog.getDialogPane().setContent(form);

        // Validate before the dialog closes, so mistakes can be fixed in place.
        final Member[] created = new Member[1];
        Button registerButton = (Button) dialog.getDialogPane().lookupButton(registerType);
        registerButton.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                created[0] = facade.registerMemberWithLogin(nameField.getText(), emailField.getText(),
                        contactField.getText(), planBox.getValue(), userField.getText(),
                        passField.getText(), confirmField.getText());
            } catch (IllegalArgumentException | DataAccessException ex) {
                formError.setText(ex.getMessage());
                ev.consume();
            }
        });

        dialog.showAndWait();
        if (created[0] != null) {
            roleGroup.getToggles().get(0).setSelected(true);
            usernameField.setText(userField.getText().trim());
            passwordField.clear();
            passwordField.requestFocus();
            message.setText(created[0].getName() + " is registered. Log in, then pay for the plan to activate it.");
        }
    }
}
