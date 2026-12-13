package com.raju.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import com.raju.user.controller.UserProfileController;
import com.raju.user.dto.AddUserRequest;
import com.raju.user.dto.MainUserProfileResponse;
import com.raju.user.entity.UserAddress;
import com.raju.user.entity.UserProfile;
import com.raju.user.entity.UserRole;
import com.raju.user.repository.AddressRepository;
import com.raju.user.repository.UserProfileRepository;
import com.raju.user.repository.UserRoleRepo;
import com.raju.user.service.UserProfileService;

@ExtendWith(MockitoExtension.class)
class UserProfileLookupAndUpsertTests {

    @Mock private UserProfileRepository profileRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private UserRoleRepo userRoleRepo;

    private UserProfileService profileService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        profileService = new UserProfileService(profileRepository, addressRepository, userRoleRepo);
        mockMvc = MockMvcBuilders.standaloneSetup(new UserProfileController(profileService)).build();
    }

    @Test
    void getCustomerByPhone_returnsExistingCustomerOrNotFound() throws Exception {
        UserProfile existing = new UserProfile();
        existing.setUserProfileId(5L);
        existing.setUserId(24L);
        existing.setName("Rahul Verma");
        existing.setPhoneNo("7079527220");

        when(profileRepository.findByPhoneNoOrderByUserProfileIdDesc("7079527220"))
            .thenReturn(List.of(existing));
        when(profileRepository.findByPhoneNoOrderByUserProfileIdDesc("9999999999"))
            .thenReturn(List.of());

        MainUserProfileResponse found = profileService.getCustomerByPhone("70795-27220");
        assertEquals("CUST-FOUND", found.getMetaData().get("SUCC-CODE"));
        assertEquals(true, found.getData().get("found"));
        assertEquals("Rahul Verma", ((UserProfile) found.getData().get("Customer")).getName());

        mockMvc.perform(get("/user/userProfile/phone/9999999999"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.metaData['SUCC-CODE']").value("CUST-NOT-FOUND"))
            .andExpect(jsonPath("$.data.found").value(false));
    }

    @Test
    void upsertCustomerProfile_updatesExistingByUserIdOrPhoneWithoutDuplicates() throws Exception {
        UserProfile existing = new UserProfile();
        existing.setUserProfileId(8L);
        existing.setUserId(42L);
        existing.setName("Old Name");
        existing.setPhoneNo("7079527220");

        when(profileRepository.findByUserId(42L)).thenReturn(Optional.of(existing));
        when(profileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        AddUserRequest editReq = new AddUserRequest();
        editReq.setUserId(42L);
        editReq.setName("Edited Name");
        editReq.setPhoneNo("7079527221");

        MainUserProfileResponse updated = profileService.createUserProfile(editReq);
        assertEquals("SVD-USR-PF-DTL", updated.getMetaData().get("SUCC-CODE"));
        UserProfile saved = (UserProfile) updated.getData().get("Customer");
        assertEquals("Edited Name", saved.getName());
        assertEquals("7079527221", saved.getPhoneNo());
        verify(addressRepository, never()).save(any(UserAddress.class));

        // New customer path creates both profile and address via /user/userProfile/upsert
        when(profileRepository.findByPhoneNoOrderByUserProfileIdDesc("8888877777")).thenReturn(List.of());
        when(addressRepository.save(any(UserAddress.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(put("/user/userProfile/upsert")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New Customer\",\"phoneNo\":\"8888877777\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.metaData['SUCC-CODE']").value("SVD-USR-PF-DTL"))
            .andExpect(jsonPath("$.data.Customer.name").value("New Customer"))
            .andExpect(jsonPath("$.data.Customer.phoneNo").value("8888877777"));
    }

    @Test
    void getCustomerByPhone_usesParallelAuthFallbackWhenLocalProfileMissing() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth-internal");
        MockRestServiceServer authServer = MockRestServiceServer.bindTo(builder).build();
        UserProfileService parallelService = new UserProfileService(profileRepository, addressRepository, userRoleRepo, builder.build());

        when(profileRepository.findByPhoneNoOrderByUserProfileIdDesc("7079527220")).thenReturn(List.of());
        when(profileRepository.findLatestByNormalizedPhone("7079527220")).thenReturn(Optional.empty());

        authServer.expect(requestTo("http://auth-internal/user/phone/7079527220"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"metaData\":{\"SUCC-CODE\":\"USER-FOUND\"},\"data\":{\"found\":true,\"UserId\":1,\"name\":\"RAJU\",\"phone\":\"7079527220\"}}", MediaType.APPLICATION_JSON));

        MainUserProfileResponse res = parallelService.getCustomerByPhone("7079527220");
        assertEquals("CUST-FOUND", res.getMetaData().get("SUCC-CODE"));
        assertEquals(true, res.getData().get("found"));
        UserProfile cust = (UserProfile) res.getData().get("Customer");
        assertEquals("RAJU", cust.getName());
        assertEquals(1L, cust.getUserId());
        authServer.verify();
    }

    @Test
    void upsertAndLookupCustomer_persistsAndReturnsOptionalCustomerAddress() {
        UserProfile existing = new UserProfile();
        existing.setUserProfileId(12L);
        existing.setUserId(55L);
        existing.setName("Sita Devi");
        existing.setPhoneNo("7079527220");

        UserAddress existingAddr = new UserAddress();
        existingAddr.setAddressId(4L);
        existingAddr.setUserId(55L);
        existingAddr.setAddress("Old Colony, Patna");

        when(profileRepository.findByUserId(55L)).thenReturn(Optional.of(existing));
        when(profileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(addressRepository.findByUserId(55L)).thenReturn(List.of(existingAddr));
        when(addressRepository.save(any(UserAddress.class))).thenAnswer(inv -> inv.getArgument(0));

        AddUserRequest req = new AddUserRequest();
        req.setUserId(55L);
        req.setName("Sita Devi");
        req.setPhoneNo("7079527220");
        req.setAddress("Main Bazaar, Saran, Bihar");
        req.setAddressType("Home");

        MainUserProfileResponse savedRes = profileService.createUserProfile(req);
        assertEquals("SVD-USR-PF-DTL", savedRes.getMetaData().get("SUCC-CODE"));
        UserAddress savedAddr = (UserAddress) savedRes.getData().get("Address");
        assertNotNull(savedAddr);
        assertEquals("Main Bazaar, Saran, Bihar", savedAddr.getAddress());

        when(profileRepository.findByPhoneNoOrderByUserProfileIdDesc("7079527220"))
            .thenReturn(List.of(existing));

        MainUserProfileResponse lookupRes = profileService.getCustomerByPhone("7079527220");
        assertEquals("CUST-FOUND", lookupRes.getMetaData().get("SUCC-CODE"));
        assertEquals("Main Bazaar, Saran, Bihar", lookupRes.getData().get("address"));
    }

    @Test
    void removeRoleFromUserId_deletesMatchingRoleAndReturnsRemaining() throws Exception {
        UserRole adminRole = new UserRole();
        adminRole.setUserRoleId(1L);
        adminRole.setUserId(24L);
        adminRole.setRole("ADMIN");

        UserRole cashierRole = new UserRole();
        cashierRole.setUserRoleId(2L);
        cashierRole.setUserId(24L);
        cashierRole.setRole("CASHIER");

        when(userRoleRepo.findByUserId(24L)).thenReturn(List.of(adminRole, cashierRole));
        when(userRoleRepo.findRolesByUserId(24L)).thenReturn(List.of("CASHIER"));

        mockMvc.perform(delete("/user/userProfile/role/24/ADMIN"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.metaData['SUCC-CODE']").value("ROLE-REMOVED"))
            .andExpect(jsonPath("$.data.roles[0]").value("CASHIER"));

        verify(userRoleRepo).deleteAll(List.of(adminRole));
    }
}
