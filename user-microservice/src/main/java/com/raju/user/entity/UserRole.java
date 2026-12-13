package com.raju.user.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "t_user_role", schema = "ums")
public class UserRole extends CreateUpdate{
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)	
	private Long userRoleId ;
	
	@NotNull(message = "User Id cannot be null")
	private Long userId;
	
	private String role;   
    
	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public Long getUserRoleId() {
		return userRoleId;
	}

	public void setUserRoleId(Long userRoleId) {
		this.userRoleId = userRoleId;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}
    
 
	

}

