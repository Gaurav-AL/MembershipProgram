package com.membership.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.membership.Repository.PlanRepository;
import com.membership.Repository.UserMembershipRepository;
import com.membership.Repository.UserRepository;
import com.membership.dao.MemberStatus;
import com.membership.dao.MemberTier;
import com.membership.dao.Plan;
import com.membership.dao.PlanTier;
import com.membership.dao.PlanType;
import com.membership.dao.User;
import com.membership.dao.UserMemberShipInfo;
import com.membership.dto.PlanRequest;

import jakarta.transaction.Transactional;

@Service
public class MembershipService {

    private static final Logger log = LoggerFactory.getLogger(MembershipService.class);

    @Autowired
    private UserMembershipRepository membershipRepo;

    @Autowired
    private PlanRepository planRepo;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MemberShipTransactionService memberShipTransactionService;


    @Transactional // AutoHandles Concurrency wherever used 
    public UserMemberShipInfo subscribe(PlanRequest request) {

        Long planId = request.getPlanId();
        UUID userId = request.getUserId();
        Plan plan = planRepo.findById(planId)
                .orElseThrow(() -> new RuntimeException("Invalid Plan"));
        PlanType planType = PlanType.valueOf(request.getPlanType().toUpperCase());

        log.info("User Id {} subscribing to Plan {}" , userId , plan);
        UserMemberShipInfo info = getMembership(userId);
        if(info != null)
        {
            log.info("User {} already has membership. Current tier: {}, Upgrading",
            userId, info.getPlanTier());
            
            MemberTier upgradedTier = upgradeTier(info.getMemberTier());
            if (upgradedTier == info.getMemberTier()) {
                log.warn("User {} is already at highest tier: {}",
                        userId, info.getPlanTier());
            }
            
            PlanTier upgradedPlanTier = upgradedPlanTier(info.getPlanTier());
            if(upgradedPlanTier != info.getPlanTier()){
                memberShipTransactionService.saveUpgradedTransaction(userId, info.getPlanTier(), upgradedPlanTier, info.getPlanType(), request.getIdempotencyKey());
                info.setPlanTier(upgradedPlanTier);
            }else{
                log.warn("User {} is already at highest tier: {}",
                        userId, info.getPlanTier());
            }
            info.setMemberStatus(MemberStatus.UPGRADED);
            info.setExpiryDate(calculateNewExpiry(info, 30));

            log.info("User {} upgraded to tier {}", userId, upgradedTier);
            
            return membershipRepo.save(info);
        }
        else
        {
            UserMemberShipInfo newInfo = new UserMemberShipInfo();
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User doesn't exist"));
            newInfo.setUser(user);
            newInfo.setMemberStatus(MemberStatus.NEW_SUBSCRIBER);
            newInfo.setMemberTier(MemberTier.SILVER);
            newInfo.setExpiryDate(LocalDate.now().plusDays(convertPlanTypeToDays(planType)));
            newInfo.setPlanTier(PlanTier.FREE);
            newInfo.setPlanType(planType);
            newInfo.setLastActive(LocalDateTime.now());
            log.info("Created Membership for User {} ", user);
            return membershipRepo.save(newInfo);
        }
    }


    public UserMemberShipInfo upgrade(PlanRequest request) {

        UUID userId = request.getUserId();
        PlanTier newTier = request.getPlanTier();
        PlanType planType = PlanType.valueOf(request.getPlanType().toUpperCase());
        User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User doesn't exist"));
        UserMemberShipInfo info = membershipRepo.findByUser(user)
                .orElseThrow(() -> new RuntimeException("User not subscribed"));

        log.info("UserMemberShipInfo  upgrade userId {} , newTier {}", userId , newTier); 
        
        PlanTier upgradedPlanTier = upgradedPlanTier(info.getPlanTier());
        if(upgradedPlanTier != info.getPlanTier()){
            info.setPlanTier(upgradedPlanTier);
            memberShipTransactionService.saveUpgradedTransaction(userId, info.getPlanTier(), upgradedPlanTier, info.getPlanType(), request.getIdempotencyKey());
        }else{
            log.warn("User {} is already at highest tier: {}",
                    userId, info.getPlanTier());
        }
        MemberTier upgradedTier = upgradeTier(info.getMemberTier());
        if (upgradedTier == info.getMemberTier()) {
            log.warn("User {} is already at highest tier: {}",
                    userId, info.getMemberTier());
        }else{
            info.setMemberTier(upgradedTier);
            info.setMemberStatus(MemberStatus.UPGRADED);
            info.setExpiryDate(calculateNewExpiry(info, convertPlanTypeToDays(planType)));
        }
        return membershipRepo.save(info);
    }

