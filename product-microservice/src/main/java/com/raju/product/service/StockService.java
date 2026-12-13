package com.raju.product.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;

import com.raju.product.dto.MainProductResponse;
import com.raju.product.dto.StockAdjustRequest;
import com.raju.product.dto.StockDeductRequest;
import com.raju.product.dto.StockItemViewDTO;
import com.raju.product.dto.StockReceiveRequest;
import com.raju.product.dto.StockRestoreRequest;
import com.raju.product.dto.StockSummaryDTO;
import com.raju.product.dto.UpdateThresholdRequest;
import com.raju.product.entity.Attribute;
import com.raju.product.entity.AttributeValue;
import com.raju.product.entity.Category;
import com.raju.product.entity.Item;
import com.raju.product.entity.Stock;
import com.raju.product.entity.StockMovement;
import com.raju.product.entity.StockMovementType;
import com.raju.product.exception.InsufficientStockException;
import com.raju.product.exception.ResourceNotFoundException;
import com.raju.product.repository.AttributeRepository;
import com.raju.product.repository.AttributeValueRepository;
import com.raju.product.repository.CategoryRepository;
import com.raju.product.repository.ItemRepository;
import com.raju.product.repository.StockMovementRepository;
import com.raju.product.repository.StockRepository;

@Service
public class StockService {

    private static final Logger log = LoggerFactory.getLogger(StockService.class);

    private static final Map<String, String> SORT_COLUMN_MAP = Map.of(
        "sku", "sku",
        "itemName", "item_name",
        "productName", "product_name",
        "quantity", "quantity",
        "reorderThreshold", "reorder_threshold",
        "updatedAt", "updated_at"
    );

    private static final String STOCK_ATTRIBUTE_NAME = "Stock";

    private final StockRepository stockRepository;
    private final StockMovementRepository movementRepository;
    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final AttributeRepository attributeRepository;
    private final AttributeValueRepository attributeValueRepository;
    private final ExecutorService readExecutor = createReadExecutor();

