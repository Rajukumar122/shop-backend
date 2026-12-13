package com.raju.product.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.raju.product.entity.StockMovement;
import com.raju.product.entity.StockMovementType;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long>, JpaSpecificationExecutor<StockMovement> {

    boolean existsByIdempotencyKeyAndSkuAndMovementType(
        String idempotencyKey,
        String sku,
        StockMovementType movementType
    );

    List<StockMovement> findByIdempotencyKeyAndMovementType(
        String idempotencyKey,
        StockMovementType movementType
    );

    List<StockMovement> findTop20BySkuOrderByCreatedAtDescMovementIdDesc(String sku);
}