    public UserMemberShipInfo downgrade(PlanRequest request) {

        UUID userId =request.getUserId();
        PlanTier oldTier = request.getPlanTier();
        PlanType planType = PlanType.valueOf(request.getPlanType().toUpperCase());
        User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User doesn't exist"));
        UserMemberShipInfo info = membershipRepo.findByUser(user)
                .orElseThrow(() -> new RuntimeException("User not subscribed"));

        log.info("UserMemberShipInfo  downgrade userId {} , oldTier {}", userId , oldTier);

        PlanTier downgradePlanTier = downgradeTierPlanTier(info.getPlanTier());
        if(downgradePlanTier != info.getPlanTier()){
            memberShipTransactionService.saveDowngradedTransaction(userId, info.getPlanTier(), downgradePlanTier, info.getPlanType(), request.getIdempotencyKey());
            info.setPlanTier(downgradePlanTier);
        }else{
            log.warn("User {} is already at lowest tier: {}",
                    userId, info.getPlanTier());
        }

        MemberTier downgradeTier = downgradeTier(info.getMemberTier());
        if (downgradeTier == info.getMemberTier()) {
            log.warn("User {} is already at lowest tier: {}",
                    userId, info.getMemberTier());
        }else{
            info.setMemberTier(downgradeTier);
            info.setMemberStatus(MemberStatus.DOWNGRADED);
            info.setExpiryDate(calculateNewExpiry(info, convertPlanTypeToDays(planType)));
        }
        if(info.getPlanTier() == PlanTier.FREE) info.setExpiryDate(null);
        return membershipRepo.save(info);
    }

    public UserMemberShipInfo cancel(PlanRequest request) {

        UUID userId = request.getUserId();
        PlanTier oldTier = request.getPlanTier();
        User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User doesn't exist"));
        UserMemberShipInfo info = membershipRepo.findByUser(user)
                .orElseThrow(() -> new RuntimeException("User not subscribed"));

        log.info("UserMemberShipInfo  cancel userId {} , oldTier {}", userId , oldTier);
        PlanTier cancelPlanTier = downgradeTierPlanTier(info.getPlanTier());
        if(cancelPlanTier != info.getPlanTier()){
            memberShipTransactionService.saveCancelledTransaction(userId, oldTier, cancelPlanTier, info.getPlanType(),request.getIdempotencyKey());
            info.setPlanTier(cancelPlanTier);
        }else{
            log.warn("User {} is already at lowest tier: {}",
                    userId, info.getPlanTier());
        }
        MemberTier cancelledTier = downgradeTier(info.getMemberTier());
        if (cancelledTier == info.getMemberTier()) {
            log.warn("User {} is already at lowest tier: {}",
                    userId, info.getMemberTier());
        }else{
            info.setMemberStatus(MemberStatus.CANCELLED);
            info.setExpiryDate(LocalDate.now());
        }
        if(info.getPlanTier() == PlanTier.FREE) info.setExpiryDate(null);
        info.setPlanTier(oldTier);
        info.setMemberStatus(MemberStatus.CANCELLED);
        return membershipRepo.save(info);
    }
    public UserMemberShipInfo getMembership(UUID userId) {
        User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User doesn't exist"));
        return membershipRepo.findByUser(user).orElse(null);
    }

    public java.util.Map<String, Object> checkMembershipStatus(String email, UUID userId) {
        User user = null;
        if (email != null && !email.trim().isEmpty()) {
            user = userRepository.findByEmail(email.trim());
        } else if (userId != null) {
            user = userRepository.findById(userId).orElse(null);
        }

        java.util.Map<String, Object> response = new java.util.HashMap<>();
        if (user == null) {
            response.put("registered", false);
            response.put("planTier", "FREE");
            response.put("memberTier", "SILVER");
            response.put("isPro", false);
            response.put("status", "NOT_FOUND");
            return response;
        }

        response.put("registered", true);
        response.put("userId", user.getId().toString());
        response.put("email", user.getEmail());

        Optional<UserMemberShipInfo> infoOpt = membershipRepo.findByUser(user);
        if (infoOpt.isEmpty()) {
            response.put("planTier", "FREE");
            response.put("memberTier", "SILVER");
            response.put("isPro", false);
            response.put("status", "NO_MEMBERSHIP");
            return response;
        }

        UserMemberShipInfo info = infoOpt.get();
        boolean isPro = (info.getPlanTier() == PlanTier.PREMIUM || info.getPlanTier() == PlanTier.BASIC)
                && (info.getExpiryDate() == null || !info.getExpiryDate().isBefore(LocalDate.now()));

        response.put("planTier", info.getPlanTier() != null ? info.getPlanTier().name() : "FREE");
        response.put("memberTier", info.getMemberTier() != null ? info.getMemberTier().name() : "SILVER");
        response.put("planType", info.getPlanType() != null ? info.getPlanType().name() : "MONTHLY");
        response.put("memberStatus", info.getMemberStatus() != null ? info.getMemberStatus().name() : "ACTIVE");
        response.put("expiryDate", info.getExpiryDate() != null ? info.getExpiryDate().toString() : null);
        response.put("isPro", isPro);
        return response;
    }

