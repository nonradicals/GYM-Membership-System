package com.gym.service;

import com.gym.core.IdGenerator;
import com.gym.exception.MembershipExpiredException;
import com.gym.model.Member;
import com.gym.model.MembershipPlan;
import com.gym.model.MembershipStatus;
import com.gym.model.Payment;
import com.gym.pricing.PricingStrategy;

import java.time.LocalDate;

public class MembershipService {
    private final IdGenerator ids;

    public MembershipService(IdGenerator ids) {
        this.ids = ids;
    }

    public void registerMember(Member member, MembershipPlan plan) {
        member.setMembershipPlan(plan);
        member.setStatus(MembershipStatus.EXPIRED);
    }

    public Payment payForPlan(Member member, PricingStrategy pricing) {
        MembershipPlan plan = member.getMembershipPlan();
        double amount = pricing.apply(plan.getPrice());

        Payment payment = new Payment(ids.next("PAY"), amount, pricing.getName(), LocalDate.now());
        payment.process();
        member.addPayment(payment);

        // Paying while still active stacks the new period on top of the current end date.
        if (plan.isActive()) {
            plan.extend();
        } else {
            plan.activate(LocalDate.now());
        }
        member.setStatus(MembershipStatus.ACTIVE);
        return payment;
    }

    public boolean validateMembership(Member member) {
        if (member.hasActiveMembership()) {
            return true;
        }
        member.setStatus(MembershipStatus.EXPIRED);
        return false;
    }

    public void checkAccess(Member member) throws MembershipExpiredException {
        if (!validateMembership(member)) {
            throw new MembershipExpiredException(
                    "Access denied for " + member.getName() + ". Membership is expired or unpaid, please renew.");
        }
    }
}
