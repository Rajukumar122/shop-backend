package com.raju.user.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raju.user.dto.AddUserRequest;
import com.raju.user.dto.MainAuthResponse;
import com.raju.user.dto.MainUserProfileResponse;
import com.raju.user.dto.UpdateUserRequest;
import com.raju.user.service.UserProfileService;

@RequestMapping("/user")
@RestController
public class UserProfileController {

	private final UserProfileService profileService;

	public UserProfileController(UserProfileService profileService) {
		this.profileService = profileService;
	}
	
	
	//create customer
	
	@PostMapping("/internal/userProfile")
	public ResponseEntity<MainUserProfileResponse> createUserProfile(@RequestBody AddUserRequest req) {
		MainUserProfileResponse response = profileService.createUserProfile(req);
		
		return ResponseEntity.ok(response);
		
	}
	
	@GetMapping("/userProfile/{userid}")
	public ResponseEntity<MainUserProfileResponse> getCustomer(@PathVariable("userid") Long userId) {
	    
		MainUserProfileResponse response = profileService.getCustomer(userId);
	    return ResponseEntity.ok(response);
	}
	
	@PutMapping("/userProfile/update")
	public ResponseEntity<MainUserProfileResponse> updateUserProfile(@RequestBody UpdateUserRequest req){

		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> metaData = new HashMap<>();
		Map<String, Object> data = new HashMap<>();

		try {
			response = profileService.updateUserProfile(req);
		} catch (Exception e) {
			if (e instanceof RuntimeException) {
				String message = e.getCause().getMessage();
				metaData.put("MESSAGE", message);
				metaData.put("ERR-CODE", "ISS-USR-DTL");
				response.setMetaData(metaData);
				response.setData(data);
			} else {
				metaData.put("MESSAGE", "Something went wrong");
				metaData.put("ERR-CODE", "EXCP-USR-DTL");
				metaData.put("CAUSE", e.getCause());
				response.setMetaData(metaData);
				response.setData(data);
			}
			e.printStackTrace();
		}
		return ResponseEntity.ok(response);

	}

	
	@GetMapping("/userProfile/all")
	public ResponseEntity<MainUserProfileResponse> getCustomers () {
		MainUserProfileResponse response = profileService.getCustomers();
		
		return ResponseEntity.ok(response);
		
	}

	@GetMapping("/userProfile/directory")
	public ResponseEntity<MainUserProfileResponse> getUserDirectory() {
		return ResponseEntity.ok(profileService.getCustomers());
	}

	@GetMapping("/userProfile/phone/{phoneNo}")
	public ResponseEntity<MainUserProfileResponse> getCustomerByPhone(@PathVariable("phoneNo") String phoneNo) {
		return ResponseEntity.ok(profileService.getCustomerByPhone(phoneNo));
	}

	@PutMapping("/userProfile/upsert")
	public ResponseEntity<MainUserProfileResponse> upsertCustomerProfile(@RequestBody AddUserRequest req) {
		return ResponseEntity.ok(profileService.upsertCustomerProfile(req));
	}
	
	@DeleteMapping("/userProfile/delete/{customerid}")
	public ResponseEntity<MainUserProfileResponse> deleteCategory(@PathVariable("customerid") Long customerId) {
		MainUserProfileResponse response = null;
		
		return ResponseEntity.ok(response);
		
	}
	
	@GetMapping("/userProfile/role/{userId}")
	public ResponseEntity<MainUserProfileResponse> getRoleByUserId(@PathVariable("userId") Long userId) {
		MainUserProfileResponse response = profileService.getRoleByUserId(userId);
		
		return ResponseEntity.ok(response);
		
	}
	
	@PostMapping("/userProfile/role")
	public ResponseEntity<MainUserProfileResponse> addRoleToUserId(@RequestBody UpdateUserRequest request ) {
		MainUserProfileResponse response = profileService.addRoleToUserId(request);
		
		return ResponseEntity.ok(response);
		
	}

	@DeleteMapping("/userProfile/role/{userId}/{role}")
	public ResponseEntity<MainUserProfileResponse> removeRoleFromUserId(
			@PathVariable("userId") Long userId,
			@PathVariable("role") String role) {
		return ResponseEntity.ok(profileService.removeRoleFromUserId(userId, role));
	}

}
