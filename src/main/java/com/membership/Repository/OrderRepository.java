package com.membership.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.membership.dao.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order , UUID> {
    List<Order> findByUserId_Id(UUID userId);

    @Query("SELECT SUM(o.orderAmount) FROM Order o WHERE o.userId.id = :userId")
    BigDecimal sumOrderAmountByUserId(UUID userId);
}