    private static ExecutorService createReadExecutor() {
        AtomicInteger counter = new AtomicInteger(1);
        return Executors.newFixedThreadPool(8, runnable -> {
            Thread t = new Thread(runnable, "stock-read-worker-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        });
    }

    @PreDestroy
    public void shutdownReadExecutor() {
        readExecutor.shutdown();
    }

    public StockService(
        StockRepository stockRepository,
        StockMovementRepository movementRepository,
        ItemRepository itemRepository,
        CategoryRepository categoryRepository
    ) {
        this(stockRepository, movementRepository, itemRepository, categoryRepository, null, null);
    }

    @Autowired
    public StockService(
        StockRepository stockRepository,
        StockMovementRepository movementRepository,
        ItemRepository itemRepository,
        CategoryRepository categoryRepository,
        AttributeRepository attributeRepository,
        AttributeValueRepository attributeValueRepository
    ) {
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.attributeRepository = attributeRepository;
        this.attributeValueRepository = attributeValueRepository;
    }

    @Transactional(readOnly = true)
    public MainProductResponse getSummary() {
        List<Object[]> rows = stockRepository.fetchStockSummary();
        StockSummaryDTO summary = new StockSummaryDTO();
        if (rows != null && !rows.isEmpty()) {
            Object[] row = rows.get(0);
            summary.setTotalSkus(toLong(row[0]));
            summary.setTotalUnits(toLong(row[1]));
            summary.setInStockCount(toLong(row[2]));
            summary.setLowStockCount(toLong(row[3]));
            summary.setOutOfStockCount(toLong(row[4]));
            summary.setTotalSellingValue(toBigDecimal(row[5]));
        } else {
            summary.setTotalSellingValue(BigDecimal.ZERO);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("summary", summary);
        return okResponse("STK-SUMMARY-OK", "Stock summary retrieved.", data);
    }

    @Transactional(readOnly = true)
    public MainProductResponse getFilterOptions() {
        CompletableFuture<List<Map<String, Object>>> categoriesFuture = CompletableFuture.supplyAsync(
            () -> categoryRepository.findAll().stream()
                .filter(c -> c.getIsActive() == null || Boolean.TRUE.equals(c.getIsActive()))
                .map(c -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("categoryId", c.getCategoryId());
                    m.put("category", c.getCategory());
                    return m;
                })
                .toList(),
            readExecutor
        );
        CompletableFuture<List<String>> colorsFuture = CompletableFuture.supplyAsync(
            stockRepository::findDistinctColors,
            readExecutor
        );
        CompletableFuture<List<String>> sizesFuture = CompletableFuture.supplyAsync(
            stockRepository::findDistinctSizes,
            readExecutor
        );

        try {
            CompletableFuture.allOf(categoriesFuture, colorsFuture, sizesFuture).get(10, TimeUnit.SECONDS);
            Map<String, Object> data = new HashMap<>();
            data.put("categories", categoriesFuture.get());
            data.put("colors", colorsFuture.get());
            data.put("sizes", sizesFuture.get());
            data.put("statuses", List.of("IN_STOCK", "LOW_STOCK", "OUT_OF_STOCK"));
            return okResponse("STK-FILTERS-OK", "Filter options retrieved.", data);
        } catch (Exception ex) {
            Throwable cause = unwrapConcurrentCause(ex);
            if (cause instanceof RuntimeException re) throw re;
            throw new IllegalStateException("Failed to load stock filter options.", cause);
        }
    }

    @Transactional(readOnly = true)
    public MainProductResponse searchInventory(
        String query,
        Long categoryId,
        String color,
        String size,
        String status,
        int page,
        int sizePerPage,
        String sortBy,
        String sortDir
    ) {
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
        if (!normalizedStatus.isEmpty()
            && !List.of("IN_STOCK", "LOW_STOCK", "OUT_OF_STOCK").contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid stock status filter: " + status);
        }

        String sortCol = SORT_COLUMN_MAP.getOrDefault(sortBy, "sku");
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(100, Math.max(1, sizePerPage)),
            Sort.by(direction, sortCol)
        );

        Page<Object[]> resultPage = stockRepository.searchInventory(
            safeTrim(query),
            categoryId,
            safeTrim(color),
            safeTrim(size),
            normalizedStatus,
            pageable
        );

        return pagedInventoryResponse("STK-LIST-OK", "Inventory loaded.", resultPage);
    }

    @Transactional(readOnly = true)
    public MainProductResponse getLowStockItems(String query, int page, int sizePerPage) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(100, Math.max(1, sizePerPage)),
            Sort.by(Sort.Direction.ASC, "quantity")
        );
        Page<Object[]> resultPage = stockRepository.findLowStockItems(safeTrim(query), pageable);
        return pagedInventoryResponse("STK-LOW-OK", "Low stock items loaded.", resultPage);
    }

    @Transactional(readOnly = true)
    public MainProductResponse getSkuDetail(String sku) {
        String cleanSku = safeTrim(sku);
        if (cleanSku.isEmpty()) {
            throw new IllegalArgumentException("SKU is required.");
        }

        CompletableFuture<List<Object[]>> detailFuture = CompletableFuture.supplyAsync(
            () -> stockRepository.findInventoryDetailBySku(cleanSku),
            readExecutor
        );
        CompletableFuture<List<StockMovement>> movementsFuture = CompletableFuture.supplyAsync(
            () -> movementRepository.findTop20BySkuOrderByCreatedAtDescMovementIdDesc(cleanSku),
            readExecutor
        );

        try {
            CompletableFuture.allOf(detailFuture, movementsFuture).get(10, TimeUnit.SECONDS);
            List<Object[]> rows = detailFuture.get();
            if (rows == null || rows.isEmpty()) {
                throw new ResourceNotFoundException("SKU not found: " + cleanSku);
            }

            StockItemViewDTO detail = mapRowToView(rows.get(0));
            List<StockMovement> recentMovements = movementsFuture.get();

            Map<String, Object> data = new HashMap<>();
            data.put("item", detail);
            data.put("movements", recentMovements);
            return okResponse("STK-DETAIL-OK", "SKU stock details retrieved.", data);
        } catch (ResourceNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            Throwable cause = unwrapConcurrentCause(ex);
            if (cause instanceof ResourceNotFoundException rnf) throw rnf;
            if (cause instanceof RuntimeException re) throw re;
            throw new IllegalStateException("Failed to fetch SKU stock details: " + cleanSku, cause);
        }
    }

