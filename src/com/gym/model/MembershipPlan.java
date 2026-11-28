package com.gym.model;

import java.time.LocalDate;

public abstract class MembershipPlan {
    private LocalDate startDate;
    private LocalDate endDate;

    public abstract String getPlanName();
    public abstract int getDurationMonths();
    public abstract double getPrice();
    public abstract String getPerks();

    public void activate(LocalDate activationDate) {
        this.startDate = activationDate;
        this.endDate = activationDate.plusMonths(getDurationMonths());
    }

    public void restore(LocalDate startDate, LocalDate endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public void extend() {
        LocalDate base = (endDate == null) ? LocalDate.now() : endDate;
        this.endDate = base.plusMonths(getDurationMonths());
    }

    public boolean isActive() {
        return endDate != null && !LocalDate.now().isAfter(endDate);
    }

    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }

    @Override
    public String toString() {
        return getPlanName() + " - P" + String.format("%,.2f", getPrice());
    }
}
