package com.raju.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.product.entity.Stock;

import jakarta.persistence.LockModeType;

public interface StockRepository extends JpaRepository<Stock, Long> {

    Optional<Stock> findByItemId(Long itemId);

    Optional<Stock> findBySku(String sku);

    List<Stock> findBySkuIn(Collection<String> skus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.sku = :sku")
    Optional<Stock> findBySkuForUpdate(@Param("sku") String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.sku IN :skus ORDER BY s.sku ASC")
    List<Stock> findAllBySkuInForUpdate(@Param("skus") List<String> skus);

    @Query(value = """
        SELECT
            i.item_id,
            i.sku,
            i.item_name,
            p.product_id,
            p.name AS product_name,
            v.variant_id,
            v.name AS variant_name,
            c.category_id,
            c.category AS category_name,
            attr.color,
            attr.size,
            attr.actual_price,
            attr.selling_price,
            COALESCE(s.quantity, 0) AS quantity,
            COALESCE(s.reorder_threshold, 5) AS reorder_threshold,
            CASE
                WHEN COALESCE(s.quantity, 0) <= 0 THEN 'OUT_OF_STOCK'
                WHEN COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5) THEN 'LOW_STOCK'
                ELSE 'IN_STOCK'
            END AS stock_status,
            s.updated_at,
            s.updated_by
        FROM pms.t_item i
        LEFT JOIN pms.t_stock s ON s.item_id = i.item_id
        LEFT JOIN pms.t_variant v ON v.variant_id = i.variant_id
        LEFT JOIN pms.t_product p ON p.product_id = v.product_id
        LEFT JOIN pms.t_category c ON c.category_id = p.category_id
        LEFT JOIN (
            SELECT
                av.item_id,
                MAX(CASE WHEN LOWER(a.name) = 'color' THEN av.value END) AS color,
                MAX(CASE WHEN LOWER(a.name) IN ('size', 'size (in cm)') THEN av.value END) AS size,
                MAX(CASE WHEN LOWER(a.name) = 'actual price' THEN av.value END) AS actual_price,
                MAX(CASE WHEN LOWER(a.name) = 'selling price' THEN av.value END) AS selling_price
            FROM pms.t_attribute_value av
            JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
            GROUP BY av.item_id
        ) attr ON attr.item_id = i.item_id
        WHERE (:q = '' OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(i.item_name, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(p.name, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(v.name, '')) LIKE LOWER(CONCAT('%', :q, '%')))
          AND (:categoryId IS NULL OR c.category_id = :categoryId)
          AND (:color = '' OR LOWER(COALESCE(attr.color, '')) = LOWER(:color))
          AND (:size = '' OR LOWER(COALESCE(attr.size, '')) = LOWER(:size))
          AND (:status = '' OR (
                CASE
                    WHEN COALESCE(s.quantity, 0) <= 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5) THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END
              ) = :status)
        """,
        countQuery = """
        SELECT COUNT(*)
        FROM pms.t_item i
        LEFT JOIN pms.t_stock s ON s.item_id = i.item_id
        LEFT JOIN pms.t_variant v ON v.variant_id = i.variant_id
        LEFT JOIN pms.t_product p ON p.product_id = v.product_id
        LEFT JOIN pms.t_category c ON c.category_id = p.category_id
        LEFT JOIN (
            SELECT
                av.item_id,
                MAX(CASE WHEN LOWER(a.name) = 'color' THEN av.value END) AS color,
                MAX(CASE WHEN LOWER(a.name) IN ('size', 'size (in cm)') THEN av.value END) AS size
            FROM pms.t_attribute_value av
            JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
            GROUP BY av.item_id
        ) attr ON attr.item_id = i.item_id
        WHERE (:q = '' OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(i.item_name, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(p.name, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(v.name, '')) LIKE LOWER(CONCAT('%', :q, '%')))
          AND (:categoryId IS NULL OR c.category_id = :categoryId)
          AND (:color = '' OR LOWER(COALESCE(attr.color, '')) = LOWER(:color))
          AND (:size = '' OR LOWER(COALESCE(attr.size, '')) = LOWER(:size))
          AND (:status = '' OR (
                CASE
                    WHEN COALESCE(s.quantity, 0) <= 0 THEN 'OUT_OF_STOCK'
                    WHEN COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5) THEN 'LOW_STOCK'
                    ELSE 'IN_STOCK'
                END
              ) = :status)
        """,
        nativeQuery = true)
    Page<Object[]> searchInventory(
        @Param("q") String q,
        @Param("categoryId") Long categoryId,
        @Param("color") String color,
        @Param("size") String size,
        @Param("status") String status,
        Pageable pageable
    );

    @Query(value = """
        SELECT
            i.item_id,
            i.sku,
            i.item_name,
            p.product_id,
            p.name AS product_name,
            v.variant_id,
            v.name AS variant_name,
            c.category_id,
            c.category AS category_name,
            attr.color,
            attr.size,
            attr.actual_price,
            attr.selling_price,
            COALESCE(s.quantity, 0) AS quantity,
            COALESCE(s.reorder_threshold, 5) AS reorder_threshold,
            CASE
                WHEN COALESCE(s.quantity, 0) <= 0 THEN 'OUT_OF_STOCK'
                WHEN COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5) THEN 'LOW_STOCK'
                ELSE 'IN_STOCK'
            END AS stock_status,
            s.updated_at,
            s.updated_by
        FROM pms.t_item i
        LEFT JOIN pms.t_stock s ON s.item_id = i.item_id
        LEFT JOIN pms.t_variant v ON v.variant_id = i.variant_id
        LEFT JOIN pms.t_product p ON p.product_id = v.product_id
        LEFT JOIN pms.t_category c ON c.category_id = p.category_id
        LEFT JOIN (
            SELECT
                av.item_id,
                MAX(CASE WHEN LOWER(a.name) = 'color' THEN av.value END) AS color,
                MAX(CASE WHEN LOWER(a.name) IN ('size', 'size (in cm)') THEN av.value END) AS size,
                MAX(CASE WHEN LOWER(a.name) = 'actual price' THEN av.value END) AS actual_price,
                MAX(CASE WHEN LOWER(a.name) = 'selling price' THEN av.value END) AS selling_price
            FROM pms.t_attribute_value av
            JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
            GROUP BY av.item_id
        ) attr ON attr.item_id = i.item_id
        WHERE COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5)
          AND (:q = '' OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(i.item_name, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(p.name, '')) LIKE LOWER(CONCAT('%', :q, '%')))
        """,
        countQuery = """
        SELECT COUNT(*)
        FROM pms.t_item i
        LEFT JOIN pms.t_stock s ON s.item_id = i.item_id
        LEFT JOIN pms.t_variant v ON v.variant_id = i.variant_id
        LEFT JOIN pms.t_product p ON p.product_id = v.product_id
        WHERE COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5)
          AND (:q = '' OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(i.item_name, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                      OR LOWER(COALESCE(p.name, '')) LIKE LOWER(CONCAT('%', :q, '%')))
        """,
        nativeQuery = true)
    Page<Object[]> findLowStockItems(@Param("q") String q, Pageable pageable);

    @Query(value = """
        SELECT
            i.item_id,
            i.sku,
            i.item_name,
            p.product_id,
            p.name AS product_name,
            v.variant_id,
            v.name AS variant_name,
            c.category_id,
            c.category AS category_name,
            attr.color,
            attr.size,
            attr.actual_price,
            attr.selling_price,
            COALESCE(s.quantity, 0) AS quantity,
            COALESCE(s.reorder_threshold, 5) AS reorder_threshold,
            CASE
                WHEN COALESCE(s.quantity, 0) <= 0 THEN 'OUT_OF_STOCK'
                WHEN COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5) THEN 'LOW_STOCK'
                ELSE 'IN_STOCK'
            END AS stock_status,
            s.updated_at,
            s.updated_by
        FROM pms.t_item i
        LEFT JOIN pms.t_stock s ON s.item_id = i.item_id
        LEFT JOIN pms.t_variant v ON v.variant_id = i.variant_id
        LEFT JOIN pms.t_product p ON p.product_id = v.product_id
        LEFT JOIN pms.t_category c ON c.category_id = p.category_id
        LEFT JOIN (
            SELECT
                av.item_id,
                MAX(CASE WHEN LOWER(a.name) = 'color' THEN av.value END) AS color,
                MAX(CASE WHEN LOWER(a.name) IN ('size', 'size (in cm)') THEN av.value END) AS size,
                MAX(CASE WHEN LOWER(a.name) = 'actual price' THEN av.value END) AS actual_price,
                MAX(CASE WHEN LOWER(a.name) = 'selling price' THEN av.value END) AS selling_price
            FROM pms.t_attribute_value av
            JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
            GROUP BY av.item_id
        ) attr ON attr.item_id = i.item_id
        WHERE i.sku = :sku
        """,
        nativeQuery = true)
    List<Object[]> findInventoryDetailBySku(@Param("sku") String sku);

    @Query(value = """
        SELECT
            COUNT(i.item_id) AS total_skus,
            COALESCE(SUM(COALESCE(s.quantity, 0)), 0) AS total_units,
            SUM(CASE WHEN COALESCE(s.quantity, 0) > COALESCE(s.reorder_threshold, 5) THEN 1 ELSE 0 END) AS in_stock_count,
            SUM(CASE WHEN COALESCE(s.quantity, 0) > 0 AND COALESCE(s.quantity, 0) <= COALESCE(s.reorder_threshold, 5) THEN 1 ELSE 0 END) AS low_stock_count,
            SUM(CASE WHEN COALESCE(s.quantity, 0) <= 0 THEN 1 ELSE 0 END) AS out_of_stock_count,
            COALESCE(SUM(
                COALESCE(s.quantity, 0) * COALESCE(NULLIF(regexp_replace(COALESCE(attr.selling_price, '0'), '[^0-9.]', '', 'g'), '')::NUMERIC, 0)
            ), 0) AS total_selling_value
        FROM pms.t_item i
        LEFT JOIN pms.t_stock s ON s.item_id = i.item_id
        LEFT JOIN (
            SELECT
                av.item_id,
                MAX(CASE WHEN LOWER(a.name) = 'selling price' THEN av.value END) AS selling_price
            FROM pms.t_attribute_value av
            JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
            GROUP BY av.item_id
        ) attr ON attr.item_id = i.item_id
        """,
        nativeQuery = true)
    List<Object[]> fetchStockSummary();

    @Query(value = """
        SELECT DISTINCT av.value
        FROM pms.t_attribute_value av
        JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
        WHERE LOWER(a.name) = 'color' AND TRIM(av.value) <> ''
        ORDER BY av.value ASC
        """,
        nativeQuery = true)
    List<String> findDistinctColors();

    @Query(value = """
        SELECT DISTINCT av.value
        FROM pms.t_attribute_value av
        JOIN pms.t_attribute a ON a.attribute_id = av.attribute_id
        WHERE LOWER(a.name) IN ('size', 'size (in cm)') AND TRIM(av.value) <> ''
        ORDER BY av.value ASC
        """,
        nativeQuery = true)
    List<String> findDistinctSizes();
}
