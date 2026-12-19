package com.gym.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Tooltip;

import java.util.prefs.Preferences;

/**
 * Light and dark mode. The stylesheet defines every colour twice, on .root and .root.light,
 * so a theme is one style class on the scene root. The choice is remembered between runs.
 */
public final class Theme {
    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static final String KEY = "lightMode";
    private static boolean light = PREFS.getBoolean(KEY, false);

    private Theme() { }

    public static boolean isLight() {
        return light;
    }

    /** Puts the current theme on a scene root or dialog pane. */
    public static void apply(Parent root) {
        root.getStyleClass().remove("light");
        if (light) {
            root.getStyleClass().add("light");
        }
    }

    public static void apply(Dialog<?> dialog) {
        apply(dialog.getDialogPane());
    }

    /** A small sun/moon button that flips the theme for the whole window. */
    public static Button toggleButton() {
        Button button = new Button();
        button.getStyleClass().setAll("theme-button");
        update(button);
        button.setOnAction(e -> {
            light = !light;
            PREFS.putBoolean(KEY, light);
            if (button.getScene() != null) {
                apply(button.getScene().getRoot());
            }
            update(button);
        });
        return button;
    }

    private static void update(Button button) {
        Node icon = Icons.of(light ? Icons.MOON : Icons.SUN);
        button.setGraphic(icon);
        button.setTooltip(new Tooltip(light ? "Switch to dark mode" : "Switch to light mode"));
    }
}
