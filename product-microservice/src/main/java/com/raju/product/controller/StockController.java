package com.raju.product.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raju.product.dto.MainProductResponse;
import com.raju.product.dto.StockAdjustRequest;
import com.raju.product.dto.StockDeductRequest;
import com.raju.product.dto.StockReceiveRequest;
import com.raju.product.dto.StockRestoreRequest;
import com.raju.product.dto.UpdateThresholdRequest;
import com.raju.product.service.StockService;
import com.raju.product.utility.RoleAuthHelper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/product")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/stock/summary")
    public ResponseEntity<MainProductResponse> getSummary(HttpServletRequest request) {
        RoleAuthHelper.requireAdminOrCashier(request);
        return ResponseEntity.ok(stockService.getSummary());
    }

    @GetMapping("/stock/filters")
    public ResponseEntity<MainProductResponse> getFilters(HttpServletRequest request) {
        RoleAuthHelper.requireAdminOrCashier(request);
        return ResponseEntity.ok(stockService.getFilterOptions());
    }

    @GetMapping("/stock")
    public ResponseEntity<MainProductResponse> getInventory(
        HttpServletRequest request,
        @RequestParam(name = "q", required = false) String query,
        @RequestParam(name = "categoryId", required = false) Long categoryId,
        @RequestParam(name = "color", required = false) String color,
        @RequestParam(name = "size", required = false) String size,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "sizePerPage", defaultValue = "20") int sizePerPage,
        @RequestParam(name = "sortBy", defaultValue = "sku") String sortBy,
        @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        return ResponseEntity.ok(
            stockService.searchInventory(query, categoryId, color, size, status, page, sizePerPage, sortBy, sortDir)
        );
    }

    @GetMapping("/stock/low-stock")
    public ResponseEntity<MainProductResponse> getLowStock(
        HttpServletRequest request,
        @RequestParam(name = "q", required = false) String query,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "sizePerPage", defaultValue = "20") int sizePerPage
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        return ResponseEntity.ok(stockService.getLowStockItems(query, page, sizePerPage));
    }

    @GetMapping("/stock/movements")
    public ResponseEntity<MainProductResponse> getMovements(
        HttpServletRequest request,
        @RequestParam(name = "sku", required = false) String sku,
        @RequestParam(name = "movementType", required = false) String movementType,
        @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "sizePerPage", defaultValue = "20") int sizePerPage
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        return ResponseEntity.ok(stockService.getMovements(sku, movementType, fromDate, toDate, page, sizePerPage));
    }

    @GetMapping("/stock/{sku}")
    public ResponseEntity<MainProductResponse> getSkuDetail(
        HttpServletRequest request,
        @PathVariable("sku") String sku
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        return ResponseEntity.ok(stockService.getSkuDetail(sku));
    }

    @PostMapping("/stock/receive")
    public ResponseEntity<MainProductResponse> receiveStock(
        HttpServletRequest request,
        @Valid @RequestBody StockReceiveRequest req
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        String actor = RoleAuthHelper.resolveActor(request);
        return ResponseEntity.ok(stockService.receiveStock(req, actor));
    }

    @PostMapping("/stock/adjust")
    public ResponseEntity<MainProductResponse> adjustStock(
        HttpServletRequest request,
        @Valid @RequestBody StockAdjustRequest req
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        String actor = RoleAuthHelper.resolveActor(request);
        return ResponseEntity.ok(stockService.adjustStock(req, actor));
    }

    @PatchMapping("/stock/{sku}/threshold")
    public ResponseEntity<MainProductResponse> updateThreshold(
        HttpServletRequest request,
        @PathVariable("sku") String sku,
        @Valid @RequestBody UpdateThresholdRequest req
    ) {
        RoleAuthHelper.requireAdminOrCashier(request);
        String actor = RoleAuthHelper.resolveActor(request);
        return ResponseEntity.ok(stockService.updateThreshold(sku, req, actor));
    }

    @PostMapping("/internal/stock/deduct")
    public ResponseEntity<MainProductResponse> deductInternal(
        HttpServletRequest request,
        @Valid @RequestBody StockDeductRequest req
    ) {
        String actor = (String) request.getAttribute("userEmail");
        if (actor == null || actor.isBlank()) {
            actor = "BILLING_SERVICE";
        }
        return ResponseEntity.ok(stockService.deductStockForOrder(req, actor));
    }

    @PostMapping("/internal/stock/restore")
    public ResponseEntity<MainProductResponse> restoreInternal(
        HttpServletRequest request,
        @Valid @RequestBody StockRestoreRequest req
    ) {
        String actor = (String) request.getAttribute("userEmail");
        if (actor == null || actor.isBlank()) {
            actor = "BILLING_SERVICE";
        }
        return ResponseEntity.ok(stockService.restoreStock(req, actor));
    }
}
