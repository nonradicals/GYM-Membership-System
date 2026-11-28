package com.gym.model;

import java.time.LocalDate;

public class Payment {
    private final String paymentId;
    private final double amount;
    private final String pricingType;
    private final LocalDate date;
    private PaymentStatus status;

    public Payment(String paymentId, double amount, String pricingType, LocalDate date) {
        this(paymentId, amount, pricingType, date, PaymentStatus.PENDING);
    }

    public Payment(String paymentId, double amount, String pricingType, LocalDate date, PaymentStatus status) {
        this.paymentId = paymentId;
        this.amount = amount;
        this.pricingType = pricingType;
        this.date = date;
        this.status = status;
    }

    public boolean process() {
        this.status = PaymentStatus.COMPLETED;
        return true;
    }

    public String getPaymentId() { return paymentId; }
    public double getAmount() { return amount; }
    public String getPricingType() { return pricingType; }
    public LocalDate getDate() { return date; }
    public PaymentStatus getStatus() { return status; }

    @Override
    public String toString() {
        return date + " | P" + String.format("%,.2f", amount) + " (" + pricingType + ") " + status;
    }
}
