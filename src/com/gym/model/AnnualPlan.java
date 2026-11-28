package com.gym.model;

public class AnnualPlan extends MembershipPlan {
    @Override public String getPlanName() { return "Annual"; }
    @Override public int getDurationMonths() { return 12; }
    @Override public double getPrice() { return 14000.0; }
    @Override public String getPerks() { return "Gym floor access + locker + 4 free trainer sessions"; }
}
