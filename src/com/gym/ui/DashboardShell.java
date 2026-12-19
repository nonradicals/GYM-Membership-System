package com.gym.ui;

import com.gym.facade.GymFacade;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Sidebar + top bar frame shared by the member, trainer and admin dashboards. */
public class DashboardShell extends BorderPane {
    /** The one easing curve used for motion, cubic-bezier(0.22, 1, 0.36, 1). */
    static final Interpolator EASE = Interpolator.SPLINE(0.22, 1, 0.36, 1);

    private record Page(String title, Node content) { }

    private final VBox navBox = new VBox(4);
    private final Label pageTitle = new Label();
    private final ScrollPane scroll = new ScrollPane();
    private final List<Page> pages = new ArrayList<>();
    private final List<Button> navButtons = new ArrayList<>();

    public DashboardShell(GymFacade facade, Navigator navigator, String userName, String roleLabel) {
        setLeft(sidebar(navigator, userName, roleLabel));
        setCenter(main(facade));
    }

    private VBox sidebar(Navigator navigator, String userName, String roleLabel) {
        Node mark = Icons.of(Icons.DUMBBELL, 24);
        mark.getStyleClass().add("logo-mark");
        Label name = new Label("Gym Membership");
        name.getStyleClass().add("brand-name");
        HBox brand = new HBox(12, mark, name);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setStyle("-fx-padding: 0 12 0 12;");

        Label user = new Label(userName);
        user.getStyleClass().add("user-name");
        Label role = new Label(roleLabel);
        role.getStyleClass().add("user-role");
        VBox userText = new VBox(2, user, role);
        userText.setPadding(new javafx.geometry.Insets(0, 0, 0, 8));
        HBox.setHgrow(userText, Priority.ALWAYS);

        Button logout = new Button(null, Icons.of(Icons.LOGOUT));
        logout.getStyleClass().setAll("logout-button");
        logout.setTooltip(new Tooltip("Log out"));
        logout.setOnAction(e -> navigator.showLogin());

        HBox userRow = new HBox(4, UiHelper.avatar(userName, 18), userText, logout);
        userRow.setAlignment(Pos.CENTER_LEFT);
        userRow.getStyleClass().add("user-row");

        VBox side = new VBox(32, brand, navBox, UiHelper.spacer(), userRow);
        side.getStyleClass().add("sidebar");
        side.setMinWidth(256);
        side.setPrefWidth(256);
        return side;
    }

    private BorderPane main(GymFacade facade) {
        pageTitle.getStyleClass().add("page-title");

        Label date = new Label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")));
        date.getStyleClass().add("date-label");

        HBox topbar = new HBox(16, pageTitle, UiHelper.spacer(), UiHelper.dataSource(facade), date, Theme.toggleButton());
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.getStyleClass().add("topbar");

        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.getStyleClass().add("content-scroll");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        BorderPane main = new BorderPane(scroll);
        main.setTop(topbar);
        return main;
    }

    /** Adds a page to the sidebar and returns its nav button (e.g. to show a count). */
    public Button addPage(String title, String icon, Node content) {
        int index = pages.size();
        pages.add(new Page(title, content));
        Button button = new Button(title, Icons.of(icon));
        button.getStyleClass().setAll("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(e -> select(index));
        navButtons.add(button);
        navBox.getChildren().add(button);
        if (index == 0) {
            select(0);
        }
        return button;
    }

    public void select(int index) {
        Page page = pages.get(index);
        pageTitle.setText(page.title());
        scroll.setContent(page.content());
        scroll.setVvalue(0);
        for (int i = 0; i < navButtons.size(); i++) {
            navButtons.get(i).getStyleClass().remove("nav-button-active");
            if (i == index) {
                navButtons.get(i).getStyleClass().add("nav-button-active");
            }
        }
        enter(page.content());
    }

    /** One short fade and rise when a page opens. */
    private static void enter(Node node) {
        FadeTransition fade = new FadeTransition(Duration.millis(320), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(EASE);
        TranslateTransition rise = new TranslateTransition(Duration.millis(320), node);
        rise.setFromY(8);
        rise.setToY(0);
        rise.setInterpolator(EASE);
        new ParallelTransition(fade, rise).play();
    }
}
