package com.raju.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.raju.product.entity.Category;
import com.raju.product.entity.Product;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

	List<Category> findByCategory(String categoryName);
	Optional<Category> findByCategoryId(Long categoryId);
	
	@Query(value ="SELECT * FROM pms.t_category c WHERE c.category = :category" , nativeQuery=true)
	List<Category> searchByCategory(@Param("category") String category);
	
	
	@Query(value ="SELECT * FROM pms.t_product c WHERE c.category_id = :categoryId" , nativeQuery=true)
	List<Product> findCategoryByProduct(@Param("categoryId") Long categoryId);
	
}
