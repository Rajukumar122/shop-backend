package com.raju.product.repository;


import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.raju.product.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

	Optional<Product> findByProductId(Long productId);
	List<Product> findByCategoryId(Long categoryId);
	
	@Query(value = """
			Select * from pms.t_product t where t.category_id = :categoryId and t.name = :productName
			""",nativeQuery=true)
	List<Product> findProductByCategory(@Param("categoryId")Long categoryId, @Param("productName")String productName);

	
}
