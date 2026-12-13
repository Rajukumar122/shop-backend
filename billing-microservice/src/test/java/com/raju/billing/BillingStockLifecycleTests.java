package com.raju.billing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import com.raju.billing.config.ShopProperties;
import com.raju.billing.controller.BillingController;
import com.raju.billing.dto.OrderHeaderDTO;
import com.raju.billing.dto.AddUserRequest;
import com.raju.billing.dto.CancelOrderRequest;
import com.raju.billing.dto.CartItemRequest;
import com.raju.billing.dto.CreatCartRequest;
import com.raju.billing.dto.CreateOrderRequest;
import com.raju.billing.dto.MainBillingResponse;
import com.raju.billing.dto.ReturnOrderRequest;
import com.raju.billing.entity.CartItem;
import com.raju.billing.entity.Order;
import com.raju.billing.entity.OrderReturn;
import com.raju.billing.entity.OrderReturnItem;
import com.raju.billing.entity.OrderStatus;
import com.raju.billing.exception.BillingExceptionHandler;
import com.raju.billing.exception.InsufficientStockException;
import com.raju.billing.repository.CartItemRepository;
import com.raju.billing.repository.CartRepository;
import com.raju.billing.repository.OrderRepository;
import com.raju.billing.repository.OrderReturnItemRepository;
import com.raju.billing.repository.OrderReturnRepository;
import com.raju.billing.service.BillingService;
import com.raju.billing.utility.TokenFilter;

@ExtendWith(MockitoExtension.class)
class BillingStockLifecycleTests {

    @Mock private CartRepository cartRepo;
    @Mock private CartItemRepository cartItemRepo;
    @Mock private OrderRepository orderRepo;
    @Mock private OrderReturnRepository orderReturnRepo;
    @Mock private OrderReturnItemRepository orderReturnItemRepo;

    private MockRestServiceServer productServer;
    private MockRestServiceServer authServer;
    private BillingService billingService;

    @BeforeEach
    void setUp() {
        RestClient.Builder productBuilder = RestClient.builder().baseUrl("http://product-service");
        productServer = MockRestServiceServer.bindTo(productBuilder).build();

        RestClient.Builder authBuilder = RestClient.builder().baseUrl("http://auth-service");
        authServer = MockRestServiceServer.bindTo(authBuilder).build();

        billingService = new BillingService(
            cartRepo, cartItemRepo, orderRepo, orderReturnRepo, orderReturnItemRepo,
            productBuilder.build(), authBuilder.build(), "test-internal-secret"
        );
    }

