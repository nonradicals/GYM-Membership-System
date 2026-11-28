package com.gym.pricing;

public class RegularPricing implements PricingStrategy {
    @Override public double apply(double basePrice) { return basePrice; }
    @Override public String getName() { return "Regular"; }
    @Override public String toString() { return getName(); }
}
