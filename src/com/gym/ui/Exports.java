package com.gym.ui;

import javafx.geometry.Insets;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Saving files and printing receipts from the UI. */
public final class Exports {
    private Exports() { }

    /**
     * Asks where to save and writes the text there.
     * Returns the file written, or null when the user cancels.
     */
    public static File saveText(Window owner, String title, String fileName, String extension, String content) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.setInitialFileName(fileName);
        String desc = extension.equals("csv") ? "CSV spreadsheet (*.csv)" : "Text file (*.txt)";
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(desc, "*." + extension));
        File home = new File(System.getProperty("user.home"), "Documents");
        if (home.isDirectory()) {
            chooser.setInitialDirectory(home);
        }
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return null;
        }
        try {
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            UiHelper.error("Could not save", "Saving to " + file + " failed: " + e.getMessage());
            return null;
        }
    }

    /** Saves a CSV export and confirms where it went. */
    public static void exportCsv(Window owner, String what, String fileName, String csv) {
        File file = saveText(owner, "Export " + what, fileName, "csv", csv);
        if (file != null) {
            UiHelper.info("Export complete", what + " saved to " + file.getAbsolutePath());
        }
    }

    /** Sends a text receipt to a printer chosen in the system print dialog. */
    public static void print(Window owner, String receipt) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            UiHelper.error("Print receipt", "No printer is available on this computer.");
            return;
        }
        if (!job.showPrintDialog(owner)) {
            return;
        }
        // Printed nodes are not in the scene, so they are styled in code: black on white.
        Label text = new Label(receipt);
        text.setFont(Font.font("Consolas", 11));
        text.setTextFill(Color.BLACK);
        StackPane page = new StackPane(text);
        page.setPadding(new Insets(24));
        page.setStyle("-fx-background-color: white;");
        PageLayout layout = job.getJobSettings().getPageLayout();
        page.setPrefWidth(layout.getPrintableWidth());
        if (job.printPage(page)) {
            job.endJob();
        } else {
            UiHelper.error("Print receipt", "The printer did not accept the receipt.");
        }
    }

    /**
     * Shows a receipt with a Save button, and a Print button when allowPrint is true.
     * The dialog stays open after saving or printing.
     */
    public static void showReceipt(Window owner, String title, String receipt, String fileName, boolean allowPrint) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        ButtonType save = new ButtonType("Save receipt", ButtonBar.ButtonData.LEFT);
        ButtonType print = new ButtonType("Print", ButtonBar.ButtonData.LEFT);
        dialog.getDialogPane().getButtonTypes().add(save);
        if (allowPrint) {
            dialog.getDialogPane().getButtonTypes().add(print);
        }
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        UiHelper.style(dialog);

        Label text = new Label(receipt);
        text.getStyleClass().addAll("mono", "receipt-text");
        StackPane paper = new StackPane(text);
        paper.getStyleClass().add("receipt-paper");
        dialog.getDialogPane().setContent(paper);

        Node saveButton = dialog.getDialogPane().lookupButton(save);
        ((Button) saveButton).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            e.consume();
            File file = saveText(dialog.getDialogPane().getScene().getWindow(), "Save receipt", fileName, "txt", receipt);
            if (file != null) {
                ((Button) saveButton).setText("Saved");
                ((Button) saveButton).setDisable(true);
            }
        });
        if (allowPrint) {
            Button printButton = (Button) dialog.getDialogPane().lookupButton(print);
            printButton.getStyleClass().add("secondary-button");
            printButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
                e.consume();
                print(dialog.getDialogPane().getScene().getWindow(), receipt);
            });
        }
        dialog.showAndWait();
    }
}
