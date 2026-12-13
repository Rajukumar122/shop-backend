package com.raju.user.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.raju.user.entity.UserRole;

@Repository
public interface UserRoleRepo extends JpaRepository<UserRole, Long> {

	@Query(value = """
			select r.role from ums.t_user_role r where r.user_id = :userId
			""", nativeQuery = true)
	List<String> findRolesByUserId(Long userId);

	List<UserRole> findByUserId(Long userId);
}