    @Transactional(readOnly = true)
    public MainProductResponse getMovements(
        String sku,
        String movementType,
        LocalDate fromDate,
        LocalDate toDate,
        int page,
        int sizePerPage
    ) {
        StockMovementType parsedType = null;
        if (movementType != null && !movementType.isBlank()) {
            try {
                parsedType = StockMovementType.valueOf(movementType.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid movementType: " + movementType);
            }
        }

        final StockMovementType finalType = parsedType;
        final String skuFilter = safeTrim(sku);
        final LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        final LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;

        Specification<StockMovement> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!skuFilter.isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("sku")), "%" + skuFilter.toLowerCase() + "%"));
            }
            if (finalType != null) {
                predicates.add(cb.equal(root.get("movementType"), finalType));
            }
            if (fromDt != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDt));
            }
            if (toDt != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDt));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(100, Math.max(1, sizePerPage)),
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("movementId"))
        );
        Page<StockMovement> resultPage = movementRepository.findAll(spec, pageable);

        Map<String, Object> data = new HashMap<>();
        data.put("movements", resultPage.getContent());
        data.put("page", resultPage.getNumber());
        data.put("size", resultPage.getSize());
        data.put("totalElements", resultPage.getTotalElements());
        data.put("totalPages", resultPage.getTotalPages());
        return okResponse("STK-MOVEMENTS-OK", "Stock movements loaded.", data);
    }

    @Transactional
    public MainProductResponse receiveStock(StockReceiveRequest req, String actor) {
        String sku = safeTrim(req.getSku());
        CompletableFuture<Optional<Attribute>> stockAttrFuture = fetchStockAttributeAsync();
        Stock stock = getOrCreateStockLocked(sku, actor);

        int before = stock.getQuantity() != null ? stock.getQuantity() : 0;
        int qtyToAdd = req.getQuantity();
        int after = Math.addExact(before, qtyToAdd);

        stock.setQuantity(after);
        if (req.getReorderThreshold() != null) {
            stock.setReorderThreshold(req.getReorderThreshold());
        }
        stock.setUpdatedAt(LocalDateTime.now());
        stock.setUpdatedBy(actor);
        stockRepository.save(stock);

        recordMovement(
            stock,
            StockMovementType.STOCK_RECEIVED,
            qtyToAdd,
            before,
            after,
            "RECEIPT",
            null,
            null,
            req.getReason() != null && !req.getReason().isBlank() ? req.getReason().trim() : "Stock received",
            actor
        );

        syncStockAttributeValuesBatch(List.of(stock), stockAttrFuture.join(), actor);

        return detailPayloadResponse("STK-RCV-OK", "Stock received successfully.", sku);
    }

    @Transactional
    public MainProductResponse adjustStock(StockAdjustRequest req, String actor) {
        if (req.getDelta() == null && req.getNewQuantity() == null) {
            throw new IllegalArgumentException("Either delta or newQuantity must be provided.");
        }

        String sku = safeTrim(req.getSku());
        CompletableFuture<Optional<Attribute>> stockAttrFuture = fetchStockAttributeAsync();
        Stock stock = getOrCreateStockLocked(sku, actor);
        int before = stock.getQuantity() != null ? stock.getQuantity() : 0;

        int after;
        int delta;
        if (req.getNewQuantity() != null) {
            after = req.getNewQuantity();
            delta = after - before;
        } else {
            delta = req.getDelta();
            after = before + delta;
        }

        if (after < 0) {
            throw new IllegalArgumentException(
                "Stock quantity cannot become negative (current=" + before + ", requested delta=" + delta + ")."
            );
        }
        if (delta == 0 && req.getReorderThreshold() == null) {
            throw new IllegalArgumentException("Adjustment produces no change in stock quantity.");
        }

        stock.setQuantity(after);
        if (req.getReorderThreshold() != null) {
            stock.setReorderThreshold(req.getReorderThreshold());
        }
        stock.setUpdatedAt(LocalDateTime.now());
        stock.setUpdatedBy(actor);
        stockRepository.save(stock);

        if (delta != 0) {
            recordMovement(
                stock,
                StockMovementType.MANUAL_ADJUSTMENT,
                delta,
                before,
                after,
                "MANUAL",
                null,
                null,
                req.getReason().trim(),
                actor
            );
            syncStockAttributeValuesBatch(List.of(stock), stockAttrFuture.join(), actor);
        }

        return detailPayloadResponse("STK-ADJ-OK", "Stock adjusted successfully.", sku);
    }

    @Transactional
    public MainProductResponse updateThreshold(String sku, UpdateThresholdRequest req, String actor) {
        String cleanSku = safeTrim(sku);
        Stock stock = getOrCreateStockLocked(cleanSku, actor);
        stock.setReorderThreshold(req.getReorderThreshold());
        stock.setUpdatedAt(LocalDateTime.now());
        stock.setUpdatedBy(actor);
        stockRepository.save(stock);

        return detailPayloadResponse("STK-THRESH-OK", "Reorder threshold updated.", cleanSku);
    }

    @Transactional
    public MainProductResponse deductStockForOrder(StockDeductRequest req, String actor) {
        Map<String, Integer> aggregated = new TreeMap<>();
        for (StockDeductRequest.StockLine line : req.getItems()) {
            String sku = safeTrim(line.getSku());
            if (sku.isEmpty()) {
                throw new IllegalArgumentException("SKU cannot be blank in deduction request.");
            }
            aggregated.merge(sku, line.getQuantity(), Integer::sum);
        }

        CompletableFuture<Optional<Attribute>> stockAttrFuture = fetchStockAttributeAsync();
        List<StockMovement> existing = movementRepository.findByIdempotencyKeyAndMovementType(
            req.getIdempotencyKey(),
            StockMovementType.SALE_DEDUCTION
        );
        if (!existing.isEmpty()) {
            stockAttrFuture.cancel(false);
            log.info("Idempotent stock deduction replay detected for key={}", req.getIdempotencyKey());
            Map<String, Object> data = new HashMap<>();
            data.put("orderId", req.getOrderId());
            data.put("idempotentReplay", true);
            return okResponse("STOCK-ALREADY-DEDUCTED", "Stock already deducted for this order.", data);
        }

        // Lock all SKUs in deterministic ascending order to avoid deadlocks under concurrency
        Map<String, Stock> lockedStocks = new TreeMap<>();
        List<Map<String, Object>> shortages = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : aggregated.entrySet()) {
            String sku = entry.getKey();
            int requested = entry.getValue();
            Stock stock = getOrCreateStockLocked(sku, actor);
            int available = stock.getQuantity() != null ? stock.getQuantity() : 0;
            if (available < requested) {
                Map<String, Object> shortage = new HashMap<>();
                shortage.put("sku", sku);
                shortage.put("requested", requested);
                shortage.put("available", available);
                shortages.add(shortage);
            }
            lockedStocks.put(sku, stock);
        }

        if (!shortages.isEmpty()) {
            stockAttrFuture.cancel(false);
            StringBuilder msg = new StringBuilder("Insufficient stock for: ");
            for (int i = 0; i < shortages.size(); i++) {
                Map<String, Object> s = shortages.get(i);
                if (i > 0) msg.append(", ");
                msg.append(s.get("sku"))
                   .append(" (available: ").append(s.get("available"))
                   .append(", requested: ").append(s.get("requested")).append(")");
            }
            throw new InsufficientStockException(msg.toString(), shortages);
        }

        List<Stock> updatedStocks = new ArrayList<>(aggregated.size());
        for (Map.Entry<String, Integer> entry : aggregated.entrySet()) {
            String sku = entry.getKey();
            int qty = entry.getValue();
            Stock stock = lockedStocks.get(sku);
            int before = stock.getQuantity() != null ? stock.getQuantity() : 0;
            int after = before - qty;

            stock.setQuantity(after);
            stock.setUpdatedAt(LocalDateTime.now());
            stock.setUpdatedBy(actor);
            stockRepository.save(stock);
            updatedStocks.add(stock);

            recordMovement(
                stock,
                StockMovementType.SALE_DEDUCTION,
                -qty,
                before,
                after,
                "ORDER",
                String.valueOf(req.getOrderId()),
                req.getIdempotencyKey(),
                "Order #" + req.getOrderId() + " confirmed",
                actor
            );
        }

        // Atomically keep pms.t_attribute_value ("Stock") in sync in one batched query + saveAll
        syncStockAttributeValuesBatch(updatedStocks, stockAttrFuture.join(), actor);

        Map<String, Object> data = new HashMap<>();
        data.put("orderId", req.getOrderId());
        data.put("deductedSkus", aggregated);
        return okResponse("STOCK-DEDUCTED", "Stock deducted successfully.", data);
    }

    @Transactional
    public MainProductResponse restoreStock(StockRestoreRequest req, String actor) {
        boolean isCancel = "ORDER_CANCEL".equalsIgnoreCase(req.getReferenceType());

        Map<String, StockRestoreRequest.RestoreLine> aggregated = new TreeMap<>();
        for (StockRestoreRequest.RestoreLine line : req.getItems()) {
            String sku = safeTrim(line.getSku());
            if (sku.isEmpty()) {
                throw new IllegalArgumentException("SKU cannot be blank in restore request.");
            }
            String key = sku + "|" + line.isRestock();
            aggregated.merge(key, line, (a, b) -> {
                StockRestoreRequest.RestoreLine merged = new StockRestoreRequest.RestoreLine();
                merged.setSku(sku);
                merged.setQuantity(a.getQuantity() + b.getQuantity());
                merged.setRestock(a.isRestock());
                return merged;
            });
        }

        CompletableFuture<Optional<Attribute>> stockAttrFuture = fetchStockAttributeAsync();
        List<Map<String, Object>> processed = new ArrayList<>();
        List<Stock> restockedList = new ArrayList<>();
        for (StockRestoreRequest.RestoreLine line : aggregated.values()) {
            String sku = safeTrim(line.getSku());
            StockMovementType type = isCancel
                ? StockMovementType.ORDER_CANCEL_RESTORE
                : (line.isRestock() ? StockMovementType.RETURN_RESTOCK : StockMovementType.RETURN_DAMAGED);

            if (movementRepository.existsByIdempotencyKeyAndSkuAndMovementType(req.getIdempotencyKey(), sku, type)) {
                log.info("Idempotent restore replay skipped for key={}, sku={}, type={}", req.getIdempotencyKey(), sku, type);
                continue;
            }

            Stock stock = getOrCreateStockLocked(sku, actor);
            int before = stock.getQuantity() != null ? stock.getQuantity() : 0;
            int delta = line.isRestock() ? line.getQuantity() : 0;
            int after = before + delta;

            if (delta > 0) {
                stock.setQuantity(after);
                stock.setUpdatedAt(LocalDateTime.now());
                stock.setUpdatedBy(actor);
                stockRepository.save(stock);
                restockedList.add(stock);
            }

            recordMovement(
                stock,
                type,
                delta,
                before,
                after,
                req.getReferenceType(),
                req.getReferenceId(),
                req.getIdempotencyKey(),
                req.getReason() != null && !req.getReason().isBlank()
                    ? req.getReason().trim()
                    : (isCancel ? "Order cancelled" : (line.isRestock() ? "Item returned & restocked" : "Item returned (damaged/non-restockable)")),
                actor
            );

            Map<String, Object> itemResult = new HashMap<>();
            itemResult.put("sku", sku);
            itemResult.put("movementType", type.name());
            itemResult.put("quantityDelta", delta);
            itemResult.put("quantityAfter", after);
            processed.add(itemResult);
        }

        if (!restockedList.isEmpty()) {
            syncStockAttributeValuesBatch(restockedList, stockAttrFuture.join(), actor);
        } else {
            stockAttrFuture.cancel(false);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("processed", processed);
        return okResponse("STOCK-RESTORED", "Stock restoration processed.", data);
    }

    /**
     * Updates t_stock and appends an audit StockMovement when the "Stock" attribute is added, edited,
     * bulk-imported, or removed from Master. Runs in the caller's @Transactional boundary.
     */
    @Transactional
    public Stock syncStockFromAttributeQuantity(Item item, int quantity, StockMovementType movementType, String reason, String actor) {
        if (item == null || item.getItemId() == null) {
            return null;
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative: " + quantity);
        }
        String sku = safeTrim(item.getSku());
        String cleanActor = (actor != null && !actor.isBlank()) ? actor.trim() : "MASTER_ATTR_SYNC";

        Stock stock = !sku.isEmpty()
            ? stockRepository.findBySkuForUpdate(sku).orElse(null)
            : null;
        if (stock == null) {
            stock = stockRepository.findByItemId(item.getItemId()).orElseGet(() -> ensureStockRowForNewItem(item, cleanActor));
        }
        if (stock == null) {
            return null;
        }

        int before = stock.getQuantity() != null ? stock.getQuantity() : 0;
        int delta = quantity - before;
        if (delta != 0 || stock.getStockId() == null) {
            stock.setQuantity(quantity);
            stock.setUpdatedAt(LocalDateTime.now());
            stock.setUpdatedBy(cleanActor);
            stock = stockRepository.save(stock);

            if (delta != 0) {
                recordMovement(
                    stock,
                    movementType != null ? movementType : (before == 0 ? StockMovementType.INITIAL : StockMovementType.MANUAL_ADJUSTMENT),
                    delta,
                    before,
                    quantity,
                    "ATTRIBUTE_SYNC",
                    String.valueOf(item.getItemId()),
                    null,
                    reason != null && !reason.isBlank() ? reason.trim() : "Synced from Stock attribute",
                    cleanActor
                );
            }
        }
        return stock;
    }

    public static int parseNonNegativeStockQuantity(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException("Stock attribute value cannot be empty.");
        }
        try {
            BigDecimal bd = new BigDecimal(rawValue.trim());
            int qty = bd.intValueExact();
            if (qty < 0) {
                throw new IllegalArgumentException("Stock attribute value cannot be negative: " + rawValue);
            }
            return qty;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Stock attribute value must be a whole number (received: " + rawValue + ").", ex);
        }
    }

    private CompletableFuture<Optional<Attribute>> fetchStockAttributeAsync() {
        if (attributeRepository == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                return attributeRepository.findFirstByNameIgnoreCase(STOCK_ATTRIBUTE_NAME);
            } catch (Exception ex) {
                log.debug("Skipped Stock attribute lookup: {}", ex.getMessage());
                return Optional.empty();
            }
        }, readExecutor);
    }

    private void syncStockAttributeValuesBatch(List<Stock> updatedStocks, Optional<Attribute> stockAttrOpt, String actor) {
        if (attributeValueRepository == null || updatedStocks == null || updatedStocks.isEmpty()
                || stockAttrOpt == null || stockAttrOpt.isEmpty()) {
            return;
        }
        Long stockAttrId = stockAttrOpt.get().getAttributeId();
        if (stockAttrId == null) {
            return;
        }

        Map<Long, Stock> byItemId = new LinkedHashMap<>();
        for (Stock s : updatedStocks) {
            if (s != null && s.getItemId() != null) {
                byItemId.put(s.getItemId(), s);
            }
        }
        if (byItemId.isEmpty()) {
            return;
        }

        List<AttributeValue> existingRows = attributeValueRepository.findByItemIdInAndAttributeId(byItemId.keySet(), stockAttrId);
        Map<Long, AttributeValue> existingByItem = new HashMap<>();
        if (existingRows != null) {
            for (AttributeValue av : existingRows) {
                existingByItem.put(av.getItemId(), av);
            }
        }

        String cleanActor = (actor != null && !actor.isBlank()) ? actor.trim() : "STOCK_SYNC";
        List<AttributeValue> toSave = new ArrayList<>(byItemId.size());
        for (Map.Entry<Long, Stock> entry : byItemId.entrySet()) {
            Long itemId = entry.getKey();
            int qty = entry.getValue().getQuantity() != null ? entry.getValue().getQuantity() : 0;
            String qtyStr = String.valueOf(qty);

            AttributeValue av = existingByItem.get(itemId);
            if (av == null) {
                av = new AttributeValue();
                av.setItemId(itemId);
                av.setAttributeId(stockAttrId);
                av.setCreatedBy(cleanActor);
            }
            if (!qtyStr.equals(av.getValue())) {
                av.setValue(qtyStr);
                av.setUpdatedBy(cleanActor);
                toSave.add(av);
            }
        }

        if (!toSave.isEmpty()) {
            attributeValueRepository.saveAll(toSave);
        }
    }

    @Transactional
    public Stock ensureStockRowForNewItem(Item item, String actor) {
        if (item == null || item.getItemId() == null) {
            return null;
        }
        return stockRepository.findByItemId(item.getItemId()).orElseGet(() -> {
            Stock stock = new Stock();
            stock.setItemId(item.getItemId());
            stock.setVariantId(item.getVariantId());
            stock.setSku(item.getSku());
            stock.setQuantity(0);
            stock.setReorderThreshold(Stock.DEFAULT_REORDER_THRESHOLD);
            stock.setCreatedAt(LocalDateTime.now());
            stock.setUpdatedAt(LocalDateTime.now());
            stock.setCreatedBy(actor);
            stock.setUpdatedBy(actor);
            return stockRepository.save(stock);
        });
    }

    private Stock getOrCreateStockLocked(String sku, String actor) {
        return stockRepository.findBySkuForUpdate(sku).orElseGet(() -> {
            Item item = itemRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("SKU not found: " + sku));
            ensureStockRowForNewItem(item, actor);
            return stockRepository.findBySkuForUpdate(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Stock record unavailable for SKU: " + sku));
        });
    }

    private void recordMovement(
        Stock stock,
        StockMovementType type,
        int delta,
        int before,
        int after,
        String refType,
        String refId,
        String idempotencyKey,
        String reason,
        String actor
    ) {
        StockMovement movement = new StockMovement();
        movement.setStockId(stock.getStockId());
        movement.setItemId(stock.getItemId() != null ? stock.getItemId() : 0L);
        movement.setSku(stock.getSku());
        movement.setMovementType(type);
        movement.setQuantityDelta(delta);
        movement.setQuantityBefore(before);
        movement.setQuantityAfter(after);
        movement.setReferenceType(refType);
        movement.setReferenceId(refId);
        movement.setIdempotencyKey(idempotencyKey);
        movement.setReason(reason);
        movement.setCreatedBy(actor);
        movement.setCreatedAt(LocalDateTime.now());
        movementRepository.save(movement);
    }

    private MainProductResponse detailPayloadResponse(String code, String message, String sku) {
        List<Object[]> rows = stockRepository.findInventoryDetailBySku(sku);
        StockItemViewDTO item = (rows != null && !rows.isEmpty()) ? mapRowToView(rows.get(0)) : null;
        Map<String, Object> data = new HashMap<>();
        data.put("item", item);
        return okResponse(code, message, data);
    }

    private MainProductResponse pagedInventoryResponse(String code, String message, Page<Object[]> resultPage) {
        List<StockItemViewDTO> items = resultPage.getContent().stream()
            .map(this::mapRowToView)
            .toList();
        Map<String, Object> data = new HashMap<>();
        data.put("items", items);
        data.put("page", resultPage.getNumber());
        data.put("size", resultPage.getSize());
        data.put("totalElements", resultPage.getTotalElements());
        data.put("totalPages", resultPage.getTotalPages());
        return okResponse(code, message, data);
    }

    private StockItemViewDTO mapRowToView(Object[] row) {
        StockItemViewDTO dto = new StockItemViewDTO();
        dto.setItemId(toLongObj(row[0]));
        dto.setSku(asStr(row[1]));
        dto.setItemName(asStr(row[2]));
        dto.setProductId(toLongObj(row[3]));
        dto.setProductName(asStr(row[4]));
        dto.setVariantId(toLongObj(row[5]));
        dto.setVariantName(asStr(row[6]));
        dto.setCategoryId(toLongObj(row[7]));
        dto.setCategoryName(asStr(row[8]));
        dto.setColor(asStr(row[9]));
        dto.setSize(asStr(row[10]));
        dto.setActualPrice(asStr(row[11]));
        dto.setSellingPrice(asStr(row[12]));
        dto.setQuantity(row[13] != null ? ((Number) row[13]).intValue() : 0);
        dto.setReorderThreshold(row[14] != null ? ((Number) row[14]).intValue() : Stock.DEFAULT_REORDER_THRESHOLD);
        dto.setStockStatus(asStr(row[15]));
        dto.setUpdatedAt(toLocalDateTime(row[16]));
        dto.setUpdatedBy(asStr(row[17]));
        return dto;
    }

    private MainProductResponse okResponse(String code, String message, Map<String, Object> data) {
        MainProductResponse response = new MainProductResponse();
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("SUCC-CODE", code);
        metaData.put("MESSAGE", message);
        response.setMetaData(metaData);
        response.setData(data);
        return response;
    }

    private static Throwable unwrapConcurrentCause(Throwable ex) {
        if ((ex instanceof CompletionException || ex instanceof ExecutionException) && ex.getCause() != null) {
            return ex.getCause();
        }
        return ex;
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String asStr(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static long toLong(Object o) {
        return o == null ? 0L : ((Number) o).longValue();
    }

    private static Long toLongObj(Object o) {
        return o == null ? null : ((Number) o).longValue();
    }

    private static BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(String.valueOf(o));
    }

    private static LocalDateTime toLocalDateTime(Object o) {
        if (o == null) return null;
        if (o instanceof LocalDateTime ldt) return ldt;
        if (o instanceof Timestamp ts) return ts.toLocalDateTime();
        return null;
    }
}
