package com.gym.pricing;

public interface PricingStrategy {
    double apply(double basePrice);
    String getName();
}
