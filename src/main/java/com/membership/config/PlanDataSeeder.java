package com.membership.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.membership.Repository.PlanBenefitRepository;
import com.membership.Repository.PlanRepository;
import com.membership.dao.Plan;
import com.membership.dao.PlanBenefit;
import com.membership.dao.PlanTier;
import com.membership.dao.PlanType;

@Component
public class PlanDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PlanDataSeeder.class);

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private PlanBenefitRepository planBenefitRepository;

    @Override
    public void run(String... args) {
        try {
            if (planRepository.count() == 0) {
                log.info("Initializing default JobHunter & Membership plans...");

                Plan monthlyBasic = createPlan(PlanType.MONTHLY, PlanTier.BASIC);
                Plan quarterlyBasic = createPlan(PlanType.QUARTERLY, PlanTier.BASIC);
                Plan yearlyBasic = createPlan(PlanType.YEARLY, PlanTier.BASIC);

                Plan monthlyPremium = createPlan(PlanType.MONTHLY, PlanTier.PREMIUM);
                Plan quarterlyPremium = createPlan(PlanType.QUARTERLY, PlanTier.PREMIUM);
                Plan yearlyPremium = createPlan(PlanType.YEARLY, PlanTier.PREMIUM);

                planRepository.saveAll(List.of(
                    monthlyBasic, quarterlyBasic, yearlyBasic,
                    monthlyPremium, quarterlyPremium, yearlyPremium
                ));

                // Add benefits
                createBenefit(monthlyBasic, "Daily Verified ATS Job Matches", 0);
                createBenefit(monthlyBasic, "Standard Single-Column Resume", 0);
                createBenefit(monthlyPremium, "Unlimited Company Interview Cheat Sheets & System Design", 100);
                createBenefit(monthlyPremium, "Unlimited AI Mock Technical Interviews with Verdicts", 100);
                createBenefit(monthlyPremium, "One-Click Chrome Extension Autofill on ATS Portals", 100);
                createBenefit(monthlyPremium, "Verified Recruiter Direct Contact Cards & Escalation Leads", 100);

                log.info("Successfully seeded default membership plans & benefits!");
            }
        } catch (Exception e) {
            log.warn("Plan data seeding skipped or already initialized: {}", e.getMessage());
        }
    }

    private Plan createPlan(PlanType type, PlanTier tier) {
        Plan plan = new Plan();
        plan.setPlanType(type);
        plan.setPlanTier(tier);
        return plan;
    }

    private void createBenefit(Plan plan, String itemName, float discount) {
        try {
            PlanBenefit benefit = new PlanBenefit();
            benefit.setPlan(plan);
            benefit.setItemName(itemName);
            benefit.setDiscountPercent(discount);
            planBenefitRepository.save(benefit);
        } catch (Exception ignored) {}
    }
}
