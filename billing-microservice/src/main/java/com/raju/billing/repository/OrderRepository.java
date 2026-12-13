package com.raju.billing.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.billing.dto.BillingItemDetailsDTO;
import com.raju.billing.dto.OrderHeaderDTO;
import com.raju.billing.dto.OrderHistoryDTO;
import com.raju.billing.entity.Order;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, Long> {

	Optional<Order> findByIdempotencyKey(String idempotencyKey);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT o FROM Order o WHERE o.orderId = :orderId")
	Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

	@Query(value = """
		    SELECT item.sku AS sku,
		           item.item_name AS itemName,
		           MAX(CASE WHEN LOWER(a.name) = 'color' THEN v.value END) AS color,
		           MAX(CASE WHEN LOWER(a.name) IN ('size', 'size (in cm)') THEN v.value END) AS size,
		           CAST(MAX(CASE WHEN LOWER(a.name) = 'actual price' THEN v.value END) AS DOUBLE PRECISION) AS actualPrice,
		           CAST(MAX(CASE WHEN LOWER(a.name) = 'selling price' THEN v.value END) AS DOUBLE PRECISION) AS sellingPrice,
		           cart_item.quantity AS quantity
		    FROM bms.t_order o
		    JOIN bms.t_cart cart ON o.cart_id = cart.cart_id
		    JOIN bms.t_cart_item cart_item ON cart.cart_id = cart_item.cart_id
		    JOIN pms.t_item item ON item.sku = cart_item.itemsku
		    JOIN pms.t_attribute_value v ON v.item_id = item.item_id
		    JOIN pms.t_attribute a ON a.attribute_id = v.attribute_id
		    WHERE o.order_id = :orderId
		    GROUP BY item.item_id, item.sku, item.item_name, cart_item.quantity
		    """, nativeQuery = true)
	List<BillingItemDetailsDTO> printBillingItemDetails(@Param("orderId") Long orderId);

	@Query(value = """
		    SELECT u.name AS name,
		           u.phone_no AS phoneNo,
		           o.created_at AS createdAt,
		           o.cash AS cash,
		           o.online AS online,
		           o.paymant_mode AS paymentMode,
		           o.order_id AS orderId,
		           o.cart_id AS cartId,
		           COALESCE(o.status, 'CONFIRMED') AS status
		    FROM ums.t_user_profile u
		    JOIN bms.t_order o ON u.user_id = o.user_id
		    WHERE o.order_id = :orderId
		    """, nativeQuery = true)
	OrderHeaderDTO fetchOrderHeader(@Param("orderId") Long orderId);

	@Query(value = """
		    SELECT a.address
		    FROM ums.t_user_address a
		    JOIN bms.t_order o ON o.user_id = a.user_id
		    WHERE o.order_id = :orderId
		      AND a.address IS NOT NULL
		      AND TRIM(a.address) <> ''
		    ORDER BY a.address_id DESC
		    LIMIT 1
		    """, nativeQuery = true)
	String findCustomerAddressByOrderId(@Param("orderId") Long orderId);

	@Query(value = """
		    SELECT o.created_by
		    FROM bms.t_order o
		    WHERE o.order_id = :orderId
		    """, nativeQuery = true)
	String findCreatedByOrderId(@Param("orderId") Long orderId);

	@Query(value = """
		    SELECT
			    o.order_id,
			    (COALESCE(o.cash,0) + COALESCE(o.online,0)) AS total_amount,
			    o.created_at AS order_date,
			    COALESCE(o.status, 'CONFIRMED') AS status
			FROM bms.t_order o
			WHERE (:email IS NOT NULL AND o.created_by = :email)
			   OR (:userId IS NOT NULL AND o.created_by = :userId)
			ORDER BY o.created_at DESC
		    """, nativeQuery = true)
	List<OrderHistoryDTO> fetchOrderHistory(@Param("email") String email, @Param("userId") String userId);

	@Query(value = """
		    SELECT
		        COALESCE(SUM(COALESCE(o.cash, 0)), 0) AS today_cash_sales,
		        COALESCE(SUM(COALESCE(o.online, 0)), 0) AS today_online_sales,
		        COALESCE(SUM(COALESCE(o.cash, 0) + COALESCE(o.online, 0)), 0) AS today_total_sales,
		        COUNT(o.order_id) AS today_order_count
		    FROM bms.t_order o
		    WHERE o.created_at >= :startOfDay
		      AND o.created_at < :endOfDay
		      AND UPPER(COALESCE(o.status, 'CONFIRMED')) NOT IN ('CANCELLED', 'RETURNED')
		      AND (
		            (:email <> '' AND LOWER(TRIM(COALESCE(o.created_by, ''))) = :email)
		         OR (:userId <> '' AND LOWER(TRIM(COALESCE(o.created_by, ''))) = :userId)
		      )
		    """, nativeQuery = true)
	List<Object[]> fetchTodaySalesSummary(
		@Param("startOfDay") LocalDateTime startOfDay,
		@Param("endOfDay") LocalDateTime endOfDay,
		@Param("email") String email,
		@Param("userId") String userId
	);

	@Query(value = """
		    SELECT
		        COALESCE(SUM(COALESCE(o.cash, 0)), 0) AS today_cash_sales,
		        COALESCE(SUM(COALESCE(o.online, 0)), 0) AS today_online_sales,
		        COALESCE(SUM(COALESCE(o.cash, 0) + COALESCE(o.online, 0)), 0) AS today_total_sales,
		        COUNT(o.order_id) AS today_order_count
		    FROM bms.t_order o
		    WHERE o.created_at >= :startOfDay
		      AND o.created_at < :endOfDay
		      AND UPPER(COALESCE(o.status, 'CONFIRMED')) NOT IN ('CANCELLED', 'RETURNED')
		    """, nativeQuery = true)
	List<Object[]> fetchAllTodaySalesSummary(
		@Param("startOfDay") LocalDateTime startOfDay,
		@Param("endOfDay") LocalDateTime endOfDay
	);
}
