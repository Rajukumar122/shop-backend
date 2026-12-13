package com.raju.auth.controller;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raju.auth.dto.AddUserRequest;
import com.raju.auth.dto.LoginRequest;
import com.raju.auth.dto.MainAuthResponse;
import com.raju.auth.dto.UpdateUserRequest;
import com.raju.auth.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@RequestMapping("/auth")
@RestController
public class AuthController {
	private final AuthService service;
	private static final Logger log = LoggerFactory.getLogger(AuthController.class);

	public AuthController(AuthService service) {
	    this.service = service;
	}

	@PostMapping("/register")
	public ResponseEntity<MainAuthResponse> adduser(HttpServletRequest httpServletRequest, @RequestBody AddUserRequest request) {
	    log.info("➡️ Received /register request: {}", request);
	    MainAuthResponse response = service.addUser(request);
	    log.info("⬅️ Returning response from /register: {}", response);
	    return ResponseEntity.ok(response);
	}

	@PostMapping("/internal/user/profile")
	public ResponseEntity<MainAuthResponse> addUserFromBillingCounter(HttpServletRequest httpServletRequest,
	        @RequestBody AddUserRequest request) {
	    log.info("➡️ Received /user/profile request: {}", request);
	    MainAuthResponse response = null;
	    Map<String, Object> metaData = new HashMap<>();

	    try {
	        response = service.addUserFromBillingCounter(request);
	        log.info("⬅️ Returning response from /user/profile: {}", response);
	    } catch (Exception e) {
	        if (e instanceof RuntimeException) {
	            String message = e.getMessage();
	            metaData.put("MESSAGE", message);
	            metaData.put("ERR-CODE", "ISS-USR-DTL");
	            response.setMetaData(metaData);
	            log.error("❌ RuntimeException in /user/profile: {}", message, e);
	        } else {
	            metaData.put("MESSAGE", "Something went wrong");
	            metaData.put("ERR-CODE", "EXCP-USR-DTL");
	            metaData.put("CAUSE", e.getCause());
	            response.setMetaData(metaData);
	            log.error("❌ Exception in /user/profile", e);
	        }
	    }
	    return ResponseEntity.ok(response);
	}

	@PostMapping("/login")
	public ResponseEntity<MainAuthResponse> login(HttpServletRequest httpServletRequest, @RequestBody LoginRequest request) {
	    log.info("➡️ Received /login request: {}", request);
	    MainAuthResponse response = service.userLogin(request);
	    log.info("⬅️ Returning response from /login: {}", response);
	    return ResponseEntity.ok(response);
	}

	@GetMapping
	public ResponseEntity<MainAuthResponse> me(HttpServletRequest request, HttpServletResponse res) {
	    log.info("➡️ Received /me request with claims: {}", request.getAttribute("claims"));
	    MainAuthResponse response = new MainAuthResponse();

	    Map<String, Object> metaData = new HashMap<>();
	    metaData.put("MESSAGE", "User is verified.!!");
	    metaData.put("SUCC-CODE", "SUCC-ACCN-DTL");
	    metaData.put("CLAIMS", request.getAttribute("claims"));
	    response.setMetaData(metaData);

	    log.info("⬅️ Returning response from /me: {}", response);
	    return ResponseEntity.ok(response);
	}

	@PutMapping("/internal/update")
	public ResponseEntity<MainAuthResponse> updateUser(HttpServletRequest request, @RequestBody UpdateUserRequest req) throws Exception {
	    log.info("➡️ Received /internal/update request: {}", req);
	    MainAuthResponse response = service.updateUser(req);
	    log.info("⬅️ Returning response from /internal/update: {}", response);
	    return ResponseEntity.ok(response);
	}

	@GetMapping("/internal/user/phone/{phoneNo}")
	public ResponseEntity<MainAuthResponse> findUserByPhone(@org.springframework.web.bind.annotation.PathVariable("phoneNo") String phoneNo) {
	    return ResponseEntity.ok(service.findUserByPhone(phoneNo));
	}

