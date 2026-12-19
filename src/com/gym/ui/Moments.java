package com.gym.ui;

import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The few rich elements of the UI: the membership card, the check-in grid and the week chart. */
public final class Moments {
    private Moments() { }

    private static final DateTimeFormatter CARD_DATE = DateTimeFormatter.ofPattern("MM/yy");

    /** The card a member shows at the door, drawn in code. */
    public static StackPane memberCard(Member member, boolean active) {
        Node mark = Icons.of(Icons.DUMBBELL, 18);
        mark.getStyleClass().add("logo-mark");
        Label brand = new Label("Gym Membership");
        brand.getStyleClass().add("card-brand");
        HBox top = new HBox(8, mark, brand, UiHelper.spacer(), UiHelper.status(active ? "ACTIVE" : "EXPIRED"));
        top.setAlignment(Pos.CENTER_LEFT);

        Region chip = new Region();
        chip.getStyleClass().add("card-chip");
        chip.setMinSize(44, 32);
        chip.setMaxSize(44, 32);

        String name = member == null ? "New member" : member.getName();
        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("card-name");

        MembershipPlan plan = member == null ? null : member.getMembershipPlan();
        Label planLabel = new Label(plan == null ? "Monthly plan" : plan.getPlanName() + " plan");
        planLabel.getStyleClass().add("card-meta");

        Label id = new Label(member == null ? "M000" : member.getId());
        id.getStyleClass().add("card-figure");
        Label validKey = new Label("Valid thru");
        validKey.getStyleClass().add("card-meta");
        Label valid = new Label(plan == null || plan.getEndDate() == null ? "--/--" : plan.getEndDate().format(CARD_DATE));
        valid.getStyleClass().add("card-figure");
        HBox bottom = new HBox(8, id, UiHelper.spacer(), validKey, valid);
        bottom.setAlignment(Pos.BASELINE_LEFT);

        VBox content = new VBox(top, UiHelper.spacer(), chip, UiHelper.spacer(), new VBox(4, nameLabel, planLabel), new Region(), bottom);
        VBox.setMargin(bottom, new Insets(12, 0, 0, 0));
        content.setPadding(new Insets(24));

        StackPane card = new StackPane(content);
        card.getStyleClass().add("member-card");
        card.setMinSize(360, 224);
        card.setPrefSize(360, 224);
        card.setMaxSize(360, 224);
        return card;
    }

    /** Sixteen weeks of check-ins, one square per day, Monday on top. */
    public static VBox checkInGrid(List<AttendanceRecord> records) {
        final int weeks = 16;
        Map<LocalDate, Integer> perDay = new HashMap<>();
        for (AttendanceRecord r : records) {
            perDay.merge(r.getTimestamp().toLocalDate(), 1, Integer::sum);
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.with(DayOfWeek.MONDAY).minusWeeks(weeks - 1);

        GridPane grid = new GridPane();
        grid.setHgap(4);
        grid.setVgap(4);
        String[] days = {"Mon", "", "Wed", "", "Fri", "", ""};
        for (int d = 0; d < 7; d++) {
            Label l = new Label(days[d]);
            l.getStyleClass().add("axis-label");
            l.setMinWidth(32);
            grid.add(l, 0, d + 1);
        }
        int visits = 0;
        for (int w = 0; w < weeks; w++) {
            LocalDate weekStart = start.plusWeeks(w);
            if (weekStart.getDayOfMonth() <= 7) {
                Label month = new Label(weekStart.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
                month.getStyleClass().add("axis-label");
                month.setMinWidth(0);
                grid.add(month, w + 1, 0, 3, 1);
            }
            for (int d = 0; d < 7; d++) {
                LocalDate day = weekStart.plusDays(d);
                Region cell = new Region();
                cell.setMinSize(16, 16);
                cell.setPrefSize(16, 16);
                cell.getStyleClass().add("cell");
                if (day.isAfter(today)) {
                    cell.getStyleClass().add("cell-future");
                } else if (perDay.containsKey(day)) {
                    cell.getStyleClass().add("cell-on");
                    visits += perDay.get(day);
                }
                if (day.equals(today)) {
                    cell.getStyleClass().add("cell-today");
                }
                grid.add(cell, w + 1, d + 1);
            }
        }

        Label count = new Label(visits + (visits == 1 ? " visit" : " visits") + " in the last " + weeks + " weeks");
        count.getStyleClass().add("muted");
        Label streak = new Label(streakText(perDay.keySet(), today));
        streak.getStyleClass().add("muted");
        HBox foot = new HBox(count, UiHelper.spacer(), streak);
        return new VBox(16, grid, foot);
    }

    /** Consecutive weeks, ending this week or last, with at least one visit. */
    private static String streakText(java.util.Set<LocalDate> days, LocalDate today) {
        LocalDate week = today.with(DayOfWeek.MONDAY);
        if (!hasVisit(days, week)) {
            week = week.minusWeeks(1);
        }
        int streak = 0;
        while (hasVisit(days, week)) {
            streak++;
            week = week.minusWeeks(1);
        }
        return streak == 0 ? "No weekly streak yet" : streak + (streak == 1 ? " week" : " weeks") + " in a row";
    }

    private static boolean hasVisit(java.util.Set<LocalDate> days, LocalDate monday) {
        for (int i = 0; i < 7; i++) {
            if (days.contains(monday.plusDays(i))) {
                return true;
            }
        }
        return false;
    }

    /** Check-ins per day for the last seven days; today carries the accent. */
    public static HBox weekChart(List<AttendanceRecord> records) {
        LocalDate today = LocalDate.now();
        int[] counts = new int[7];
        for (AttendanceRecord r : records) {
            LocalDate d = r.getTimestamp().toLocalDate();
            long ago = java.time.temporal.ChronoUnit.DAYS.between(d, today);
            if (ago >= 0 && ago < 7) {
                counts[6 - (int) ago]++;
            }
        }
        int max = 1;
        for (int c : counts) {
            max = Math.max(max, c);
        }
        final double plot = 140;
        HBox bars = new HBox(16);
        bars.setAlignment(Pos.BOTTOM_LEFT);
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.minusDays(6 - i);
            Label value = new Label(String.valueOf(counts[i]));
            value.getStyleClass().add("bar-value");
            Region bar = new Region();
            bar.getStyleClass().add("bar");
            if (i == 6) {
                bar.getStyleClass().add("bar-today");
            }
            double h = counts[i] == 0 ? 4 : Math.max(8, plot * counts[i] / max);
            bar.setMinHeight(h);
            bar.setPrefHeight(h);
            bar.setMaxHeight(h);
            bar.setMaxWidth(Double.MAX_VALUE);
            Label label = new Label(i == 6 ? "Today" : day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            label.getStyleClass().add("axis-label");
            VBox col = new VBox(8, value, bar, label);
            col.setAlignment(Pos.BOTTOM_CENTER);
            col.setMinHeight(plot + 48);
            UiHelper.grow(col);
            bars.getChildren().add(col);
        }
        return bars;
    }
}
