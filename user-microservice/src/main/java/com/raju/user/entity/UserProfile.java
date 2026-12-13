package com.raju.user.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "t_user_profile", schema = "ums")
public class UserProfile extends CreateUpdate{
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)	
	private Long userProfileId ;
	
	private Long userId;//Sabse MAIN Important started from Auth.User -> User.Profile -> User.Role
	
	private String name;
	
	private String phoneNo;    
    

	public Long getUserProfileId() {
		return userProfileId;
	}

	public void setUserProfileId(Long userProfileId) {
		this.userProfileId = userProfileId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getPhoneNo() {
		return phoneNo;
	}

	public void setPhoneNo(String phoneNo) {
		this.phoneNo = phoneNo;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}
    
 
	

}
