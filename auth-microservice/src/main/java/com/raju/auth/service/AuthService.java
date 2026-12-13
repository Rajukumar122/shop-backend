package com.raju.auth.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.raju.auth.dto.AddUserRequest;
import com.raju.auth.dto.LoginRequest;
import com.raju.auth.dto.MainAuthResponse;
import com.raju.auth.dto.MainUserProfileResponse;
import com.raju.auth.dto.UpdateUserRequest;
import com.raju.auth.entity.User;
import com.raju.auth.repository.UserRepository;
import com.raju.auth.utility.UtilityToken;

import jakarta.transaction.Transactional;

@Service
public class AuthService {
	
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	private final UserRepository userRepository;
	private final UtilityToken utilityToken;
	
    private final RestClient userClient;

	private static RestClient buildDefaultUserClient() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(5));
		factory.setReadTimeout(Duration.ofSeconds(15));
		return RestClient.builder()
			.baseUrl("http://localhost:8003/user")
			.requestFactory(factory)
			.build();
	}

	@Autowired
	public AuthService (UserRepository userRepository, UtilityToken utilityToken) {
		this(userRepository, utilityToken, buildDefaultUserClient());
	}

	public AuthService(UserRepository userRepository, UtilityToken utilityToken, RestClient userClient) {
		this.userRepository = userRepository;
		this.utilityToken = utilityToken;
		this.userClient = userClient;
	}
	
	private String normalizePhone(String rawPhone) {
		if (rawPhone == null) return "";
		String digits = rawPhone.replaceAll("\\D", "");
		if (digits.length() > 10) {
			return digits.substring(digits.length() - 10);
		}
		return digits.isEmpty() ? rawPhone.trim() : digits;
	}

	private String normalizeEmail(String rawEmail) {
		if (rawEmail == null) return null;
		String trimmed = rawEmail.trim().toLowerCase();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private User findExistingByPhone(String cleanPhone) {
		if (cleanPhone == null || cleanPhone.isBlank()) return null;
		List<User> exact = userRepository.findByPhoneNo(cleanPhone);
		if (exact != null && !exact.isEmpty()) {
			return exact.get(exact.size() - 1);
		}
		if (cleanPhone.length() == 10) {
			return userRepository.findLatestByNormalizedPhone(cleanPhone).orElse(null);
		}
		return null;
	}

	private User findExistingByEmail(String cleanEmail) {
		if (cleanEmail == null || cleanEmail.isBlank()) return null;
		List<User> ignoreCaseMatches = userRepository.findByEmailIgnoreCase(cleanEmail);
		if (ignoreCaseMatches != null && !ignoreCaseMatches.isEmpty()) {
			return ignoreCaseMatches.get(ignoreCaseMatches.size() - 1);
		}
		List<User> exactMatches = userRepository.findByEmail(cleanEmail);
		if (exactMatches != null && !exactMatches.isEmpty()) {
			return exactMatches.get(exactMatches.size() - 1);
		}
		return null;
	}

	public MainAuthResponse addUser(AddUserRequest request) {
		MainAuthResponse response = new MainAuthResponse();
		log.info("➡️ Entering addUser method with request: {}", request);
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		
		String cleanName = request != null && request.getName() != null ? request.getName().trim() : "";
		String cleanEmail = request != null ? normalizeEmail(request.getEmail()) : null;
		String rawPassword = request != null ? request.getPassword() : null;
		String cleanPhone = request != null && request.getPhoneNo() != null && !request.getPhoneNo().isBlank()
				? normalizePhone(request.getPhoneNo())
				: null;

		if (cleanEmail == null || rawPassword == null || rawPassword.isBlank() || cleanName.isEmpty()) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-USR-DTL");
			response.setMetaData(metaData);
			log.warn("⚠️ Missing required fields in addUser request: {}", request);
			return response;
		}

		User emailOwner = findExistingByEmail(cleanEmail);
		if (emailOwner != null) {
			metaData.put("MESSAGE", "An account with this email already exists.");
			metaData.put("ERR-CODE", "DUP-USR-EMAIL");
			response.setMetaData(metaData);
			return response;
		}

		if (cleanPhone != null) {
			User phoneOwner = findExistingByPhone(cleanPhone);
			if (phoneOwner != null) {
				metaData.put("MESSAGE", "An account with this mobile number already exists.");
				metaData.put("ERR-CODE", "DUP-USR-PHONE");
				response.setMetaData(metaData);
				return response;
			}
		}

		User user = new User();
		user.setName(cleanName);
		user.setEmail(cleanEmail);
		if (cleanPhone != null) {
			user.setPhoneNo(cleanPhone);
		}
		user.setPassword(rawPassword);
		user.setCreatedAt(LocalDateTime.now());
		user.setCreatedBy(request.getCreatedBy() != null && !request.getCreatedBy().isBlank()
				? request.getCreatedBy().trim()
				: "SYSTEM");
		
		User saveduser = userRepository.save(user);
		log.debug("✅ User saved successfully with ID: {}", saveduser.getId());

		if (cleanPhone != null) {
			try {
				AddUserRequest profileSync = new AddUserRequest();
				profileSync.setUserId(saveduser.getId());
				profileSync.setName(cleanName);
				profileSync.setPhoneNo(cleanPhone);
				profileSync.setEmail(cleanEmail);
				profileSync.setAddress(request.getAddress());
				profileSync.setAddressType(request.getAddressType());
				userClient.post().uri("/internal/userProfile").body(profileSync).retrieve().body(MainUserProfileResponse.class);
			} catch (Exception ex) {
				log.warn("Non-fatal: failed to sync registered user profile for userId={}", saveduser.getId(), ex);
			}
		}
		
		data.put("UserId", saveduser.getId());
		data.put("email", saveduser.getEmail());
		data.put("name", saveduser.getName());
		data.put("phone", saveduser.getPhoneNo());
		
		metaData.put("MESSAGE", "Your account has been created, you are welcome in this organization.");
		metaData.put("SUCC-CODE", "SUCCESS-USR-DTL");
		
		response.setMetaData(metaData);
		response.setData(data);
		 log.info("⬅️ Returning response from addUser: {}", response);
		return response;
	}
	
	@Transactional(rollbackOn = Exception.class)
	public MainAuthResponse addUserFromBillingCounter(AddUserRequest request) throws Exception {
	    MainAuthResponse response = new MainAuthResponse();
	    log.info("➡️ Entering addUserFromBillingCounter with request: {}", request);

	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    if (null == request || null == request.getPhoneNo() || null == request.getName()
	            || request.getPhoneNo().isBlank() || request.getName().isBlank()) {
	        metaData.put("MESSAGE", "Please fill all the necessary details.");
	        metaData.put("ERR-CODE", "EMPT-USR-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: Missing phoneNo or name in request: {}", request);
	        return response;
	    }

	    String cleanName = request.getName().trim();
	    String cleanPhone = normalizePhone(request.getPhoneNo());
	    String cleanEmail = normalizeEmail(request.getEmail());

	    User existing = null;
	    if (request.getUserId() != null) {
	        existing = userRepository.findById(request.getUserId()).orElse(null);
	    }
	    if (existing == null) {
	        existing = findExistingByPhone(cleanPhone);
	    }

	    if (existing != null) {
	        if (!Objects.equals(existing.getPhoneNo(), cleanPhone)) {
	            User phoneOwner = findExistingByPhone(cleanPhone);
	            if (phoneOwner != null && !Objects.equals(phoneOwner.getId(), existing.getId())) {
	                metaData.put("MESSAGE", "Mobile number " + cleanPhone + " is already registered to another user (#" + phoneOwner.getId() + ").");
	                metaData.put("ERR-CODE", "DUP-USR-PHONE");
	                response.setMetaData(metaData);
	                return response;
	            }
	        }

	        if (cleanEmail != null) {
	            User emailOwner = findExistingByEmail(cleanEmail);
	            if (emailOwner != null && !Objects.equals(emailOwner.getId(), existing.getId())) {
	                metaData.put("MESSAGE", "Email " + cleanEmail + " is already registered to another user (#" + emailOwner.getId() + ").");
	                metaData.put("ERR-CODE", "DUP-USR-EMAIL");
	                response.setMetaData(metaData);
	                return response;
	            }
	        }

	        boolean changed = !Objects.equals(existing.getName(), cleanName)
	                || !Objects.equals(existing.getPhoneNo(), cleanPhone)
	                || (cleanEmail != null && !Objects.equals(normalizeEmail(existing.getEmail()), cleanEmail));

	        boolean hasAddressUpdate = request.getAddress() != null && !request.getAddress().isBlank();
	        boolean hasPasswordUpdate = request.getPassword() != null && !request.getPassword().isBlank()
	                && (existing.getPassword() == null || existing.getPassword().isBlank());

	        if (changed || hasPasswordUpdate) {
	            existing.setName(cleanName);
	            existing.setPhoneNo(cleanPhone);
	            if (cleanEmail != null) {
	                existing.setEmail(cleanEmail);
	            }
	            if (hasPasswordUpdate) {
	                existing.setPassword(request.getPassword());
	            }
	            String actor = request.getCreatedBy() != null ? request.getCreatedBy() : "SYSTEM";
	            existing.setUpdateBy("BILLING COUNTER~" + actor);
	            existing = userRepository.save(existing);
	        }

	        if (changed || hasAddressUpdate) {
	            AddUserRequest profileSync = new AddUserRequest();
	            profileSync.setUserId(existing.getId());
	            profileSync.setName(cleanName);
	            profileSync.setPhoneNo(cleanPhone);
	            profileSync.setEmail(existing.getEmail());
	            if (hasAddressUpdate) {
	                profileSync.setAddress(request.getAddress().trim());
	                profileSync.setAddressType(request.getAddressType());
	            }
	            try {
	                userClient.post().uri("/internal/userProfile").body(profileSync).retrieve().body(MainUserProfileResponse.class);
	            } catch (Exception e) {
	                log.error("❌ Failed to sync updated profile for userId: {}", existing.getId(), e);
	                throw new RuntimeException("Profile service unavailable", e);
	            }
	        }

	        data.put("UserId", existing.getId());
	        data.put("email", existing.getEmail());
	        data.put("name", existing.getName());
	        data.put("phone", existing.getPhoneNo());
	        metaData.put("MESSAGE", (changed || hasAddressUpdate) ? "Existing customer updated." : "Welcome old user, in this organization.");
	        metaData.put("SUCC-CODE", "SUCCESS-USR-DTL");

	        response.setMetaData(metaData);
	        response.setData(data);

	        log.info("⬅️ Returning response from addUserFromBillingCounter: {}", response);
	        return response;
	    }

	    if (cleanEmail != null) {
	        User emailOwner = findExistingByEmail(cleanEmail);
	        if (emailOwner != null) {
	            metaData.put("MESSAGE", "Email " + cleanEmail + " is already registered to another user (#" + emailOwner.getId() + ").");
	            metaData.put("ERR-CODE", "DUP-USR-EMAIL");
	            response.setMetaData(metaData);
	            return response;
	        }
	    }

	    request.setName(cleanName);
	    request.setPhoneNo(cleanPhone);
	    request.setEmail(cleanEmail);
	    
	    User user = new User();
	    user.setName(request.getName());
	    user.setEmail(cleanEmail);
	    user.setPhoneNo(request.getPhoneNo());
	    user.setPassword(request.getPassword());
	    user.setCreatedAt(LocalDateTime.now());
	    String creator = (request.getCreatedBy() != null && !request.getCreatedBy().isBlank())
	            ? request.getCreatedBy().trim()
	            : "SYSTEM";
	    user.setCreatedBy(creator.startsWith("ADMIN") || creator.startsWith("SYSTEM")
	            ? creator
	            : "BILLING COUNTER~" + creator);

	    User saveduser = userRepository.save(user);
	    log.debug("✅ User saved successfully with ID: {}", saveduser.getId());

	    request.setUserId(saveduser.getId());
	    boolean profileSaved = false;
	    MainUserProfileResponse userResponse = null;
	    try {
	        log.info("➡️ Calling profile service for userId: {}", saveduser.getId());
	        userResponse = userClient.post().uri("/internal/userProfile").body(request).retrieve().body(MainUserProfileResponse.class);
	        log.info("⬅️ Profile service responded: {}", userResponse);
	    } catch (Exception e) {
	        log.error("❌ Profile service unavailable for userId: {}", saveduser.getId(), e);
	        throw new RuntimeException("Profile service unavailable", e);
	    }

	    if (null != userResponse && null != userResponse.getMetaData() && !userResponse.getMetaData().isEmpty()) {
	        Map<String, Object> userMeta = userResponse.getMetaData();
	        if (null != userMeta && !userMeta.isEmpty() && userMeta.containsKey("SUCC-CODE")
	                && "SVD-USR-PF-DTL".equals(userMeta.get("SUCC-CODE"))) {
	            profileSaved = true;
	            log.debug("✅ Profile saved successfully for userId: {}", saveduser.getId());
	        }
	    }

	    if (!profileSaved) {
	        log.error("❌ Profile saving failed for userId: {}", saveduser.getId());
	        throw new RuntimeException("Issue with profile saving.");
	    }

	    data.put("UserId", saveduser.getId());
	    data.put("email", saveduser.getEmail());
	    data.put("name", saveduser.getName());
	    data.put("phone", request.getPhoneNo());

	    metaData.put("MESSAGE", "Your account has been created, you are welcome in this organization.");
	    metaData.put("SUCC-CODE", "SUCCESS-USR-DTL");

	    response.setMetaData(metaData);
	    response.setData(data);

	    log.info("⬅️ Returning response from addUserFromBillingCounter: {}", response);
	    return response;
	}

	
