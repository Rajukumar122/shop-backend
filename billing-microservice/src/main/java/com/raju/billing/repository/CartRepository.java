package com.raju.billing.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raju.billing.entity.Cart;


public interface CartRepository extends JpaRepository<Cart,Long>{
	
	Optional<Cart> findByIdempotencyKey(String idempotencyKey);

}
