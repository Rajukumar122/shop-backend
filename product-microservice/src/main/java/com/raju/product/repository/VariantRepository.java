package com.raju.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.product.entity.Variant;

public interface VariantRepository extends JpaRepository<Variant,Long>{

	Optional<Variant> findByVariantId(Long variantId);

	List<Variant> findByProductId(Long productId);
	
	
	@Query(value ="SELECT * FROM pms.t_variant VAR WHERE VAR.name= :variantName AND VAR.product_id = :product_Id",nativeQuery = true)
	List<Variant> searchByVariantAndProduct(@Param("product_Id") Long productId, @Param("variantName") String variantName);
	
	
	@Query(value ="SELECT * FROM pms.t_variant VAR WHERE VAR.product_id = :product_Id",nativeQuery = true)
	List<Variant> findVariantByProduct(@Param("product_Id") Long productId);
	
	
}
