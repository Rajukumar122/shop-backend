package com.raju.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.product.dto.AttributeAndValue;
import com.raju.product.entity.AttributeValue;

public interface AttributeValueRepository extends JpaRepository<AttributeValue, Long> {

	List<AttributeValue> findByItemIdAndAttributeId(Long itemId, Long attributeId);

	List<AttributeValue> findByItemIdAndAttributeIdIn(Long itemId, Collection<Long> attributeIds);

	List<AttributeValue> findByItemIdInAndAttributeId(Collection<Long> itemIds, Long attributeId);

	@Query(value = """
	        SELECT v.id, a.name, v.value, v.created_by
	        FROM pms.t_attribute_value v
	        JOIN pms.t_attribute a ON v.attribute_id = a.attribute_id
	        WHERE v.item_id = :itemId
	        """, nativeQuery = true)
	List<AttributeAndValue> findAttributeAndValuesByItemId(@Param("itemId") Long itemId);
	
	@Query(value = """
		    SELECT v.id, a.name , v.value
		    FROM pms.t_attribute_value v
		    JOIN pms.t_attribute a ON v.attribute_id = a.attribute_id
		    JOIN pms.t_item i ON v.item_id = i.item_id
		    WHERE i.item_name = :itemName
		    """, nativeQuery = true)
	List<Object[]> findValuesByItemName(@Param("itemName") String itemName);
	
	@Query(value = """
		    SELECT v.id, a.name , v.value
		    FROM pms.t_attribute_value v
		    JOIN pms.t_attribute a ON v.attribute_id = a.attribute_id
		    JOIN pms.t_item i ON v.item_id = i.item_id
		    WHERE i.sku = :itemSku
		    """, nativeQuery = true)
	List<Object[]> findValuesByItemSku(@Param("itemSku") String itemSku);
	
	@Query(value = """
		    SELECT v.id, a.name , v.value
		    FROM pms.t_attribute_value v
		    JOIN pms.t_attribute a ON v.attribute_id = a.attribute_id
		    JOIN pms.t_item i ON v.item_id = i.item_id
		    WHERE i.sku = :itemSku
		    and a.name in ('Selling Price', 'Actual Price')
		    """, nativeQuery = true)
	List<Object[]> findPriceValuesByItemSku(@Param("itemSku") String itemSku);

	@Query(value = """
		    SELECT i.sku, a.name, v.value
		    FROM pms.t_attribute_value v
		    JOIN pms.t_attribute a ON v.attribute_id = a.attribute_id
		    JOIN pms.t_item i ON v.item_id = i.item_id
		    WHERE i.sku IN :skus
		      AND a.name IN ('Selling Price', 'Actual Price')
		    """, nativeQuery = true)
	List<Object[]> findPriceValuesByItemSkus(@Param("skus") Collection<String> skus);
	
//	
//	@Query("SELECT new com.raju.product.dto.AttributeAndValue(v.id, a.name, v.value, v.createdBy) " +
//		       "FROM AttributeValue v " +
//		       "JOIN Attribute a ON v.attributeId = a.attributeId " +
//		       "JOIN Item i ON v.itemId = i.itemId " +
//		       "WHERE i.sku = :sku")
//		List<AttributeAndValue> findValuesByItemSku(@Param("sku") String sku);

	
	@Query(value = """
		    SELECT *
		    FROM pms.t_attribute_value v
		    WHERE v.attribute_id = :attributeId
		    """, nativeQuery = true)
	List<AttributeValue> findByAttributeId(@Param("attributeId") Long attributeId);
	
	
	

}
