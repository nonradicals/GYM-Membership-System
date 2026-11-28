package com.gym.pricing;

public class SeniorPricing implements PricingStrategy {
    @Override public double apply(double basePrice) { return basePrice * 0.80; }
    @Override public String getName() { return "Senior (20% off)"; }
    @Override public String toString() { return getName(); }
}
