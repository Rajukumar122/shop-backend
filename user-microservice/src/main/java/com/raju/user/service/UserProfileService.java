package com.raju.user.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import com.raju.user.dto.AddUserRequest;
import com.raju.user.dto.MainAuthResponse;
import com.raju.user.dto.MainUserProfileResponse;
import com.raju.user.dto.UpdateUserRequest;
import com.raju.user.entity.UserAddress;
import com.raju.user.entity.UserProfile;
import com.raju.user.entity.UserRole;
import com.raju.user.repository.AddressRepository;
import com.raju.user.repository.UserProfileRepository;
import com.raju.user.repository.UserRoleRepo;

import jakarta.annotation.PreDestroy;
import jakarta.transaction.Transactional;


@Service
public class UserProfileService {
	
	private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);

	
	private final UserProfileRepository profileRepository;
	private final UserRoleRepo userRoleRepo;
	private final AddressRepository addressRepository;
	private final RestClient userClient;
	private final ExecutorService lookupExecutor = createLookupExecutor();

	private static ExecutorService createLookupExecutor() {
		AtomicInteger counter = new AtomicInteger(1);
		return Executors.newFixedThreadPool(8, runnable -> {
			Thread t = new Thread(runnable, "user-lookup-worker-" + counter.getAndIncrement());
			t.setDaemon(true);
			return t;
		});
	}

	private static RestClient buildDefaultAuthClient() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(5));
		factory.setReadTimeout(Duration.ofSeconds(15));
		return RestClient.builder()
			.baseUrl("http://localhost:8001/auth/internal")
			.requestFactory(factory)
			.build();
	}

	@Autowired
	public UserProfileService(UserProfileRepository profileRepository, AddressRepository addressRepository, UserRoleRepo userRoleRepo) {
		this(profileRepository, addressRepository, userRoleRepo, buildDefaultAuthClient());
	}

	public UserProfileService(
			UserProfileRepository profileRepository,
			AddressRepository addressRepository,
			UserRoleRepo userRoleRepo,
			RestClient userClient) {
		this.profileRepository = profileRepository;
		this.userRoleRepo = userRoleRepo;
		this.addressRepository = addressRepository;
		this.userClient = userClient;
	}

	@PreDestroy
	public void shutdownExecutor() {
		lookupExecutor.shutdown();
	}
	
	
	public MainUserProfileResponse createUserProfile(AddUserRequest req) {

		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (null == req || null == req.getName() || null == req.getPhoneNo()
				|| req.getName().isBlank() || req.getPhoneNo().isBlank()) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-CUST-DTL");
			response.setMetaData(metaData);
			return response;
		}

		String cleanName = req.getName().trim();
		String rawDigits = req.getPhoneNo().replaceAll("\\D", "");
		String cleanPhone = rawDigits.length() > 10
				? rawDigits.substring(rawDigits.length() - 10)
				: rawDigits;
		if (cleanPhone.isEmpty()) {
			cleanPhone = req.getPhoneNo().trim();
		}

		UserProfile existing = null;
		if (req.getUserId() != null) {
			existing = profileRepository.findByUserId(req.getUserId()).orElse(null);
		}
		if (existing == null) {
			List<UserProfile> byPhone = profileRepository.findByPhoneNoOrderByUserProfileIdDesc(cleanPhone);
			if (byPhone != null && !byPhone.isEmpty()) {
				existing = byPhone.get(0);
			} else if (cleanPhone.length() == 10) {
				existing = profileRepository.findLatestByNormalizedPhone(cleanPhone).orElse(null);
			}
		}

		if (existing != null && req.getUserId() != null) {
			List<UserProfile> byPhone = profileRepository.findByPhoneNoOrderByUserProfileIdDesc(cleanPhone);
			UserProfile phoneOwner = (byPhone != null && !byPhone.isEmpty())
					? byPhone.get(0)
					: (cleanPhone.length() == 10 ? profileRepository.findLatestByNormalizedPhone(cleanPhone).orElse(null) : null);
			if (phoneOwner != null
					&& !Objects.equals(phoneOwner.getUserProfileId(), existing.getUserProfileId())
					&& (phoneOwner.getUserId() == null || !Objects.equals(phoneOwner.getUserId(), req.getUserId()))) {
				metaData.put("MESSAGE", "Mobile number is already registered to another customer profile.");
				metaData.put("ERR-CODE", "DUP-CUST-PHONE");
				response.setMetaData(metaData);
				return response;
			}
		}

		UserProfile saved;
		UserAddress savedAddress = null;
		if (existing != null) {
			existing.setName(cleanName);
			existing.setPhoneNo(cleanPhone);
			if (req.getUserId() != null && existing.getUserId() == null) {
				existing.setUserId(req.getUserId());
			}
			saved = profileRepository.save(existing);

			if (saved.getUserId() != null && req.getAddress() != null && !req.getAddress().trim().isEmpty()) {
				List<UserAddress> existingAddrs = addressRepository.findByUserId(saved.getUserId());
				UserAddress targetAddr = (existingAddrs != null && !existingAddrs.isEmpty())
						? existingAddrs.get(existingAddrs.size() - 1)
						: new UserAddress();
				targetAddr.setUserId(saved.getUserId());
				targetAddr.setAddressType(
						req.getAddressType() != null && !req.getAddressType().trim().isEmpty()
								? req.getAddressType().trim()
								: (targetAddr.getAddressType() != null ? targetAddr.getAddressType() : "Primary"));
				targetAddr.setAddress(req.getAddress().trim());
				savedAddress = addressRepository.save(targetAddr);
			}
		} else {
			UserProfile profile = new UserProfile();
			profile.setName(cleanName);
			profile.setPhoneNo(cleanPhone);
			profile.setUserId(req.getUserId());
			saved = profileRepository.save(profile);

			UserAddress address = new UserAddress();
			address.setUserId(saved.getUserId());
			address.setAddressType(req.getAddressType());
			address.setAddress(req.getAddress() != null ? req.getAddress().trim() : null);
			savedAddress = addressRepository.save(address);
		}

		data.put("Customer", saved);
		if (savedAddress != null) {
			data.put("Address", savedAddress);
		}

		metaData.put("MESSAGE", "USER PROFILE has been saved.");
		metaData.put("SUCC-CODE", "SVD-USR-PF-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainUserProfileResponse getCustomerByPhone(String phoneNo) {
		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		String rawDigits = phoneNo != null ? phoneNo.replaceAll("\\D", "") : "";
		String cleanPhone = rawDigits.length() > 10
				? rawDigits.substring(rawDigits.length() - 10)
				: rawDigits;
		if (cleanPhone.isEmpty()) {
			data.put("Customer", null);
			data.put("found", false);
			metaData.put("MESSAGE", "Phone number is required.");
			metaData.put("ERR-CODE", "EMPT-CUST-PHONE");
			response.setMetaData(metaData);
			response.setData(data);
			return response;
		}

		final String lookupPhone = cleanPhone;
		CompletableFuture<UserProfile> profileFuture = CompletableFuture.supplyAsync(() -> {
			List<UserProfile> matches = profileRepository.findByPhoneNoOrderByUserProfileIdDesc(lookupPhone);
			if (matches != null && !matches.isEmpty()) {
				return matches.get(0);
			}
			if (lookupPhone.length() == 10) {
				return profileRepository.findLatestByNormalizedPhone(lookupPhone).orElse(null);
			}
			return null;
		}, lookupExecutor);

		CompletableFuture<UserProfile> authFallbackFuture = CompletableFuture.supplyAsync(() -> {
			try {
				MainAuthResponse authRes = userClient.get()
						.uri("/user/phone/{phoneNo}", lookupPhone)
						.retrieve()
						.body(MainAuthResponse.class);
				if (authRes != null && authRes.getData() != null && Boolean.TRUE.equals(authRes.getData().get("found"))) {
					UserProfile fallback = new UserProfile();
					Object uid = authRes.getData().get("UserId");
					if (uid != null) {
						fallback.setUserId(Long.valueOf(String.valueOf(uid)));
					}
					Object nameVal = authRes.getData().get("name");
					Object phoneVal = authRes.getData().get("phone");
					fallback.setName(nameVal != null ? String.valueOf(nameVal) : "");
					fallback.setPhoneNo(phoneVal != null ? String.valueOf(phoneVal) : lookupPhone);
					return fallback;
				}
			} catch (Exception ex) {
				log.debug("Auth fallback phone lookup skipped/unavailable for {}: {}", lookupPhone, ex.getMessage());
			}
			return null;
		}, lookupExecutor);

		UserProfile resolved = null;
		try {
			resolved = profileFuture.get(3, TimeUnit.SECONDS);
		} catch (Exception ex) {
			log.warn("Local profile lookup interrupted/timed out for phone={}", lookupPhone, ex);
		}

		if (resolved == null) {
			try {
				resolved = authFallbackFuture.get(2, TimeUnit.SECONDS);
			} catch (Exception ex) {
				log.debug("Auth fallback lookup timed out for phone={}", lookupPhone);
			}
		} else {
			authFallbackFuture.cancel(false);
		}

		if (resolved != null) {
			String customerAddress = null;
			if (resolved.getUserId() != null) {
				List<UserAddress> addrs = addressRepository.findByUserId(resolved.getUserId());
				if (addrs != null) {
					for (int i = addrs.size() - 1; i >= 0; i--) {
						String val = addrs.get(i).getAddress();
						if (val != null && !val.trim().isEmpty()) {
							customerAddress = val.trim();
							break;
						}
					}
				}
			}
			data.put("Customer", resolved);
			data.put("address", customerAddress);
			data.put("found", true);
			metaData.put("MESSAGE", "Existing customer found.");
			metaData.put("SUCC-CODE", "CUST-FOUND");
		} else {
			data.put("Customer", null);
			data.put("address", null);
			data.put("found", false);
			metaData.put("MESSAGE", "No customer found for this phone number.");
			metaData.put("SUCC-CODE", "CUST-NOT-FOUND");
		}

		response.setMetaData(metaData);
		response.setData(data);
		return response;
	}

	@Transactional(rollbackOn = Exception.class)
	public MainUserProfileResponse upsertCustomerProfile(AddUserRequest req) {
		MainUserProfileResponse resp = createUserProfile(req);
		if (resp.getMetaData() != null && "SVD-USR-PF-DTL".equals(resp.getMetaData().get("SUCC-CODE"))) {
			Object custObj = resp.getData() != null ? resp.getData().get("Customer") : null;
			if (custObj instanceof UserProfile saved && saved.getUserId() != null) {
				try {
					UpdateUserRequest authSync = new UpdateUserRequest();
					authSync.setUserId(saved.getUserId());
					authSync.setName(saved.getName());
					authSync.setPhoneNo(saved.getPhoneNo());
					userClient.put().uri("/update").body(authSync).retrieve().toBodilessEntity();
				} catch (Exception ex) {
					log.warn("Non-fatal: failed to sync customer edit to auth-microservice for userId={}", saved.getUserId(), ex);
				}
			}
		}
		return resp;
	}
	
	public MainUserProfileResponse getCustomer(Long customerId) {
		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == customerId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-CUST-DTL");
			response.setMetaData(metaData);
			return response;
		}
		CompletableFuture<Optional<UserProfile>> profileFuture = CompletableFuture.supplyAsync(
				() -> profileRepository.findByUserId(customerId), lookupExecutor);
		CompletableFuture<List<UserAddress>> addressesFuture = CompletableFuture.supplyAsync(
				() -> addressRepository.findByUserId(customerId), lookupExecutor);

		Optional<UserProfile> optional;
		List<UserAddress> addresses;
		try {
			CompletableFuture.allOf(profileFuture, addressesFuture).get(10, TimeUnit.SECONDS);
			optional = profileFuture.get();
			addresses = addressesFuture.get();
		} catch (Exception ex) {
			Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
			if (cause instanceof RuntimeException re) throw re;
			throw new IllegalStateException("Failed to fetch customer details: " + customerId, cause);
		}

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Customer Not Found");
			metaData.put("SUCC-CODE", "EMPT-CUST-DTL");
			response.setMetaData(metaData);
			return response;
		}
		data.put("Customer", optional.get());

		if (null != addresses && !addresses.isEmpty()) {
			metaData.put("MESSAGE", "Address Found");
			metaData.put("SUCC-CODE", "SUCC-ADD-DTL");
			response.setMetaData(metaData);
			data.put("Address", addresses);
		}
		

		metaData.put("MESSAGE", "Customer has been found.");
		metaData.put("SUCC-CODE", "GET-CUST-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainUserProfileResponse getCustomers() {
		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		CompletableFuture<List<UserProfile>> profilesFuture =
				CompletableFuture.supplyAsync(profileRepository::findAll, lookupExecutor);
		CompletableFuture<List<UserAddress>> addressesFuture =
				CompletableFuture.supplyAsync(addressRepository::findAll, lookupExecutor);
		CompletableFuture<List<UserRole>> rolesFuture =
				CompletableFuture.supplyAsync(() -> {
					try {
						return userRoleRepo.findAll();
					} catch (Exception ex) {
						log.debug("Failed loading user roles list: {}", ex.getMessage());
						return Collections.<UserRole>emptyList();
					}
				}, lookupExecutor);
		CompletableFuture<List<Map<String, Object>>> authUsersFuture =
				CompletableFuture.supplyAsync(() -> {
					try {
						MainAuthResponse authRes = userClient.get()
								.uri("/users")
								.retrieve()
								.body(MainAuthResponse.class);
						Object rawUsers = authRes != null && authRes.getData() != null
								? authRes.getData().get("Users")
								: null;
						if (rawUsers instanceof List<?> list) {
							List<Map<String, Object>> parsed = new ArrayList<>();
							for (Object item : list) {
								if (item instanceof Map<?, ?> m) {
									Map<String, Object> copy = new HashMap<>();
									m.forEach((k, v) -> copy.put(String.valueOf(k), v));
									parsed.add(copy);
								}
							}
							return parsed;
						}
					} catch (Exception ex) {
						log.debug("Auth directory fetch skipped/unavailable: {}", ex.getMessage());
					}
					return Collections.<Map<String, Object>>emptyList();
				}, lookupExecutor);

		List<UserProfile> profiles = profilesFuture.join();
		List<UserAddress> allAddresses = addressesFuture.join();
		List<UserRole> allRoles = rolesFuture.join();
		List<Map<String, Object>> authUsers = authUsersFuture.join();

		if ((profiles == null || profiles.isEmpty()) && (authUsers == null || authUsers.isEmpty())) {
			metaData.put("MESSAGE", "None of the customers have been found");
			metaData.put("SUCC-CODE", "EMPT-CUST-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Customers", profiles != null ? profiles : Collections.emptyList());

		final Map<Long, List<UserAddress>> addrGrouped = (allAddresses != null && !allAddresses.isEmpty())
				? allAddresses.stream()
						.filter(a -> a.getUserId() != null)
						.collect(Collectors.groupingBy(UserAddress::getUserId))
				: Collections.emptyMap();
		addrGrouped.forEach((uid, addrs) -> data.put("Address~" + uid, addrs));

		Map<Long, List<String>> roleGrouped = new HashMap<>();
		if (allRoles != null && !allRoles.isEmpty()) {
			for (UserRole ur : allRoles) {
				if (ur != null && ur.getUserId() != null && StringUtils.hasText(ur.getRole())) {
					roleGrouped.computeIfAbsent(ur.getUserId(), k -> new ArrayList<>());
					String normalizedRole = ur.getRole().trim().toUpperCase();
					if (!roleGrouped.get(ur.getUserId()).contains(normalizedRole)) {
						roleGrouped.get(ur.getUserId()).add(normalizedRole);
					}
				}
			}
			roleGrouped.forEach((uid, roleList) -> data.put("Roles~" + uid, roleList));
		}

		Map<Long, UserProfile> profileByUserId = new LinkedHashMap<>();
		List<UserProfile> orphanProfiles = new ArrayList<>();
		if (profiles != null) {
			for (UserProfile p : profiles) {
				if (p.getUserId() != null) {
					profileByUserId.put(p.getUserId(), p);
				} else {
					orphanProfiles.add(p);
				}
			}
		}

		Map<Long, Map<String, Object>> mergedByUserId = new LinkedHashMap<>();
		if (authUsers != null) {
			for (Map<String, Object> au : authUsers) {
				Object uidObj = au.get("userId");
				if (uidObj == null) continue;
				Long uid = Long.valueOf(String.valueOf(uidObj));
				UserProfile prof = profileByUserId.get(uid);
				List<UserAddress> addrs = addrGrouped.getOrDefault(uid, Collections.emptyList());
				UserAddress latestAddr = !addrs.isEmpty() ? addrs.get(addrs.size() - 1) : null;
				List<String> roles = roleGrouped.getOrDefault(uid, Collections.emptyList());

				String email = au.get("email") != null ? String.valueOf(au.get("email")) : null;
				String createdBy = au.get("createdBy") != null ? String.valueOf(au.get("createdBy")) : null;
				boolean hasStaffRole = roles.stream().anyMatch(r -> !"CUSTOMER".equalsIgnoreCase(r));
				boolean isRegisteredPortalAccount = Boolean.TRUE.equals(au.get("hasLoginCredentials"))
						&& (createdBy == null || !createdBy.startsWith("BILLING COUNTER"));

				Map<String, Object> entry = new LinkedHashMap<>();
				entry.put("userId", uid);
				entry.put("userProfileId", prof != null ? prof.getUserProfileId() : null);
				entry.put("name", prof != null && StringUtils.hasText(prof.getName()) ? prof.getName() : au.get("name"));
				entry.put("phoneNo", prof != null && StringUtils.hasText(prof.getPhoneNo()) ? prof.getPhoneNo() : au.get("phoneNo"));
				entry.put("email", email);
				entry.put("createdBy", createdBy);
				entry.put("createdAt", au.get("createdAt"));
				entry.put("hasLoginCredentials", Boolean.TRUE.equals(au.get("hasLoginCredentials")));
				entry.put("address", latestAddr != null ? latestAddr.getAddress() : null);
				entry.put("addressType", latestAddr != null ? latestAddr.getAddressType() : null);
				entry.put("roles", roles);
				entry.put("accountType", hasStaffRole ? "STAFF" : (isRegisteredPortalAccount ? "REGISTERED_USER" : "CUSTOMER"));
				mergedByUserId.put(uid, entry);

				if (StringUtils.hasText(email)) {
					data.put("Email~" + uid, email);
				}
			}
		}

		profileByUserId.forEach((uid, prof) -> {
			if (!mergedByUserId.containsKey(uid)) {
				List<UserAddress> addrs = addrGrouped.getOrDefault(uid, Collections.emptyList());
				UserAddress latestAddr = !addrs.isEmpty() ? addrs.get(addrs.size() - 1) : null;
				List<String> roles = roleGrouped.getOrDefault(uid, Collections.emptyList());
				boolean hasStaffRole = roles.stream().anyMatch(r -> !"CUSTOMER".equalsIgnoreCase(r));

				Map<String, Object> entry = new LinkedHashMap<>();
				entry.put("userId", uid);
				entry.put("userProfileId", prof.getUserProfileId());
				entry.put("name", prof.getName());
				entry.put("phoneNo", prof.getPhoneNo());
				entry.put("email", null);
				entry.put("createdBy", null);
				entry.put("createdAt", prof.getCreatedAt() != null ? prof.getCreatedAt().toString() : null);
				entry.put("hasLoginCredentials", false);
				entry.put("address", latestAddr != null ? latestAddr.getAddress() : null);
				entry.put("addressType", latestAddr != null ? latestAddr.getAddressType() : null);
				entry.put("roles", roles);
				entry.put("accountType", hasStaffRole ? "STAFF" : "CUSTOMER");
				mergedByUserId.put(uid, entry);
			}
		});

		List<Map<String, Object>> directory = new ArrayList<>(mergedByUserId.values());
		for (UserProfile orphan : orphanProfiles) {
			Map<String, Object> entry = new LinkedHashMap<>();
			entry.put("userId", null);
			entry.put("userProfileId", orphan.getUserProfileId());
			entry.put("name", orphan.getName());
			entry.put("phoneNo", orphan.getPhoneNo());
			entry.put("email", null);
			entry.put("createdBy", "LEGACY_PROFILE");
			entry.put("createdAt", orphan.getCreatedAt() != null ? orphan.getCreatedAt().toString() : null);
			entry.put("hasLoginCredentials", false);
			entry.put("address", null);
			entry.put("addressType", null);
			entry.put("roles", Collections.emptyList());
			entry.put("accountType", "CUSTOMER");
			directory.add(entry);
		}

		data.put("Directory", directory);
		metaData.put("MESSAGE", "Customers found.");
		metaData.put("SUCC-CODE", "GET-CUST-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}
	
	@Transactional(rollbackOn = Exception.class)
	public MainUserProfileResponse updateUserProfile(UpdateUserRequest req) throws Exception {

		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (req != null && req.getUserId() != null) {

			try {
				Optional<UserProfile> optional = profileRepository.findByUserId(req.getUserId());
				UserProfile profile = optional.get() != null ? optional.get() : optional.orElse(null);
				if (req.getName() != null && !req.getName().isEmpty()) {
					profile.setName(req.getName());
				}
				if (req.getPhoneNo() != null && !req.getPhoneNo().isEmpty()) {
					profile.setPhoneNo(req.getPhoneNo());
				}

				UserProfile saved = profileRepository.save(profile);
				data.put("Customer", saved);

				req.setUserId(saved.getUserId());
				boolean userUpdated = false;
				MainAuthResponse userResponse = null;

				if (null != req.getName() && !req.getName().isEmpty() && !req.getName().isBlank()) {
					userResponse = userClient.put().uri("/update").body(req).retrieve().body(MainAuthResponse.class);
				}

				if (null != userResponse && null != userResponse.getMetaData()
						&& !userResponse.getMetaData().isEmpty()) {
					Map<String, Object> userMeta = userResponse.getMetaData();
					if (null != userMeta && !userMeta.isEmpty() && userMeta.containsKey("SUCC-CODE")
							&& "UPD-USR-DTL".equals(userMeta.get("SUCC-CODE"))) {
						userUpdated = true;
					}
				}

				if (!userUpdated && null != req.getName() && !req.getName().isEmpty()) {
					throw new RuntimeException("Issue with user updating.");
				}

				List<UserAddress> existingUserAddres = addressRepository.findByUserId(req.getUserId());
				List<UserAddress> address = existingUserAddres != null ? existingUserAddres : null;
				if (req.getAddress() != null && !req.getAddress().isEmpty()) {
					if (null != address && !address.isEmpty()) {
						for (UserAddress add : address) {
							if (req.getAddressType() != null && !req.getAddressType().isEmpty()
									&& req.getAddressType().equalsIgnoreCase(add.getAddressType())) {
								add.setAddress(req.getAddress());
							} else if (req.getAddressType() != null && !req.getAddressType().isEmpty()) {
								add.setAddress(req.getAddress());
								add.setAddressType(req.getAddressType());
							}
						}
					}
				} else if (req.getAddressType() != null && !req.getAddressType().isEmpty()) {
					address.get(0).setAddressType(req.getAddressType());
				}
				List<UserAddress> savedAddress = addressRepository.saveAll(address);
				data.put("Address", savedAddress);

				metaData.put("MESSAGE", "USER PROFILE has been Updated.");
				metaData.put("SUCC-CODE", "SVD-USR-DTL");
				response.setMetaData(metaData);
				response.setData(data);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}

		} else {
			metaData.put("MESSAGE", "Invalid request or missing userId.");
			metaData.put("ERR-CODE", "INV-USR-UPD");
			response.setMetaData(metaData);
		}

		return response;
	}


	public MainUserProfileResponse getRoleByUserId(Long userId) {

		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (userId != null) {

			try {
				List<String> roles = userRoleRepo.findRolesByUserId(userId);

				data.put("roles", roles);

				metaData.put("MESSAGE", "USER Roles have been found.");
				metaData.put("SUCC-CODE", "FND-USR-ROLE-DTL");
				response.setMetaData(metaData);
				response.setData(data);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}

		} else {
			metaData.put("MESSAGE", "Invalid request or missing userId.");
			metaData.put("ERR-CODE", "INV-USR-ROL");
			response.setMetaData(metaData);
		}

		return response;
	}


	public MainUserProfileResponse addRoleToUserId(UpdateUserRequest request) {

		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		log.info("➡️ Received addRoleToUserId request: {}", request);

		try {

			if (request == null || request.getUserId() == null || !StringUtils.hasText(request.getRole())) {

				log.warn("⚠️ Invalid request received: {}", request);

				metaData.put("MESSAGE", "Invalid request or missing userId/role.");
				metaData.put("ERR-CODE", "INV-USR-ROL");

				response.setMetaData(metaData);

				return response;
			}

			Long userId = request.getUserId();
			String role = request.getRole().trim().toUpperCase();

			log.info("🔍 Checking existing roles for userId={}, role={}", userId, role);

			List<UserRole> existingRoles = userRoleRepo.findByUserId(userId);

			boolean alreadyExists = existingRoles.stream().anyMatch(r -> role.equalsIgnoreCase(r.getRole()));

			if (alreadyExists) {

				log.info("✅ Role already exists for userId={}, role={}", userId, role);

				data.put("roles", existingRoles);

				metaData.put("MESSAGE", "Role already assigned to user.");
				metaData.put("SUCC-CODE", "ROLE-ALREADY-EXISTS");

			} else {

				UserRole userRole = new UserRole();

				userRole.setUserId(userId);
				userRole.setRole(role);

				userRoleRepo.save(userRole);

				log.info("✅ New role assigned. userId={}, role={}", userId, role);

				List<UserRole> updatedRoles = userRoleRepo.findByUserId(userId);

				data.put("roles", updatedRoles);

				metaData.put("MESSAGE", "Role assigned successfully.");
				metaData.put("SUCC-CODE", "ROLE-ADDED");
			}

		} catch (Exception e) {

			log.error("❌ Error while assigning role", e);

			metaData.put("MESSAGE", "Error while assigning role.");
			metaData.put("ERR-CODE", "ROLE-ADD-ERROR");
		}

		response.setData(data);
		response.setMetaData(metaData);

		log.info("⬅️ Returning addRoleToUserId response: {}", metaData);

		return response;
	}

	public MainUserProfileResponse removeRoleFromUserId(Long userId, String role) {
		MainUserProfileResponse response = new MainUserProfileResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (userId == null || !StringUtils.hasText(role)) {
			metaData.put("MESSAGE", "Invalid request or missing userId/role.");
			metaData.put("ERR-CODE", "INV-USR-ROL");
			response.setMetaData(metaData);
			return response;
		}

		String targetRole = role.trim().toUpperCase();
		try {
			List<UserRole> existingRoles = userRoleRepo.findByUserId(userId);
			List<UserRole> toRemove = existingRoles.stream()
					.filter(r -> targetRole.equalsIgnoreCase(r.getRole()))
					.collect(Collectors.toList());

			if (toRemove.isEmpty()) {
				metaData.put("MESSAGE", "Role " + targetRole + " is not assigned to user #" + userId + ".");
				metaData.put("ERR-CODE", "ROLE-NOT-FOUND");
			} else {
				userRoleRepo.deleteAll(toRemove);
				List<String> remaining = userRoleRepo.findRolesByUserId(userId);
				data.put("roles", remaining);
				metaData.put("MESSAGE", "Role " + targetRole + " revoked successfully.");
				metaData.put("SUCC-CODE", "ROLE-REMOVED");
			}
		} catch (Exception e) {
			log.error("❌ Error while revoking role", e);
			metaData.put("MESSAGE", "Error while revoking role.");
			metaData.put("ERR-CODE", "ROLE-REMOVE-ERROR");
		}

		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}
	

}
