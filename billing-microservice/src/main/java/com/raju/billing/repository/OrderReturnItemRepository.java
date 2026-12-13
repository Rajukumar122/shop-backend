package com.raju.billing.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raju.billing.entity.OrderReturnItem;

public interface OrderReturnItemRepository extends JpaRepository<OrderReturnItem, Long> {
    List<OrderReturnItem> findByOrderId(Long orderId);
}
