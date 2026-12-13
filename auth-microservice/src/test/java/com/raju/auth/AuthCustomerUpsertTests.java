package com.raju.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.raju.auth.dto.AddUserRequest;
import com.raju.auth.dto.MainAuthResponse;
import com.raju.auth.entity.User;
import com.raju.auth.repository.UserRepository;
import com.raju.auth.service.AuthService;
import com.raju.auth.utility.UtilityToken;

@ExtendWith(MockitoExtension.class)
class AuthCustomerUpsertTests {

    @Mock private UserRepository userRepository;
    @Mock private UtilityToken utilityToken;

    private MockRestServiceServer userServer;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://user-service");
        userServer = MockRestServiceServer.bindTo(builder).build();
        authService = new AuthService(userRepository, utilityToken, builder.build());
    }

    @Test
    void addUserFromBillingCounter_updatesExistingCustomerWhenEdited() throws Exception {
        User existing = new User();
        existing.setId(24L);
        existing.setName("Old Customer");
        existing.setPhoneNo("7079527220");

        when(userRepository.findById(24L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userServer.expect(requestTo("http://user-service/internal/userProfile"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"metaData\":{\"SUCC-CODE\":\"SVD-USR-PF-DTL\"}}", MediaType.APPLICATION_JSON));

        AddUserRequest req = new AddUserRequest();
        req.setUserId(24L);
        req.setName("Updated Customer");
        req.setPhoneNo("7079527221");
        req.setCreatedBy("cashier@shop.com");

        MainAuthResponse res = authService.addUserFromBillingCounter(req);
        assertEquals("SUCCESS-USR-DTL", res.getMetaData().get("SUCC-CODE"));
        assertEquals("Updated Customer", existing.getName());
        assertEquals("7079527221", existing.getPhoneNo());
        assertEquals("Updated Customer", res.getData().get("name"));
        assertEquals("7079527221", res.getData().get("phone"));
        userServer.verify();
    }

    @Test
    void addUserFromBillingCounter_createsNewCustomerAndSyncsProfile() throws Exception {
        when(userRepository.findByPhoneNo("7079527220")).thenReturn(List.of());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(99L);
            return u;
        });

        userServer.expect(requestTo("http://user-service/internal/userProfile"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"metaData\":{\"SUCC-CODE\":\"SVD-USR-PF-DTL\"}}", MediaType.APPLICATION_JSON));

        AddUserRequest req = new AddUserRequest();
        req.setName("Fresh Buyer");
        req.setPhoneNo("7079527220");
        req.setCreatedBy("cashier@shop.com");

        MainAuthResponse res = authService.addUserFromBillingCounter(req);
        assertEquals("SUCCESS-USR-DTL", res.getMetaData().get("SUCC-CODE"));
        assertEquals(99L, res.getData().get("UserId"));
        userServer.verify();
    }

    @Test
    void findUserByPhone_returnsExactOrNormalizedMatch() {
        User user = new User();
        user.setId(1L);
        user.setName("RAJU");
        user.setPhoneNo("7079527220");

        when(userRepository.findByPhoneNo("7079527220")).thenReturn(List.of(user));
        when(userRepository.findByPhoneNo("8888888888")).thenReturn(List.of());
        when(userRepository.findLatestByNormalizedPhone("8888888888")).thenReturn(Optional.empty());

        MainAuthResponse found = authService.findUserByPhone("+91 70795-27220");
        assertEquals("USER-FOUND", found.getMetaData().get("SUCC-CODE"));
        assertEquals(true, found.getData().get("found"));
        assertEquals("RAJU", found.getData().get("name"));

        MainAuthResponse missing = authService.findUserByPhone("8888888888");
        assertEquals("USER-NOT-FOUND", missing.getMetaData().get("SUCC-CODE"));
        assertEquals(false, missing.getData().get("found"));
    }

    @Test
    void addUserFromBillingCounter_rejectsDuplicateEmailAndNormalizesPhone() throws Exception {
        User other = new User();
        other.setId(50L);
        other.setName("Existing Staff");
        other.setEmail("dup@shop.com");
        other.setPhoneNo("9999900000");

        when(userRepository.findByPhoneNo("9876543210")).thenReturn(List.of());
        when(userRepository.findLatestByNormalizedPhone("9876543210")).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("dup@shop.com")).thenReturn(List.of(other));

        AddUserRequest req = new AddUserRequest();
        req.setName("New Buyer");
        req.setPhoneNo("+91 9876543210");
        req.setEmail("DUP@shop.com");

        MainAuthResponse res = authService.addUserFromBillingCounter(req);
        assertEquals("DUP-USR-EMAIL", res.getMetaData().get("ERR-CODE"));
    }

    @Test
    void addUser_enforcesEmailUniqueness() {
        User existing = new User();
        existing.setId(10L);
        existing.setEmail("admin@shop.com");

        when(userRepository.findByEmailIgnoreCase("admin@shop.com")).thenReturn(List.of(existing));

        AddUserRequest req = new AddUserRequest();
        req.setName("Duplicate Admin");
        req.setEmail("ADMIN@shop.com");
        req.setPassword("pass1234");

        MainAuthResponse res = authService.addUser(req);
        assertEquals("DUP-USR-EMAIL", res.getMetaData().get("ERR-CODE"));
    }
}