    @Transactional
    public UserMemberShipInfo subscribeByEmail(String email, String firstName, String lastName, PlanTier targetPlanTier, PlanType targetPlanType) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        String cleanEmail = email.trim();
        User user = userRepository.findByEmail(cleanEmail);
        if (user == null) {
            user = new User();
            user.setEmail(cleanEmail);
            user.setFirstName(firstName != null && !firstName.isBlank() ? firstName : "JobHunter");
            user.setLastName(lastName != null && !lastName.isBlank() ? lastName : "User");
            user.setContact("9999999999");
            user.setActive(true);
            user = userRepository.save(user);
        }

        PlanTier planTier = targetPlanTier != null ? targetPlanTier : PlanTier.PREMIUM;
        PlanType planType = targetPlanType != null ? targetPlanType : PlanType.MONTHLY;

        Optional<UserMemberShipInfo> existingOpt = membershipRepo.findByUser(user);
        UserMemberShipInfo info;
        if (existingOpt.isPresent()) {
            info = existingOpt.get();
            info.setPlanTier(planTier);
            info.setPlanType(planType);
            info.setMemberTier(planTier == PlanTier.PREMIUM ? MemberTier.PLATINUM : MemberTier.GOLD);
            info.setMemberStatus(MemberStatus.UPGRADED);
            info.setExpiryDate(LocalDate.now().plusDays(convertPlanTypeToDays(planType)));
            info.setLastActive(LocalDateTime.now());
        } else {
            info = new UserMemberShipInfo();
            info.setUser(user);
            info.setPlanTier(planTier);
            info.setPlanType(planType);
            info.setMemberTier(planTier == PlanTier.PREMIUM ? MemberTier.PLATINUM : MemberTier.GOLD);
            info.setMemberStatus(MemberStatus.NEW_SUBSCRIBER);
            info.setExpiryDate(LocalDate.now().plusDays(convertPlanTypeToDays(planType)));
            info.setLastActive(LocalDateTime.now());
        }

        return membershipRepo.save(info);
    }

    private MemberTier upgradeTier(MemberTier current) {
    return switch (current) {
        case SILVER -> MemberTier.GOLD;
        case GOLD -> MemberTier.PLATINUM;
        case PLATINUM -> MemberTier.PLATINUM;
        };
    }
    
    private PlanTier upgradedPlanTier(PlanTier planTier) {
        return switch (planTier) {
                case FREE -> PlanTier.BASIC;
                case BASIC -> PlanTier.PREMIUM;
                case PREMIUM -> PlanTier.PREMIUM;
        };
    }

    private MemberTier downgradeTier(MemberTier current) {
    return switch (current) {
        case SILVER -> MemberTier.SILVER;
        case GOLD -> MemberTier.SILVER;
        case PLATINUM -> MemberTier.GOLD;
        };
    }
    
    private PlanTier downgradeTierPlanTier(PlanTier planTier) {
        return switch (planTier) {
                case FREE -> PlanTier.FREE;
                case BASIC -> PlanTier.FREE;
                case PREMIUM -> PlanTier.BASIC;
        };
    }

    private LocalDate calculateNewExpiry(UserMemberShipInfo info, int days) {
        return (info.getExpiryDate() == null
                ? LocalDate.now()
                : info.getExpiryDate())
                .plusDays(days);
    }

    private int convertPlanTypeToDays(PlanType planType) {
        // TODO Auto-generated method stub
        return switch (planType) {
            case MONTHLY -> 30;
            case QUARTERLY -> 90;
            case YEARLY -> 365;
            default -> throw new IllegalArgumentException("Unexpected value: " + planType);
        };
    }
}

