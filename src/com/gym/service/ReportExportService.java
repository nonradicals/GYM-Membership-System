package com.gym.service;

import com.gym.model.AttendanceRecord;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.Payment;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Turns gym data into files people can keep: CSV exports for the admin and
 * plain-text payment receipts for members.
 */
public class ReportExportService {
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);
    private static final String NL = System.lineSeparator();

    /** A payment together with the member who made it. */
    public record PaymentEntry(Member member, Payment payment) { }

    // ---------- CSV ----------

    public String membersCsv(List<Member> members, Predicate<Member> isActive) {
        StringBuilder sb = new StringBuilder("Member ID,Name,Email,Contact,Plan,Status,Valid Until,Visits").append(NL);
        for (Member m : members) {
            MembershipPlan plan = m.getMembershipPlan();
            row(sb, m.getId(), m.getName(), m.getEmail(), m.getContactNumber(), plan.getPlanName(),
                    isActive.test(m) ? "ACTIVE" : "EXPIRED",
                    plan.getEndDate() == null ? "" : plan.getEndDate().format(ISO_DATE),
                    String.valueOf(m.getAttendanceRecords().size()));
        }
        return sb.toString();
    }

    public String paymentsCsv(List<PaymentEntry> payments) {
        StringBuilder sb = new StringBuilder("Payment ID,Date,Member ID,Member Name,Pricing,Amount (PHP),Status").append(NL);
        for (PaymentEntry e : payments) {
            Payment p = e.payment();
            row(sb, p.getPaymentId(), p.getDate().format(ISO_DATE), e.member().getId(), e.member().getName(),
                    p.getPricingType(), String.format(Locale.ROOT, "%.2f", p.getAmount()), p.getStatus().name());
        }
        return sb.toString();
    }

    public String attendanceCsv(List<AttendanceRecord> records) {
        StringBuilder sb = new StringBuilder("Record ID,Date,Time,Member ID,Member Name").append(NL);
        for (AttendanceRecord r : records) {
            row(sb, r.getRecordId(), r.getTimestamp().format(ISO_DATE), r.getTimestamp().format(ISO_TIME),
                    r.getMember().getId(), r.getMember().getName());
        }
        return sb.toString();
    }

    private static void row(StringBuilder sb, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells[i]));
        }
        sb.append(NL);
    }

    /** Quotes a cell when it holds a comma, quote or line break (RFC 4180). */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.stripLeading().matches("(?s)[=+@-].*")) value = "'" + value;
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    // ---------- Receipt ----------

    /** A fixed-width text receipt, 40 characters wide, for saving or printing. */
    public String receipt(Member member, Payment payment) {
        final int w = 40;
        String line = "-".repeat(w);
        MembershipPlan plan = member.getMembershipPlan();
        StringBuilder sb = new StringBuilder();
        sb.append(center("GYM MEMBERSHIP SYSTEM", w)).append(NL);
        sb.append(center("Payment receipt", w)).append(NL);
        sb.append(line).append(NL);
        sb.append(pair("Receipt no.", payment.getPaymentId(), w)).append(NL);
        sb.append(pair("Date", payment.getDate().format(LONG_DATE), w)).append(NL);
        sb.append(line).append(NL);
        sb.append(pair("Member", member.getName(), w)).append(NL);
        sb.append(pair("Member ID", member.getId(), w)).append(NL);
        if (member.getEmail() != null && !member.getEmail().isBlank()) {
            sb.append(pair("Email", member.getEmail(), w)).append(NL);
        }
        sb.append(line).append(NL);
        sb.append(pair("Current plan", plan.getPlanName(), w)).append(NL);
        sb.append(pair("Current base price", peso(plan.getPrice()), w)).append(NL);
        sb.append(pair("Pricing", payment.getPricingType(), w)).append(NL);
        sb.append(line).append(NL);
        sb.append(pair("AMOUNT PAID", peso(payment.getAmount()), w)).append(NL);
        sb.append(pair("Status", payment.getStatus().name(), w)).append(NL);
        LocalDate end = plan.getEndDate();
        if (end != null) {
            sb.append(pair("Current expiry", end.format(LONG_DATE), w)).append(NL);
        }
        sb.append(line).append(NL);
        sb.append(center("Thank you for training with us", w)).append(NL);
        return sb.toString();
    }

    public String receiptFileName(Payment payment) {
        return "receipt-" + payment.getPaymentId() + ".txt";
    }

    private static String peso(double amount) {
        return "PHP " + String.format(Locale.ROOT, "%,.2f", amount);
    }

    private static String pair(String key, String value, int width) {
        int gap = Math.max(1, width - key.length() - value.length());
        return key + " ".repeat(gap) + value;
    }

    private static String center(String text, int width) {
        int pad = Math.max(0, (width - text.length()) / 2);
        return " ".repeat(pad) + text;
    }
}
