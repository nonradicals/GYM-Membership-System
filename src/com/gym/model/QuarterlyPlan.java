package com.gym.model;

public class QuarterlyPlan extends MembershipPlan {
    @Override public String getPlanName() { return "Quarterly"; }
    @Override public int getDurationMonths() { return 3; }
    @Override public double getPrice() { return 4000.0; }
    @Override public String getPerks() { return "Gym floor access + 1 free trainer session"; }
}