	@GetMapping("/user/phone/{phoneNo}")
	public ResponseEntity<MainAuthResponse> findUserByPhonePublic(@org.springframework.web.bind.annotation.PathVariable("phoneNo") String phoneNo) {
	    return ResponseEntity.ok(service.findUserByPhone(phoneNo));
	}

	@GetMapping("/internal/user/email/{email}")
	public ResponseEntity<MainAuthResponse> findUserByEmailInternal(@org.springframework.web.bind.annotation.PathVariable("email") String email) {
	    return ResponseEntity.ok(service.findUserByEmail(email));
	}

	@GetMapping("/user/email/{email}")
	public ResponseEntity<MainAuthResponse> findUserByEmail(@org.springframework.web.bind.annotation.PathVariable("email") String email) {
	    return ResponseEntity.ok(service.findUserByEmail(email));
	}

	@GetMapping("/internal/users")
	public ResponseEntity<MainAuthResponse> listUsersInternal() {
	    return ResponseEntity.ok(service.listUsers());
	}

	@GetMapping("/users")
	public ResponseEntity<MainAuthResponse> listUsers() {
	    return ResponseEntity.ok(service.listUsers());
	}

	
	
	
//
//	private final AuthService service;
//	
//	public AuthController (AuthService service) {
//		this.service = service;
//		
//	}
//	@PostMapping("/register")
//	public ResponseEntity<MainAuthResponse> adduser (HttpServletRequest httpServletRequest, @RequestBody AddUserRequest request) {
//		MainAuthResponse response = service.addUser(request);
//		return ResponseEntity.ok(response);
//	}
//	@PostMapping("/user/profile")
//	public ResponseEntity<MainAuthResponse> addUserFromBillingCounter(HttpServletRequest httpServletRequest,
//			@RequestBody AddUserRequest request) {
//		MainAuthResponse response = null;
//		Map<String, Object> metaData = new HashMap<>();
//
//		try {
//			response = service.addUserFromBillingCounter(request);
//		} catch (Exception e) {
//			if (e instanceof RuntimeException) {
//				String message = e.getMessage();
//				metaData.put("MESSAGE", message);
//				metaData.put("ERR-CODE", "ISS-USR-DTL");
//				response.setMetaData(metaData);
//			} else {
//				metaData.put("MESSAGE", "Something went wrong");
//				metaData.put("ERR-CODE", "EXCP-USR-DTL");
//				metaData.put("CAUSE", e.getCause());
//				response.setMetaData(metaData);
//				e.printStackTrace();
//			}
//		}
//		return ResponseEntity.ok(response);
//	}
//	@PostMapping("/login")
//	public ResponseEntity<MainAuthResponse> login (HttpServletRequest httpServletRequest, @RequestBody LoginRequest request) {
//		MainAuthResponse response = service.userLogin(request);
//		return ResponseEntity.ok(response);
//	}
//	
//	@GetMapping
//	public ResponseEntity<MainAuthResponse> me (HttpServletRequest request, HttpServletResponse res) {
//		MainAuthResponse response = new MainAuthResponse();
//
//		
//		Map<String, Object> metaData = new HashMap<>();
//
//		metaData.put("MESSAGE", "User is verified.!!");
//		metaData.put("SUCC-CODE", "SUCC-ACCN-DTL");
//		metaData.put("CLAIMS", request.getAttribute("claims"));
//		response.setMetaData(metaData);
//		return ResponseEntity.ok(response);
//	}
//	
//	@PutMapping("/internal/update")
//	public ResponseEntity<MainAuthResponse>  updateUser(HttpServletRequest request,  @RequestBody UpdateUserRequest req) throws Exception {
//
//		MainAuthResponse response = service.updateUser(req);
//		return ResponseEntity.ok(response);
//	}
//	
}
