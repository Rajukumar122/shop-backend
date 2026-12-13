package com.raju.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.user.entity.UserAddress;

import jakarta.transaction.Transactional;


public interface AddressRepository extends JpaRepository<UserAddress,Long> {

	List<UserAddress> findByUserId(Long userId);
	
	
	
}
