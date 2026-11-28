package com.gym.pricing;

public class StudentPricing implements PricingStrategy {
    @Override public double apply(double basePrice) { return basePrice * 0.85; }
    @Override public String getName() { return "Student (15% off)"; }
    @Override public String toString() { return getName(); }
}
