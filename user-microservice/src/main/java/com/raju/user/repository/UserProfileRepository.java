package com.raju.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.user.entity.UserProfile;

public interface UserProfileRepository extends JpaRepository<UserProfile,Long> {

	@Query("SELECT u FROM UserProfile u WHERE u.userId = :userId")
	Optional<UserProfile> findByUserId(Long userId);

	List<UserProfile> findByPhoneNoOrderByUserProfileIdDesc(String phoneNo);

	@Query(value = """
			SELECT * FROM ums.t_user_profile u
			WHERE RIGHT(REGEXP_REPLACE(COALESCE(u.phone_no, ''), '[^0-9]', '', 'g'), 10) = :cleanPhone
			ORDER BY u.user_profile_id DESC
			LIMIT 1
			""", nativeQuery = true)
	Optional<UserProfile> findLatestByNormalizedPhone(@Param("cleanPhone") String cleanPhone);
}
