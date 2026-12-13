package com.raju.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raju.product.entity.Attribute;

public interface AttributeRepository extends JpaRepository<Attribute,Long>{

	List<Attribute> findByAttributeId(Long attributeId);

	Optional<Attribute> findFirstByNameIgnoreCase(String name);
	
	@Query(value=""" 
			select * from pms.t_attribute t where t.name = :attributeName and t.type = :attributeType
			""",nativeQuery=true)
	List<Attribute> findByAttributeNameAndType(@Param("attributeName")String attributeName, @Param("attributeType")String attributeType);
	

}
