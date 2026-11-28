package com.gym.factory;

import com.gym.model.AnnualPlan;
import com.gym.model.MembershipPlan;
import com.gym.model.MonthlyPlan;
import com.gym.model.QuarterlyPlan;

import java.util.List;

public class MembershipPlanFactory {
    public static final List<String> PLAN_TYPES = List.of("Monthly", "Quarterly", "Annual");

    private MembershipPlanFactory() { }

    public static MembershipPlan createPlan(String planType) {
        switch (planType) {
            case "Monthly":   return new MonthlyPlan();
            case "Quarterly": return new QuarterlyPlan();
            case "Annual":    return new AnnualPlan();
            default: throw new IllegalArgumentException("Unknown plan type: " + planType);
        }
    }
}
