package com.membership.Repository;

import org.springframework.stereotype.Repository;

import com.membership.dao.MembershipTransaction;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

@Repository
public interface MemberShipTransactionRepository extends JpaRepository<MembershipTransaction , UUID> {
        List<MembershipTransaction> findByUserId(UUID userId);
}