//	@Transactional(rollbackOn = Exception.class)
//	public MainAuthResponse addUserFromBillingCounter(AddUserRequest request) throws Exception {
//		MainAuthResponse response = new MainAuthResponse();
//		log.info("➡️ Entering addUserFromBillingCounter with request: {}", request);
//
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//
//		if (null == request.getPhoneNo() || null == request.getName()) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-USR-DTL");
//			response.setMetaData(metaData);
//			log.warn("⚠️ Validation failed: Missing phoneNo or name in request: {}", request);
//			return response;
//		}
//		User user = new User();
//		user.setName(request.getName());
//		user.setEmail(request.getEmail());
//		user.setPassword(request.getPassword());
//		user.setCreatedAt(LocalDateTime.now());
//		user.setCreatedBy("BILLING COUNTER");
//
//		User saveduser = userRepository.save(user);
//
//		request.setUserId(saveduser.getId());
//		boolean profileSaved = false;
//		MainUserProfileResponse userResponse = null;
//		try {
//			userResponse = profileClient.post().body(request).retrieve().body(MainUserProfileResponse.class);
//		} catch (Exception e) {
//			throw new RuntimeException("Profile service unavailable", e);
//		}
//
//		if (null != userResponse && null != userResponse.getMetaData() && !userResponse.getMetaData().isEmpty()) {
//			Map<String, Object> userMeta = userResponse.getMetaData();
//			if (null != userMeta && !userMeta.isEmpty() && userMeta.containsKey("SUCC-CODE")
//					&& "SVD-USR-PF-DTL".equals(userMeta.get("SUCC-CODE"))) {
//				profileSaved = true;
//			}
//		}
//
//		if (!profileSaved) {
//			throw new RuntimeException("Issue with profile saving.");
//		}
//
//		data.put("UserId", saveduser.getId());
//		data.put("email", saveduser.getEmail());
//		data.put("name", saveduser.getName());
//		data.put("phone", request.getPhoneNo());
//
//		metaData.put("MESSAGE", "Your account has been created, you are welcome in this organization.");
//		metaData.put("SUCC-CODE", "SUCCESS-USR-DTL");
//
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
	
	public MainAuthResponse userLogin(LoginRequest request) {
	    log.info("➡️ Entering userLogin with request: {}", request);
	    MainAuthResponse response = new MainAuthResponse();

	    Map<String, Object> metaData = new HashMap<>();

	    if (null == request.getEmail() || null == request.getPassword()) {
	        metaData.put("MESSAGE", "Please fill all the necessary details.");
	        metaData.put("ERR-CODE", "EMPT-USR-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: Missing email or password in request: {}", request);
	        return response;
	    }

	    List<User> saveduser = userRepository.findByEmail(request.getEmail());
	    if (null == saveduser || saveduser.isEmpty()) {
	        metaData.put("MESSAGE", "Please register Yourself Account has not been found.");
	        metaData.put("ERR-CODE", "EMPT-ACCN-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ No account found for email: {}", request.getEmail());
	        return response;
	    }

	    User user = saveduser.get(0);
	    String dbPassword = user.getPassword();
	    String reqPassword = request.getPassword();

	    if (null != reqPassword && null != dbPassword) {
	        boolean matched = reqPassword.equals(dbPassword);

	        if (matched) {
	            log.debug("✅ Password matched for user: {}", user.getEmail());
	            String roles = null;
	            
	            List<String> availableRoles = userRepository.findRoleByUserId(user.getId());
	            
				if (null != availableRoles && !availableRoles.isEmpty()) {
					roles = availableRoles.stream().collect(Collectors.joining("~"));
				}
	            
	            
	            Map<String, Object> data = new HashMap<>();
	            data.put("roles", roles);
	            data.put("email", user.getEmail());
	            data.put("name", user.getName());

	            String token = utilityToken.generateToken(user.getEmail(), data);
	            log.info("🎟️ Token generated successfully for user: {}", user.getEmail());

	            metaData.put("token", token);
	            metaData.put("MESSAGE", "Logging Success.");
	            metaData.put("SUCC-CODE", "SUCC-ACCN-DTL");

	            response.setData(data);
	            response.setMetaData(metaData);
	        } else {
	            metaData.put("MESSAGE", "Invalid Password.");
	            metaData.put("ERR-CODE", "INV-ACCN-DTL-PASS");
	            response.setMetaData(metaData);
	            log.error("❌ Invalid password attempt for user: {}", user.getEmail());
	        }
	    }

	    log.info("⬅️ Returning response from userLogin: {}", response);
	    return response;
	}

	