    private MockHttpServletRequest cashierRequest() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("userId", "7");
        req.setAttribute("userEmail", "cashier@shop.com");
        req.setAttribute("roles", "CASHIER");
        return req;
    }

    private CartItem cartItem(Long cartId, String sku, long qty, String price) {
        CartItem ci = new CartItem();
        ci.setCartId(cartId);
        ci.setItemsku(sku);
        ci.setQuantity(qty);
        ci.setSellingPrice(new BigDecimal(price));
        ci.setActualPrice(new BigDecimal(price));
        return ci;
    }

    private CreateOrderRequest buildOrderRequest(Long cartId, String idempotencyKey) {
        AddUserRequest u = new AddUserRequest();
        u.setName("Asha");
        u.setPhoneNo("9876543210");
        CreateOrderRequest req = new CreateOrderRequest();
        req.setUser(u);
        req.setCartId(cartId);
        req.setPaymentMode("Cash");
        req.setCash(new BigDecimal("900"));
        req.setOnline(BigDecimal.ZERO);
        req.setIdempotencyKey(idempotencyKey);
        return req;
    }

    @Test
    void createCart_throwsInsufficientStockWhenProductVerificationRejects() {
        productServer.expect(requestTo("http://product-service/internal/cartVerification"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Internal-Secret", "test-internal-secret"))
            .andRespond(withSuccess(
                "{\"metaData\":{\"ERR-CODE\":\"INSUFFICIENT-STOCK\",\"MESSAGE\":\"Insufficient stock for SKU-1: available 0, requested 2\"}}",
                MediaType.APPLICATION_JSON
            ));

        CartItemRequest item = new CartItemRequest();
        item.setSku("SKU-1");
        item.setQuantity(2L);
        item.setPrice(new BigDecimal("450"));
        CreatCartRequest req = new CreatCartRequest();
        req.setItemList(List.of(item));
        req.setIdempotencyKey("CART-1");

        InsufficientStockException ex = assertThrows(
            InsufficientStockException.class,
            () -> billingService.createCart(req)
        );
        assertTrue(ex.getMessage().contains("SKU-1"));
        productServer.verify();
    }

    @Test
    void createOrder_deductsInventoryAndRespectsIdempotency() {
        when(orderRepo.findByIdempotencyKey("ORD-KEY-1")).thenReturn(Optional.empty());
        when(cartItemRepo.findByCartId(55L)).thenReturn(List.of(cartItem(55L, "SKU-1", 2L, "450")));

        authServer.expect(requestTo("http://auth-service/internal/user/profile"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Internal-Secret", "test-internal-secret"))
            .andRespond(withSuccess(
                "{\"data\":{\"UserId\":12},\"metaData\":{\"SUCC-CODE\":\"OK\"}}",
                MediaType.APPLICATION_JSON
            ));

        when(orderRepo.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getOrderId() == null) o.setOrderId(901L);
            return o;
        });

        productServer.expect(requestTo("http://product-service/internal/stock/deduct"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Internal-Secret", "test-internal-secret"))
            .andRespond(withSuccess(
                "{\"metaData\":{\"SUCC-CODE\":\"STOCK-DEDUCTED\"},\"data\":{\"orderId\":901}}",
                MediaType.APPLICATION_JSON
            ));

        MainBillingResponse resp = billingService.createOrder(buildOrderRequest(55L, "ORD-KEY-1"), cashierRequest());
        assertEquals("SVD-ORD-DTL", resp.getMetaData().get("SUCC-CODE"));
        Order saved = (Order) resp.getData().get("ORDER");
        assertEquals(OrderStatus.CONFIRMED.name(), saved.getStatus());
        assertEquals(Boolean.TRUE, saved.getStockDeducted());

        authServer.verify();
        productServer.verify();

        // Duplicate submission with same idempotencyKey returns DUP-CRT-UPD without calling product/auth again
        when(orderRepo.findByIdempotencyKey("ORD-KEY-1")).thenReturn(Optional.of(saved));
        MainBillingResponse dup = billingService.createOrder(buildOrderRequest(55L, "ORD-KEY-1"), cashierRequest());
        assertEquals("DUP-CRT-UPD", dup.getMetaData().get("ERR-CODE"));
    }

    @Test
    void createOrder_throwsInsufficientStockWhenProductReturns409() {
        when(orderRepo.findByIdempotencyKey("ORD-SHORT")).thenReturn(Optional.empty());
        when(cartItemRepo.findByCartId(56L)).thenReturn(List.of(cartItem(56L, "SKU-1", 5L, "450")));

        authServer.expect(requestTo("http://auth-service/internal/user/profile"))
            .andRespond(withSuccess("{\"data\":{\"UserId\":12},\"metaData\":{\"SUCC-CODE\":\"OK\"}}", MediaType.APPLICATION_JSON));

        when(orderRepo.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getOrderId() == null) o.setOrderId(902L);
            return o;
        });

        productServer.expect(requestTo("http://product-service/internal/stock/deduct"))
            .andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"metaData\":{\"ERR-CODE\":\"INSUFFICIENT-STOCK\",\"MESSAGE\":\"Insufficient stock for: SKU-1 (available: 1, requested: 5)\"}}"));

        assertThrows(InsufficientStockException.class,
            () -> billingService.createOrder(buildOrderRequest(56L, "ORD-SHORT"), cashierRequest()));
        // Only saved once before deduct failed; never saved with stockDeducted=true
        verify(orderRepo, times(1)).save(argThat(o -> !Boolean.TRUE.equals(o.getStockDeducted())));
    }

    @Test
    void cancelOrder_restoresStockAndPreventsDoubleCancel() {
        Order order = new Order();
        order.setOrderId(901L);
        order.setCartId(55L);
        order.setStatus(OrderStatus.CONFIRMED.name());
        order.setStockDeducted(true);

        when(orderRepo.findByIdForUpdate(901L)).thenReturn(Optional.of(order));
        when(cartItemRepo.findByCartId(55L)).thenReturn(List.of(cartItem(55L, "SKU-1", 2L, "450")));
        when(orderRepo.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        productServer.expect(requestTo("http://product-service/internal/stock/restore"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("X-Internal-Secret", "test-internal-secret"))
            .andRespond(withSuccess("{\"metaData\":{\"SUCC-CODE\":\"STOCK-RESTORED\"}}", MediaType.APPLICATION_JSON));

        CancelOrderRequest req = new CancelOrderRequest();
        req.setReason("Customer changed mind");
        req.setIdempotencyKey("CANCEL-901");

        MainBillingResponse resp = billingService.cancelOrder(901L, req, cashierRequest());
        assertEquals("ORD-CANCELLED", resp.getMetaData().get("SUCC-CODE"));
        assertEquals(OrderStatus.CANCELLED.name(), order.getStatus());
        productServer.verify();

        // Double cancel rejected
        assertThrows(IllegalStateException.class,
            () -> billingService.cancelOrder(901L, req, cashierRequest()));
    }

    @Test
    void returnOrderItems_tracksPartialFullOverReturnAndIdempotency() {
        Order order = new Order();
        order.setOrderId(905L);
        order.setCartId(60L);
        order.setStatus(OrderStatus.CONFIRMED.name());

        when(orderRepo.findByIdForUpdate(905L)).thenReturn(Optional.of(order));
        when(cartItemRepo.findByCartId(60L)).thenReturn(List.of(cartItem(60L, "SKU-RET", 2L, "500")));
        when(orderReturnRepo.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(orderReturnItemRepo.findByOrderId(905L)).thenReturn(List.of());
        when(orderReturnRepo.save(any(OrderReturn.class))).thenAnswer(inv -> {
            OrderReturn r = inv.getArgument(0);
            r.setReturnId(77L);
            return r;
        });
        when(orderReturnItemRepo.save(any(OrderReturnItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepo.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        productServer.expect(requestTo("http://product-service/internal/stock/restore"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"metaData\":{\"SUCC-CODE\":\"STOCK-RESTORED\"}}", MediaType.APPLICATION_JSON));

        ReturnOrderRequest.ReturnItemLine line1 = new ReturnOrderRequest.ReturnItemLine();
        line1.setSku("SKU-RET");
        line1.setQuantity(1);
        line1.setRestockable(true);

        ReturnOrderRequest req1 = new ReturnOrderRequest();
        req1.setIdempotencyKey("RET-1");
        req1.setReason("Size issue");
        req1.setItems(List.of(line1));

        MainBillingResponse r1 = billingService.returnOrderItems(905L, req1, cashierRequest());
        assertEquals("ORD-RETURNED", r1.getMetaData().get("SUCC-CODE"));
        assertEquals(OrderStatus.PARTIAL_RETURN.name(), order.getStatus());

        // Over-return rejected (already returned 1 of 2; asking for 2 more)
        OrderReturnItem prior = new OrderReturnItem();
        prior.setSku("SKU-RET");
        prior.setQuantity(1);
        when(orderReturnItemRepo.findByOrderId(905L)).thenReturn(List.of(prior));

        ReturnOrderRequest.ReturnItemLine overLine = new ReturnOrderRequest.ReturnItemLine();
        overLine.setSku("SKU-RET");
        overLine.setQuantity(2);
        overLine.setRestockable(true);
        ReturnOrderRequest overReq = new ReturnOrderRequest();
        overReq.setIdempotencyKey("RET-OVER");
        overReq.setReason("Too many");
        overReq.setItems(List.of(overLine));

        assertThrows(IllegalArgumentException.class,
            () -> billingService.returnOrderItems(905L, overReq, cashierRequest()));

        // Remaining 1 damaged transitions order to RETURNED
        productServer.reset();
        productServer.expect(requestTo("http://product-service/internal/stock/restore"))
            .andRespond(withSuccess("{\"metaData\":{\"SUCC-CODE\":\"STOCK-RESTORED\"}}", MediaType.APPLICATION_JSON));

        ReturnOrderRequest.ReturnItemLine line2 = new ReturnOrderRequest.ReturnItemLine();
        line2.setSku("SKU-RET");
        line2.setQuantity(1);
        line2.setRestockable(false);
        ReturnOrderRequest req2 = new ReturnOrderRequest();
        req2.setIdempotencyKey("RET-2");
        req2.setReason("Damaged sleeve");
        req2.setItems(List.of(line2));

        billingService.returnOrderItems(905L, req2, cashierRequest());
        assertEquals(OrderStatus.RETURNED.name(), order.getStatus());
    }

    @Test
    void billingControllerAndTokenFilter_enforceRolesAndSecrets() throws Exception {
        BillingService mockSvc = mock(BillingService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new BillingController(mockSvc))
            .setControllerAdvice(new BillingExceptionHandler())
            .build();

        // CUSTOMER forbidden from cancel/return
        mvc.perform(post("/billing/order/10/cancel").requestAttr("roles", "CUSTOMER"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/billing/order/10/return")
                .requestAttr("roles", "CUSTOMER")
                .contentType("application/json")
                .content("{\"reason\":\"bad\",\"items\":[{\"sku\":\"SKU-1\",\"quantity\":1}]}"))
            .andExpect(status().isForbidden());

        // ADMIN allowed on cancel
        MainBillingResponse ok = new MainBillingResponse();
        ok.setMetaData(Map.of("SUCC-CODE", "ORD-CANCELLED"));
        when(mockSvc.cancelOrder(eq(10L), any(), any())).thenReturn(ok);
        mvc.perform(post("/billing/order/10/cancel").requestAttr("roles", "ADMIN"))
            .andExpect(status().isOk());

        // TokenFilter blocks forged direct call without X-Gateway-Auth
        TokenFilter filter = new TokenFilter();
        ReflectionTestUtils.setField(filter, "gatewaySecret", "gw-sec");
        ReflectionTestUtils.setField(filter, "internalSecret", "int-sec");

        MockHttpServletRequest badReq = new MockHttpServletRequest("POST", "/billing/order");
        MockHttpServletResponse badResp = new MockHttpServletResponse();
        filter.doFilter(badReq, badResp, new MockFilterChain());
        assertEquals(401, badResp.getStatus());

        // /billing/sales/today enforces roles and uses only trusted identity attributes
        MainBillingResponse salesResp = new MainBillingResponse();
        salesResp.setMetaData(Map.of("SUCC-CODE", "TODAY-SALES-FOUND"));
        when(mockSvc.getTodaySalesSummary("usera@shop.com", "usera@shop.com")).thenReturn(salesResp);

        mvc.perform(get("/billing/sales/today").requestAttr("roles", "CUSTOMER")
                .requestAttr("userEmail", "usera@shop.com").requestAttr("userId", "usera@shop.com"))
            .andExpect(status().isForbidden());

        // Even if caller passes ?userId=userb@shop.com, controller passes trusted request attributes only
        mvc.perform(get("/billing/sales/today?userId=userb@shop.com&email=userb@shop.com")
                .requestAttr("roles", "CASHIER")
                .requestAttr("userEmail", "usera@shop.com")
                .requestAttr("userId", "usera@shop.com"))
            .andExpect(status().isOk());
        verify(mockSvc).getTodaySalesSummary("usera@shop.com", "usera@shop.com");
    }

    @Test
    void getTodaySalesSummary_isolatesUsersAndUsesIstBoundariesAndSumsCashOnline() {
        // 2026-12-05T18:30:00Z is 2026-12-06 00:00:00 IST
        Clock istClock = Clock.fixed(Instant.parse("2026-12-05T18:30:00Z"), ZoneId.of("Asia/Kolkata"));
        LocalDateTime expectedStart = LocalDateTime.of(2026, 12, 6, 0, 0);
        LocalDateTime expectedEnd = LocalDateTime.of(2026, 12, 7, 0, 0);

        // User A: Cash + Online + Mixed orders -> total equals cash + online
        Object[] userARow = new Object[] { new BigDecimal("1200.50"), new BigDecimal("800.25"), new BigDecimal("2000.75"), 4L };
        when(orderRepo.fetchTodaySalesSummary(expectedStart, expectedEnd, "usera@shop.com", "usera@shop.com"))
            .thenReturn(Collections.singletonList(userARow));

        // User B: separate orders -> User A never sees User B's totals
        Object[] userBRow = new Object[] { new BigDecimal("500.00"), new BigDecimal("0.00"), new BigDecimal("500.00"), 1L };
        when(orderRepo.fetchTodaySalesSummary(expectedStart, expectedEnd, "userb@shop.com", "userb@shop.com"))
            .thenReturn(Collections.singletonList(userBRow));

        MainBillingResponse resA = billingService.getTodaySalesSummary("UserA@shop.com", "usera@shop.com", istClock);
        assertEquals("TODAY-SALES-FOUND", resA.getMetaData().get("SUCC-CODE"));
        assertEquals(new BigDecimal("1200.50"), resA.getData().get("todayCashSales"));
        assertEquals(new BigDecimal("800.25"), resA.getData().get("todayOnlineSales"));
        assertEquals(new BigDecimal("2000.75"), resA.getData().get("todayTotalSales"));
        assertEquals(4L, resA.getData().get("todayOrderCount"));
        assertEquals("Asia/Kolkata", resA.getData().get("timezone"));

        MainBillingResponse resB = billingService.getTodaySalesSummary("userb@shop.com", "userb@shop.com", istClock);
        assertEquals(new BigDecimal("500.00"), resB.getData().get("todayCashSales"));
        assertEquals(new BigDecimal("0.00"), resB.getData().get("todayOnlineSales"));
        assertEquals(new BigDecimal("500.00"), resB.getData().get("todayTotalSales"));
        assertEquals(1L, resB.getData().get("todayOrderCount"));

        // Missing authenticated identity rejected (ForbiddenException)
        assertThrows(
            com.raju.billing.exception.ForbiddenException.class,
            () -> billingService.getTodaySalesSummary(null, "  ", istClock)
        );

        // Empty / zero orders case
        when(orderRepo.fetchTodaySalesSummary(expectedStart, expectedEnd, "newuser@shop.com", "newuser@shop.com"))
            .thenReturn(Collections.emptyList());
        MainBillingResponse emptyRes = billingService.getTodaySalesSummary("newuser@shop.com", "newuser@shop.com", istClock);
        assertEquals(BigDecimal.ZERO, emptyRes.getData().get("todayCashSales"));
        assertEquals(BigDecimal.ZERO, emptyRes.getData().get("todayOnlineSales"));
        assertEquals(BigDecimal.ZERO, emptyRes.getData().get("todayTotalSales"));
        assertEquals(0L, emptyRes.getData().get("todayOrderCount"));
    }

    @Test
    void printBillingItemDetails_includesShopPropertiesCustomerAddressAndBilledBy() throws Exception {
        ShopProperties props = new ShopProperties();
        props.setName("MaithilArt Retail");
        props.setGstin("10ABCDE1234F1Z5");
        props.setGstRatePercent(new BigDecimal("5.0"));
        props.setAddress("Station Road, Saran, Bihar");
        props.setTerms("7-day exchange|Original tag required");
        billingService.setShopProperties(props);

        OrderHeaderDTO headerDto = new OrderHeaderDTO(
            "Asha Kumari",
            "9876543210",
            LocalDateTime.of(2026, 12, 6, 11, 30),
            new BigDecimal("500.00"),
            new BigDecimal("500.00"),
            "M",
            105L,
            42L,
            "CONFIRMED"
        );
        when(orderRepo.printBillingItemDetails(105L)).thenReturn(Collections.emptyList());
        when(orderRepo.fetchOrderHeader(105L)).thenReturn(headerDto);
        when(orderRepo.findCustomerAddressByOrderId(105L)).thenReturn("Ward 4, Chapra, Bihar");
        when(orderRepo.findCreatedByOrderId(105L)).thenReturn("cashier@maithilart.in");

        MainBillingResponse res = billingService.printBillingItemDetails(105L);
        assertEquals("ORDER-FOUND", res.getMetaData().get("SUCC-CODE"));
        OrderHeaderDTO outHeader = (OrderHeaderDTO) res.getData().get("OrderHeader");
        assertEquals("Ward 4, Chapra, Bihar", outHeader.getCustomerAddress());
        assertEquals("cashier@maithilart.in", outHeader.getBilledBy());

        @SuppressWarnings("unchecked")
        Map<String, Object> shopProfile = (Map<String, Object>) res.getData().get("ShopProfile");
        assertNotNull(shopProfile);
        assertEquals("MaithilArt Retail", shopProfile.get("name"));
        assertEquals("10ABCDE1234F1Z5", shopProfile.get("gstin"));
        assertEquals(new BigDecimal("5.0"), shopProfile.get("gstRatePercent"));

        BillingService mockSvc = mock(BillingService.class);
        MainBillingResponse shopResp = new MainBillingResponse();
        shopResp.setData(Map.of("ShopProfile", shopProfile));
        when(mockSvc.getShopProfile()).thenReturn(shopResp);

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new BillingController(mockSvc)).build();
        mvc.perform(get("/billing/shop-profile"))
            .andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                .jsonPath("$.data.ShopProfile.gstin").value("10ABCDE1234F1Z5"));
    }

    @Test
    void getTodaySalesSummary_adminGetsAllStoreSalesWhileCashierGetsOwnAccount() throws Exception {
        Clock istClock = Clock.fixed(Instant.parse("2026-12-06T06:00:00Z"), ZoneId.of("Asia/Kolkata"));
        LocalDateTime expectedStart = LocalDateTime.of(2026, 12, 6, 0, 0);
        LocalDateTime expectedEnd = LocalDateTime.of(2026, 12, 7, 0, 0);

        Object[] adminRow = new Object[] { new BigDecimal("1500.00"), new BigDecimal("2500.00"), new BigDecimal("4000.00"), 6L };
        when(orderRepo.fetchAllTodaySalesSummary(expectedStart, expectedEnd)).thenReturn(Collections.singletonList(adminRow));

        MainBillingResponse adminRes = billingService.getTodaySalesSummary("admin@shop.com", "1", true, istClock);
        assertEquals("ALL_STORE", adminRes.getData().get("scope"));
        assertEquals(new BigDecimal("4000.00"), adminRes.getData().get("todayTotalSales"));
        assertEquals(6L, adminRes.getData().get("todayOrderCount"));
        verify(orderRepo).fetchAllTodaySalesSummary(expectedStart, expectedEnd);

        Object[] cashierRow = new Object[] { new BigDecimal("300.00"), new BigDecimal("200.00"), new BigDecimal("500.00"), 1L };
        when(orderRepo.fetchTodaySalesSummary(expectedStart, expectedEnd, "cashier@shop.com", "2"))
            .thenReturn(Collections.singletonList(cashierRow));

        MainBillingResponse cashierRes = billingService.getTodaySalesSummary("cashier@shop.com", "2", false, istClock);
        assertEquals("CASHIER_ACCOUNT", cashierRes.getData().get("scope"));
        assertEquals(new BigDecimal("500.00"), cashierRes.getData().get("todayTotalSales"));
        assertEquals(1L, cashierRes.getData().get("todayOrderCount"));

        // Controller routes ADMIN role to isAdmin=true and CASHIER-only to personal summary
        BillingService mockSvc = mock(BillingService.class);
        when(mockSvc.getTodaySalesSummary("admin@shop.com", "1", true)).thenReturn(adminRes);
        when(mockSvc.getTodaySalesSummary("cashier@shop.com", "2")).thenReturn(cashierRes);

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new BillingController(mockSvc)).build();
        mvc.perform(get("/billing/sales/today")
                .requestAttr("roles", "ADMIN")
                .requestAttr("userEmail", "admin@shop.com")
                .requestAttr("userId", "1"))
            .andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                .jsonPath("$.data.scope").value("ALL_STORE"));

        mvc.perform(get("/billing/sales/today")
                .requestAttr("roles", "CASHIER")
                .requestAttr("userEmail", "cashier@shop.com")
                .requestAttr("userId", "2"))
            .andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                .jsonPath("$.data.scope").value("CASHIER_ACCOUNT"));
    }
}
