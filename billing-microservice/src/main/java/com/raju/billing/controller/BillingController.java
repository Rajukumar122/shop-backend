package com.raju.billing.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raju.billing.dto.CancelOrderRequest;
import com.raju.billing.dto.CreatCartRequest;
import com.raju.billing.dto.CreateOrderRequest;
import com.raju.billing.dto.MainBillingResponse;
import com.raju.billing.dto.ReturnOrderRequest;
import com.raju.billing.service.BillingService;
import com.raju.billing.utility.RoleAuthHelper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RequestMapping("/billing")
@RestController
public class BillingController {

    private static final Logger log = LoggerFactory.getLogger(BillingController.class);

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/sku/{itemSku}")
    public ResponseEntity<MainBillingResponse> findValuesByItemSku(@PathVariable("itemSku") String itemSku) throws Exception {
        log.info("➡️ Received request to find values by itemSku: {}", itemSku);
        MainBillingResponse response = billingService.findValuesByItemSku(itemSku);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/cart")
    public ResponseEntity<MainBillingResponse> createCart(@RequestBody CreatCartRequest req) throws Exception {
        log.info("➡️ Received request to create/update cart: {}", req);
        MainBillingResponse response = billingService.createCart(req);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/order")
    public ResponseEntity<MainBillingResponse> createOrder(@RequestBody CreateOrderRequest req, HttpServletRequest request) throws Exception {
        log.info("➡️ Received request to create order: {}", req);
        MainBillingResponse response = billingService.createOrder(req, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/order/{orderId}/cancel")
    public ResponseEntity<MainBillingResponse> cancelOrder(
        @PathVariable("orderId") Long orderId,
        @Valid @RequestBody(required = false) CancelOrderRequest req,
        HttpServletRequest request
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        log.info("➡️ Received request to cancel order: {}", orderId);
        return ResponseEntity.ok(billingService.cancelOrder(orderId, req, request));
    }

    @PostMapping("/order/{orderId}/return")
    public ResponseEntity<MainBillingResponse> returnOrderItems(
        @PathVariable("orderId") Long orderId,
        @Valid @RequestBody ReturnOrderRequest req,
        HttpServletRequest request
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        log.info("➡️ Received request to return items for order: {}", orderId);
        return ResponseEntity.ok(billingService.returnOrderItems(orderId, req, request));
    }

    @GetMapping("/print/{orderId}")
    public ResponseEntity<MainBillingResponse> printBillingItemDetails(@PathVariable("orderId") Long orderId) throws Exception {
        log.info("➡️ Received request to print order: {}", orderId);
        MainBillingResponse response = billingService.printBillingItemDetails(orderId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/shop-profile")
    public ResponseEntity<MainBillingResponse> getShopProfile() {
        return ResponseEntity.ok(billingService.getShopProfile());
    }

	@GetMapping("/history")
	public ResponseEntity<MainBillingResponse> showMyBilling(HttpServletRequest request) throws Exception {
		String userEmail = (String) request.getAttribute("userEmail");
		String userId = (String) request.getAttribute("userId");
		log.info("➡️ Received request to fetch billing history for userEmail={}, userId={}", userEmail, userId);
		MainBillingResponse response = billingService.showMyBilling(userEmail, userId);
		return ResponseEntity.ok(response);
	}

	@GetMapping("/sales/today")
	public ResponseEntity<MainBillingResponse> getTodaySalesSummary(HttpServletRequest request) {
		RoleAuthHelper.requireAdminOrCashier(request);
		String userEmail = (String) request.getAttribute("userEmail");
		String userId = (String) request.getAttribute("userId");
		boolean isAdmin = RoleAuthHelper.hasRole(request, "ADMIN");
		log.info("➡️ Received request to fetch today's sales summary for userEmail={}, userId={}, isAdmin={}", userEmail, userId, isAdmin);
		if (isAdmin) {
			return ResponseEntity.ok(billingService.getTodaySalesSummary(userEmail, userId, true));
		}
		return ResponseEntity.ok(billingService.getTodaySalesSummary(userEmail, userId));
	}
}
