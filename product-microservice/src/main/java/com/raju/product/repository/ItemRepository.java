package com.raju.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.product.entity.AttributeValue;
import com.raju.product.entity.Item;
import com.raju.product.entity.Product;

public interface ItemRepository extends JpaRepository<Item, Long> {

	Optional<Item> findByItemId(Long itemId);

	Optional<Item> findBySku(String sku);

	@Query(value = """
			select a.name, v.value
			from pms.t_attribute_value v
			join pms.t_item i on v.item_id = i.item_id
			join pms.t_attribute a on v.attribute_id = a.attribute_id
			where i.item_id = :itemId
			""", nativeQuery = true)
	List<Object[]> findItemPropertyValue(@Param("itemId") Long itemId);
	
	@Query(value ="""
			select * from pms.t_attribute_value t where t.item_id = :itemId
			""",nativeQuery=true)
	List<AttributeValue> findValueByItem(@Param("itemId")Long itemId);
	
	@Query(value ="""
			select * from pms.t_item t where t.variant_id = :variantId
			""",nativeQuery=true)
	List<Item> findByVariant(@Param("variantId")Long variantId);
	
	
	// ✅ JPQL query selecting only itemName
    @Query("SELECT i.itemName FROM Item i WHERE i.sku = :sku")
    Optional<String> findItemNameBySku(@Param("sku") String sku);

    @Query("SELECT i.sku FROM Item i WHERE i.sku IN :skus")
    List<String> findExistingSkus(@Param("skus") Collection<String> skus);

}
