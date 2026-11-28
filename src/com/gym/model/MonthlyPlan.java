package com.gym.model;

public class MonthlyPlan extends MembershipPlan {
    @Override public String getPlanName() { return "Monthly"; }
    @Override public int getDurationMonths() { return 1; }
    @Override public double getPrice() { return 1500.0; }
    @Override public String getPerks() { return "Gym floor access"; }
}