//	public MainAuthResponse userLogin(LoginRequest request) {
//		log.info("Entering Method: userLogin of AuthService:"+request);
//		MainAuthResponse response = new MainAuthResponse();
//
//		//Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//
//		if (null == request.getEmail() || null == request.getPassword()) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-USR-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		List<User> saveduser = userRepository.findByEmail(request.getEmail());
//
//		if (null == saveduser || saveduser.isEmpty()) {
//
//			metaData.put("MESSAGE", "Please register Yourself Account has not been found.");
//			metaData.put("ERR-CODE", "EMPT-ACCN-DTL");
//			response.setMetaData(metaData);
//			return response;
//
//		}
//
//		User user = saveduser.get(0);
//		String dbPassword = user.getPassword();
//		String reqPassword = request.getPassword();
//
//		if (null != reqPassword && null != dbPassword) {
//			boolean matched = reqPassword.equals(dbPassword);
//
//			if (matched) {
//				
//				Map<String , Object> data = new HashMap<String, Object>();
//				data.put("ROLE", "SHOP_USER_ROLE");
//				data.put("email", user.getEmail());
//				data.put("name", user.getName());
//				
//				String token = utilityToken.generateToken(user.getEmail(), data);
//				
//				metaData.put("token", token);
//				metaData.put("MESSAGE", "Logging Success.");
//				metaData.put("SUCC-CODE", "SUCC-ACCN-DTL");
//				
//				response.setMetaData(metaData);
//			} else {
//				metaData.put("MESSAGE", "Invalid Password.");
//				metaData.put("ERR-CODE", "INV-ACCN-DTL-PASS");
//				response.setMetaData(metaData);
//			}
//		}
//		log.info("returning response from userlogin: {}", response);
//		return response;
//	}
	
	public MainAuthResponse updateUser(UpdateUserRequest req) throws Exception {
	    log.info("➡️ Entering updateUser with request: {}", req);

	    MainAuthResponse response = new MainAuthResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    if (null == req || null == req.getName() || req.getName().isEmpty()) {
	        metaData.put("MESSAGE", "Please fill all the necessary details.");
	        metaData.put("ERR-CODE", "EMPT-CUST-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: Missing name or request object is null: {}", req);
	        return response;
	    }

	    try {
	        if (req.getUserId() != null) {
	            log.info("➡️ Attempting to update user with ID: {}", req.getUserId());
	            Optional<User> optional = userRepository.findById(req.getUserId());
	            User user = optional.get() != null ? optional.get() : null;

	            if (user == null) {
	                log.error("❌ No user found with ID: {}", req.getUserId());
	                throw new RuntimeException("User not found for update.");
	            }

	            user.setName(req.getName());
	            if (req.getPhoneNo() != null && !req.getPhoneNo().isBlank()) {
	                user.setPhoneNo(req.getPhoneNo().trim());
	            }
	            User saved = userRepository.save(user);
	            log.debug("✅ User updated successfully with ID: {}", saved.getId());

	            data.put("User", saved);
	            metaData.put("MESSAGE", "USER PROFILE has been update.");
	            metaData.put("SUCC-CODE", "UPD-USR-DTL");
	            response.setMetaData(metaData);
	            response.setData(data);
	        }
	    } catch (Exception e) {
	        log.error("❌ Exception while updating user with ID: {}", req.getUserId(), e);
	        throw new RuntimeException("Issue while updating the user name of user auth table.", e);
	    }

	    log.info("⬅️ Returning response from updateUser: {}", response);
	    return response;
	}

	public MainAuthResponse findUserByPhone(String phoneNo) {
	    MainAuthResponse response = new MainAuthResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    String cleanPhone = phoneNo != null ? phoneNo.replaceAll("\\D", "") : "";
	    if (cleanPhone.length() > 10) {
	        cleanPhone = cleanPhone.substring(cleanPhone.length() - 10);
	    }

	    User matched = null;
	    if (!cleanPhone.isEmpty()) {
	        List<User> exact = userRepository.findByPhoneNo(cleanPhone);
	        if (exact != null && !exact.isEmpty()) {
	            matched = exact.get(exact.size() - 1);
	        } else if (cleanPhone.length() == 10) {
	            matched = userRepository.findLatestByNormalizedPhone(cleanPhone).orElse(null);
	        }
	    }

	    if (matched != null) {
	        data.put("UserId", matched.getId());
	        data.put("name", matched.getName());
	        data.put("email", matched.getEmail());
	        data.put("phone", matched.getPhoneNo());
	        data.put("createdBy", matched.getCreatedBy());
	        data.put("found", true);
	        metaData.put("MESSAGE", "Customer found in auth table.");
	        metaData.put("SUCC-CODE", "USER-FOUND");
	    } else {
	        data.put("found", false);
	        metaData.put("MESSAGE", "Customer not found in auth table.");
	        metaData.put("SUCC-CODE", "USER-NOT-FOUND");
	    }

	    response.setData(data);
	    response.setMetaData(metaData);
	    return response;
	}

	public MainAuthResponse findUserByEmail(String email) {
	    MainAuthResponse response = new MainAuthResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    String cleanEmail = normalizeEmail(email);
	    User matched = cleanEmail != null ? findExistingByEmail(cleanEmail) : null;

	    if (matched != null) {
	        data.put("UserId", matched.getId());
	        data.put("name", matched.getName());
	        data.put("email", matched.getEmail());
	        data.put("phone", matched.getPhoneNo());
	        data.put("createdBy", matched.getCreatedBy());
	        data.put("found", true);
	        metaData.put("MESSAGE", "User found by email.");
	        metaData.put("SUCC-CODE", "USER-FOUND");
	    } else {
	        data.put("found", false);
	        metaData.put("MESSAGE", "No user found for this email.");
	        metaData.put("SUCC-CODE", "USER-NOT-FOUND");
	    }

	    response.setData(data);
	    response.setMetaData(metaData);
	    return response;
	}

	public MainAuthResponse listUsers() {
	    MainAuthResponse response = new MainAuthResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    List<User> all = userRepository.findAll();
	    List<Map<String, Object>> safeUsers = (all == null ? List.<User>of() : all).stream().map(u -> {
	        Map<String, Object> row = new HashMap<>();
	        row.put("userId", u.getId());
	        row.put("name", u.getName());
	        row.put("email", u.getEmail());
	        row.put("phoneNo", u.getPhoneNo());
	        row.put("createdBy", u.getCreatedBy());
	        row.put("createdAt", u.getCreatedAt() != null ? u.getCreatedAt().toString() : null);
	        row.put("hasLoginCredentials", u.getEmail() != null && !u.getEmail().isBlank() && u.getPassword() != null && !u.getPassword().isBlank());
	        return row;
	    }).collect(Collectors.toList());

	    data.put("Users", safeUsers);
	    metaData.put("MESSAGE", "Users loaded.");
	    metaData.put("SUCC-CODE", "USERS-FOUND");
	    response.setData(data);
	    response.setMetaData(metaData);
	    return response;
	}

//	public MainAuthResponse updateUser(UpdateUserRequest req) throws Exception{
//		MainAuthResponse response = new MainAuthResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//
//		if (null == req || null == req.getName() || req.getName().isEmpty()) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-CUST-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//	
//
//		try {
//			if (req.getUserId() != null) {
//				Optional<User> optional = userRepository.findById(req.getUserId());
//				User user = optional.get() != null ? optional.get():null;
//				user.setName(req.getName());
//				User saved = userRepository.save(user);
//				data.put("User", saved);
//				metaData.put("MESSAGE", "USER PROFILE has been update.");
//				metaData.put("SUCC-CODE", "UPD-USR-DTL");
//				response.setMetaData(metaData);
//				response.setData(data);
//			}
//		}catch (Exception e) {
//			throw new RuntimeException("Issue while updating the user name of user auth table.");
//		}
//		log.info("returning response from updateUser: {}", response);
//		return response;
//	}

}
