package com.raju.auth.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.raju.auth.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

	List<User> findByEmail(String email);

	List<User> findByEmailIgnoreCase(String email);

	List<User> findByPhoneNo(String phoneNo);

	@Query(value = """
			SELECT * FROM auth.t_user u
			WHERE RIGHT(REGEXP_REPLACE(COALESCE(u.phone_no, ''), '[^0-9]', '', 'g'), 10) = :cleanPhone
			ORDER BY u.id DESC
			LIMIT 1
			""", nativeQuery = true)
	Optional<User> findLatestByNormalizedPhone(@Param("cleanPhone") String cleanPhone);

	Optional<User> findById(Long id);

	@Query(value = """
			select r.role from ums.t_user_role r where r.user_id = :userId
			""", nativeQuery = true)
	List<String> findRoleByUserId(Long userId);
}
