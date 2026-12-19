package com.gym.ui;

import com.gym.facade.GymFacade;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.function.Function;

/** Shared building blocks so every screen uses the same look. */
public final class UiHelper {
    private UiHelper() { }

    // ---------- Dialogs ----------

    public static void info(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public static void error(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        style(alert);
        alert.showAndWait();
    }

    /** Applies the app stylesheet to a dialog, which otherwise opens with the default theme. */
    public static void style(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(stylesheet());
        dialog.setGraphic(null);
        Theme.apply(dialog);
        dialog.getDialogPane().setMinWidth(420);
    }

    public static String stylesheet() {
        return UiHelper.class.getResource("style.css").toExternalForm();
    }

    // ---------- Layout ----------

    public static VBox page(Node... children) {
        VBox box = new VBox(24, children);
        box.getStyleClass().add("page");
        return box;
    }

    public static VBox card(String title, String subtitle, Node... children) {
        VBox box = new VBox(16);
        box.getStyleClass().add("card");
        if (title != null) {
            Label t = new Label(title);
            t.getStyleClass().add("card-title");
            VBox head = new VBox(4, t);
            if (subtitle != null) {
                Label s = new Label(subtitle);
                s.getStyleClass().add("card-subtitle");
                s.setWrapText(true);
                head.getChildren().add(s);
            }
            box.getChildren().add(head);
        }
        box.getChildren().addAll(children);
        return box;
    }

    /** Equal-width columns that share the available space. */
    public static HBox columns(Node... nodes) {
        HBox row = new HBox(16, nodes);
        for (Node n : nodes) {
            grow(n);
        }
        return row;
    }

    /** Lets a node take a share of an HBox's width. */
    public static void grow(Node n) {
        HBox.setHgrow(n, Priority.ALWAYS);
        if (n instanceof Region) {
            ((Region) n).setMaxWidth(Double.MAX_VALUE);
            ((Region) n).setPrefWidth(0);
        }
    }

    /** A number card: label, figure, and an optional line saying what it compares to. */
    public static VBox stat(String label, Label value, String hint) {
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        value.getStyleClass().add("stat-value");
        VBox card = new VBox(8, l, value);
        if (hint != null) {
            Label h = new Label(hint);
            h.getStyleClass().add("stat-hint");
            card.getChildren().add(h);
        }
        card.getStyleClass().add("stat");
        return card;
    }

    public static Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    /** Label stacked above a control. */
    public static VBox field(String label, Region control) {
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(8, fieldLabel(label), control);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    public static Label mono(String text, String... classes) {
        Label l = new Label(text);
        l.getStyleClass().add("mono");
        l.getStyleClass().addAll(classes);
        return l;
    }

    public static StackPane avatar(String name, double radius) {
        Circle circle = new Circle(radius);
        circle.getStyleClass().add("avatar-circle");
        Label initials = new Label(initials(name));
        initials.getStyleClass().add("avatar-text");
        return new StackPane(circle, initials);
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    // ---------- Status ----------

    /** A status as a small coloured dot plus sentence-case text. */
    public static Label status(String value) {
        Label l = new Label();
        setStatus(l, value);
        return l;
    }

    public static void setStatus(Label label, String value) {
        String v = value == null ? "" : value.toUpperCase();
        Circle dot = new Circle(4);
        dot.getStyleClass().add(dotClass(v));
        label.setGraphic(dot);
        label.setText(v.isEmpty() ? "" : v.charAt(0) + v.substring(1).toLowerCase());
        label.getStyleClass().setAll("label", "status");
    }

    private static String dotClass(String v) {
        switch (v) {
            case "ACTIVE":
            case "CONFIRMED":
            case "COMPLETED": return "dot-positive";
            case "EXPIRED":
            case "CANCELLED":
            case "FAILED": return "dot-negative";
            case "REQUESTED":
            case "PENDING": return "dot-waiting";
            default: return "dot-neutral";
        }
    }

    public static void banner(Label label, String text, String kind) {
        label.setText(text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().setAll("label", "banner", "banner-" + kind);
        label.setVisible(true);
        label.setManaged(true);
    }

    /** One quiet line saying where the data comes from. */
    public static Label dataSource(GymFacade facade) {
        boolean online = facade.getStartupWarning() == null
                && !facade.getDataSourceStatus().startsWith("Offline");
        Circle dot = new Circle(4);
        dot.getStyleClass().add(online ? "dot-positive" : "dot-waiting");
        Label l = new Label(facade.getDataSourceStatus(), dot);
        l.setGraphicTextGap(8);
        l.getStyleClass().add("source-line");
        return l;
    }

    // ---------- Tables ----------

    public static <T> TableView<T> table(String emptyText) {
        TableView<T> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Label empty = new Label(emptyText);
        empty.getStyleClass().add("empty-state");
        table.setPlaceholder(empty);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setMinHeight(220);
        return table;
    }

    public static <T> TableColumn<T, String> column(String name, Function<T, String> value) {
        TableColumn<T, String> col = new TableColumn<>(name);
        col.setCellValueFactory(data -> new SimpleStringProperty(value.apply(data.getValue())));
        col.setReorderable(false);
        return col;
    }

    /** IDs, dates, times and amounts read like logbook entries. */
    public static <T> TableColumn<T, String> monoColumn(String name, Function<T, String> value) {
        TableColumn<T, String> col = column(name, value);
        col.getStyleClass().add("mono");
        return col;
    }

    public static <T> TableColumn<T, String> statusColumn(String name, Function<T, String> value) {
        TableColumn<T, String> col = column(name, value);
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : status(item));
            }
        });
        return col;
    }

    public static HBox buttonRow(Node... nodes) {
        HBox row = new HBox(8, nodes);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
