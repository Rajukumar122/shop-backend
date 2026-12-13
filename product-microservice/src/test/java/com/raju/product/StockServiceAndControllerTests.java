package com.raju.product;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.raju.product.controller.ProductController;
import com.raju.product.controller.StockController;
import com.raju.product.dto.AttributeValueRequest;
import com.raju.product.dto.CartItemRequest;
import com.raju.product.dto.CreatCartRequest;
import com.raju.product.dto.CreateAttributeValueReq;
import com.raju.product.dto.ItemRequest;
import com.raju.product.dto.MainProductResponse;
import com.raju.product.dto.ProductRequest;
import com.raju.product.dto.StockAdjustRequest;
import com.raju.product.dto.StockDeductRequest;
import com.raju.product.dto.StockReceiveRequest;
import com.raju.product.dto.StockRestoreRequest;
import com.raju.product.dto.UpdateThresholdRequest;
import com.raju.product.dto.VariantRequest;
import com.raju.product.entity.Attribute;
import com.raju.product.entity.AttributeValue;
import com.raju.product.entity.Category;
import com.raju.product.entity.Item;
import com.raju.product.entity.Product;
import com.raju.product.entity.Stock;
import com.raju.product.entity.StockMovement;
import com.raju.product.entity.StockMovementType;
import com.raju.product.entity.StockStatus;
import com.raju.product.entity.Variant;
import com.raju.product.exception.GlobalExceptionHandler;
import com.raju.product.exception.InsufficientStockException;
import com.raju.product.repository.AttributeRepository;
import com.raju.product.repository.AttributeValueRepository;
import com.raju.product.repository.CategoryRepository;
import com.raju.product.repository.ItemRepository;
import com.raju.product.repository.ProductRepository;
import com.raju.product.repository.StockMovementRepository;
import com.raju.product.repository.StockRepository;
import com.raju.product.repository.VariantRepository;
import com.raju.product.service.ProductService;
import com.raju.product.service.StockService;
import com.raju.product.utility.TokenFilter;

@ExtendWith(MockitoExtension.class)
class StockServiceAndControllerTests {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private StockMovementRepository movementRepository;

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private StockService stockService;

    @BeforeEach
    void setUp() {
        stockService = new StockService(stockRepository, movementRepository, itemRepository, categoryRepository);
    }

    private Stock buildStock(Long stockId, Long itemId, String sku, int qty, int threshold) {
        Stock s = new Stock();
        s.setStockId(stockId);
        s.setItemId(itemId);
        s.setSku(sku);
        s.setQuantity(qty);
        s.setReorderThreshold(threshold);
        return s;
    }

    private Object[] buildDetailRow(String sku, int qty, int threshold, String status) {
        return new Object[] {
            10L, sku, "Linen Shirt", 20L, "Linen", 30L, "Summer", 1L, "Shirts",
            "Blue", "L", "1499", "1199", qty, threshold, status, LocalDateTime.now(), "admin@shop.com"
        };
    }

    @Test
    void receiveStock_addsQuantityAndLogsMovement() {
        Stock stock = buildStock(1L, 10L, "SKU-1", 3, 5);
        when(stockRepository.findBySkuForUpdate("SKU-1")).thenReturn(Optional.of(stock));
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));
        when(stockRepository.findInventoryDetailBySku("SKU-1"))
            .thenReturn(Collections.singletonList(buildDetailRow("SKU-1", 13, 5, "IN_STOCK")));

        StockReceiveRequest req = new StockReceiveRequest();
        req.setSku("SKU-1");
        req.setQuantity(10);
        req.setReason("PO-101");

        MainProductResponse resp = stockService.receiveStock(req, "admin@shop.com");
        assertEquals(13, stock.getQuantity());
        assertEquals("STK-RCV-OK", resp.getMetaData().get("SUCC-CODE"));

        ArgumentCaptor<StockMovement> cap = ArgumentCaptor.forClass(StockMovement.class);
        verify(movementRepository).save(cap.capture());
        StockMovement m = cap.getValue();
        assertEquals(StockMovementType.STOCK_RECEIVED, m.getMovementType());
        assertEquals(10, m.getQuantityDelta());
        assertEquals(3, m.getQuantityBefore());
        assertEquals(13, m.getQuantityAfter());
        assertEquals("admin@shop.com", m.getCreatedBy());
    }

    @Test
    void adjustStock_rejectsNegativeResultWithoutSaving() {
        Stock stock = buildStock(1L, 10L, "SKU-1", 2, 5);
        when(stockRepository.findBySkuForUpdate("SKU-1")).thenReturn(Optional.of(stock));

        StockAdjustRequest req = new StockAdjustRequest();
        req.setSku("SKU-1");
        req.setDelta(-5);
        req.setReason("Bad adjustment");

        assertThrows(IllegalArgumentException.class, () -> stockService.adjustStock(req, "admin@shop.com"));
        verify(stockRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void adjustStock_recordsDeltaAndUpdatesStatus() {
        Stock stock = buildStock(1L, 10L, "SKU-1", 8, 5);
        when(stockRepository.findBySkuForUpdate("SKU-1")).thenReturn(Optional.of(stock));
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));
        when(stockRepository.findInventoryDetailBySku("SKU-1"))
            .thenReturn(Collections.singletonList(buildDetailRow("SKU-1", 4, 5, "LOW_STOCK")));

        StockAdjustRequest req = new StockAdjustRequest();
        req.setSku("SKU-1");
        req.setNewQuantity(4);
        req.setReason("Cycle count correction");

        stockService.adjustStock(req, "cashier@shop.com");
        assertEquals(4, stock.getQuantity());
        assertEquals(StockStatus.LOW_STOCK, stock.resolveStatus());

        ArgumentCaptor<StockMovement> cap = ArgumentCaptor.forClass(StockMovement.class);
        verify(movementRepository).save(cap.capture());
        assertEquals(-4, cap.getValue().getQuantityDelta());
        assertEquals(StockMovementType.MANUAL_ADJUSTMENT, cap.getValue().getMovementType());
    }

    @Test
    void updateThreshold_transitionsStockStatusProperly() {
        Stock stock = buildStock(1L, 10L, "SKU-1", 5, 5);
        assertEquals(StockStatus.LOW_STOCK, stock.resolveStatus());

        when(stockRepository.findBySkuForUpdate("SKU-1")).thenReturn(Optional.of(stock));
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(stockRepository.findInventoryDetailBySku("SKU-1"))
            .thenReturn(Collections.singletonList(buildDetailRow("SKU-1", 5, 3, "IN_STOCK")));

        UpdateThresholdRequest req = new UpdateThresholdRequest();
        req.setReorderThreshold(3);
        stockService.updateThreshold("SKU-1", req, "admin@shop.com");

        assertEquals(3, stock.getReorderThreshold());
        assertEquals(StockStatus.IN_STOCK, stock.resolveStatus());

        stock.setQuantity(0);
        assertEquals(StockStatus.OUT_OF_STOCK, stock.resolveStatus());
    }

    @Test
    void deductStockForOrder_locksInSortedOrderAndDeducesAtomically() {
        Stock sA = buildStock(1L, 10L, "SKU-A", 10, 2);
        Stock sZ = buildStock(2L, 11L, "SKU-Z", 5, 2);
        when(movementRepository.findByIdempotencyKeyAndMovementType("ORD-1", StockMovementType.SALE_DEDUCTION))
            .thenReturn(List.of());
        when(stockRepository.findBySkuForUpdate("SKU-A")).thenReturn(Optional.of(sA));
        when(stockRepository.findBySkuForUpdate("SKU-Z")).thenReturn(Optional.of(sZ));
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        StockDeductRequest.StockLine l2 = new StockDeductRequest.StockLine();
        l2.setSku("SKU-Z");
        l2.setQuantity(2);
        StockDeductRequest.StockLine l1 = new StockDeductRequest.StockLine();
        l1.setSku("SKU-A");
        l1.setQuantity(3);

        StockDeductRequest req = new StockDeductRequest();
        req.setOrderId(101L);
        req.setIdempotencyKey("ORD-1");
        req.setItems(List.of(l2, l1)); // Unsorted input

        MainProductResponse resp = stockService.deductStockForOrder(req, "cashier@shop.com");
        assertEquals("STOCK-DEDUCTED", resp.getMetaData().get("SUCC-CODE"));
        assertEquals(7, sA.getQuantity());
        assertEquals(3, sZ.getQuantity());

        InOrder inOrder = inOrder(stockRepository);
        inOrder.verify(stockRepository).findBySkuForUpdate("SKU-A");
        inOrder.verify(stockRepository).findBySkuForUpdate("SKU-Z");
    }

    @Test
    void deductStockForOrder_abortsAllLinesIfAnySkuShort() {
        Stock sA = buildStock(1L, 10L, "SKU-A", 10, 2);
        Stock sB = buildStock(2L, 11L, "SKU-B", 1, 2);
        when(movementRepository.findByIdempotencyKeyAndMovementType("ORD-2", StockMovementType.SALE_DEDUCTION))
            .thenReturn(List.of());
        when(stockRepository.findBySkuForUpdate("SKU-A")).thenReturn(Optional.of(sA));
        when(stockRepository.findBySkuForUpdate("SKU-B")).thenReturn(Optional.of(sB));

        StockDeductRequest.StockLine l1 = new StockDeductRequest.StockLine();
        l1.setSku("SKU-A");
        l1.setQuantity(2);
        StockDeductRequest.StockLine l2 = new StockDeductRequest.StockLine();
        l2.setSku("SKU-B");
        l2.setQuantity(3);

        StockDeductRequest req = new StockDeductRequest();
        req.setOrderId(102L);
        req.setIdempotencyKey("ORD-2");
        req.setItems(List.of(l1, l2));

        InsufficientStockException ex = assertThrows(
            InsufficientStockException.class,
            () -> stockService.deductStockForOrder(req, "cashier@shop.com")
        );
        assertEquals(1, ex.getShortages().size());
        assertEquals(10, sA.getQuantity());
        assertEquals(1, sB.getQuantity());
        verify(stockRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void deductStockForOrder_replaysIdempotentlyWithoutReDeducting() {
        StockMovement existing = new StockMovement();
        existing.setSku("SKU-A");
        when(movementRepository.findByIdempotencyKeyAndMovementType("ORD-DUP", StockMovementType.SALE_DEDUCTION))
            .thenReturn(List.of(existing));

        StockDeductRequest.StockLine l1 = new StockDeductRequest.StockLine();
        l1.setSku("SKU-A");
        l1.setQuantity(2);
        StockDeductRequest req = new StockDeductRequest();
        req.setOrderId(103L);
        req.setIdempotencyKey("ORD-DUP");
        req.setItems(List.of(l1));

        MainProductResponse resp = stockService.deductStockForOrder(req, "cashier@shop.com");
        assertEquals("STOCK-ALREADY-DEDUCTED", resp.getMetaData().get("SUCC-CODE"));
        assertEquals(true, resp.getData().get("idempotentReplay"));
        verify(stockRepository, never()).findBySkuForUpdate(anyString());
    }

    @Test
    void deductStockForOrder_concurrentBillingThreadsPreventOverselling() throws Exception {
        Stock shared = buildStock(1L, 10L, "SKU-CONC", 5, 2);
        ReentrantLock dbRowLock = new ReentrantLock();
        ConcurrentHashMap<String, StockMovement> ledger = new ConcurrentHashMap<>();

        StockRepository concStockRepo = mock(StockRepository.class);
        StockMovementRepository concMovRepo = mock(StockMovementRepository.class);
        StockService concService = new StockService(concStockRepo, concMovRepo, itemRepository, categoryRepository);

        when(concMovRepo.findByIdempotencyKeyAndMovementType(anyString(), eq(StockMovementType.SALE_DEDUCTION)))
            .thenAnswer(inv -> {
                StockMovement m = ledger.get(inv.getArgument(0));
                return m == null ? List.of() : List.of(m);
            });
        when(concStockRepo.findBySkuForUpdate("SKU-CONC")).thenAnswer(inv -> {
            dbRowLock.lock();
            return Optional.of(shared);
        });
        when(concStockRepo.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(concMovRepo.save(any(StockMovement.class))).thenAnswer(inv -> {
            StockMovement m = inv.getArgument(0);
            ledger.put(m.getIdempotencyKey(), m);
            return m;
        });

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Callable<Boolean>> tasks = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            tasks.add(() -> {
                startGate.await();
                StockDeductRequest.StockLine l = new StockDeductRequest.StockLine();
                l.setSku("SKU-CONC");
                l.setQuantity(1);
                StockDeductRequest req = new StockDeductRequest();
                req.setOrderId(200L + idx);
                req.setIdempotencyKey("CONC-" + idx);
                req.setItems(List.of(l));
                try {
                    concService.deductStockForOrder(req, "cashier@shop.com");
                    return true;
                } catch (InsufficientStockException expected) {
                    return false;
                } finally {
                    if (dbRowLock.isHeldByCurrentThread()) {
                        dbRowLock.unlock();
                    }
                }
            });
        }

        List<Future<Boolean>> futures = new ArrayList<>();
        for (Callable<Boolean> t : tasks) futures.add(pool.submit(t));
        startGate.countDown();

        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (f.get()) successes++;
        }
        pool.shutdown();

        assertEquals(5, successes);
        assertEquals(0, shared.getQuantity());
        assertEquals(5, ledger.size());
    }

    @Test
    void restoreStock_handlesRestockableDamagedAndIdempotency() {
        Stock sGood = buildStock(1L, 10L, "SKU-GOOD", 3, 2);
        Stock sDamaged = buildStock(2L, 11L, "SKU-DMG", 4, 2);

        when(movementRepository.existsByIdempotencyKeyAndSkuAndMovementType("RET-1", "SKU-GOOD", StockMovementType.RETURN_RESTOCK))
            .thenReturn(false);
        when(movementRepository.existsByIdempotencyKeyAndSkuAndMovementType("RET-1", "SKU-DMG", StockMovementType.RETURN_DAMAGED))
            .thenReturn(false);
        when(stockRepository.findBySkuForUpdate("SKU-GOOD")).thenReturn(Optional.of(sGood));
        when(stockRepository.findBySkuForUpdate("SKU-DMG")).thenReturn(Optional.of(sDamaged));
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        StockRestoreRequest.RestoreLine goodLine = new StockRestoreRequest.RestoreLine();
        goodLine.setSku("SKU-GOOD");
        goodLine.setQuantity(2);
        goodLine.setRestock(true);

        StockRestoreRequest.RestoreLine dmgLine = new StockRestoreRequest.RestoreLine();
        dmgLine.setSku("SKU-DMG");
        dmgLine.setQuantity(1);
        dmgLine.setRestock(false);

        StockRestoreRequest req = new StockRestoreRequest();
        req.setReferenceType("ORDER_RETURN");
        req.setReferenceId("99");
        req.setIdempotencyKey("RET-1");
        req.setReason("Customer return");
        req.setItems(List.of(goodLine, dmgLine));

        stockService.restoreStock(req, "admin@shop.com");
        assertEquals(5, sGood.getQuantity());
        assertEquals(4, sDamaged.getQuantity());

        ArgumentCaptor<StockMovement> cap = ArgumentCaptor.forClass(StockMovement.class);
        verify(movementRepository, times(2)).save(cap.capture());
        List<StockMovement> saved = cap.getAllValues();
        assertTrue(saved.stream().anyMatch(m -> m.getSku().equals("SKU-GOOD")
            && m.getMovementType() == StockMovementType.RETURN_RESTOCK && m.getQuantityDelta() == 2));
        assertTrue(saved.stream().anyMatch(m -> m.getSku().equals("SKU-DMG")
            && m.getMovementType() == StockMovementType.RETURN_DAMAGED && m.getQuantityDelta() == 0));

        // Duplicate replay skipped
        when(movementRepository.existsByIdempotencyKeyAndSkuAndMovementType("RET-1", "SKU-GOOD", StockMovementType.RETURN_RESTOCK))
            .thenReturn(true);
        when(movementRepository.existsByIdempotencyKeyAndSkuAndMovementType("RET-1", "SKU-DMG", StockMovementType.RETURN_DAMAGED))
            .thenReturn(true);
        stockService.restoreStock(req, "admin@shop.com");
        verify(movementRepository, times(2)).save(any());
    }

    @Test
    void stockController_enforcesRolesAndValidationAndConflictStatus() throws Exception {
        StockService mockSvc = mock(StockService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new StockController(mockSvc))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        MainProductResponse ok = new MainProductResponse();
        ok.setMetaData(Map.of("SUCC-CODE", "STK-SUMMARY-OK"));
        when(mockSvc.getSummary()).thenReturn(ok);

        // CUSTOMER forbidden
        mvc.perform(get("/product/stock/summary").requestAttr("roles", "CUSTOMER"))
            .andExpect(status().isForbidden());

        // CASHIER allowed
        mvc.perform(get("/product/stock/summary").requestAttr("roles", "CASHIER"))
            .andExpect(status().isOk());

        // ADMIN allowed
        mvc.perform(get("/product/stock/summary").requestAttr("roles", "ADMIN"))
            .andExpect(status().isOk());

        // Bean validation 400 on negative adjust
        mvc.perform(post("/product/stock/adjust")
                .requestAttr("roles", "ADMIN")
                .contentType("application/json")
                .content("{\"sku\":\"SKU-1\",\"newQuantity\":-3,\"reason\":\"bad\"}"))
            .andExpect(status().isBadRequest());

        // Internal deduct 409 conflict on InsufficientStockException
        when(mockSvc.deductStockForOrder(any(), anyString()))
            .thenThrow(new InsufficientStockException("Shortage", List.of(Map.of("sku", "SKU-1", "available", 0, "requested", 2))));
        mvc.perform(post("/product/internal/stock/deduct")
                .contentType("application/json")
                .content("{\"orderId\":1,\"idempotencyKey\":\"k1\",\"items\":[{\"sku\":\"SKU-1\",\"quantity\":2}]}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.metaData['ERR-CODE']").value("INSUFFICIENT-STOCK"));
    }

    @Test
    void tokenFilter_validatesGatewayAndInternalSecrets() throws Exception {
        TokenFilter filter = new TokenFilter();
        ReflectionTestUtils.setField(filter, "gatewaySecret", "gw-sec");
        ReflectionTestUtils.setField(filter, "internalSecret", "int-sec");

        // Direct external call without X-Gateway-Auth -> 401
        MockHttpServletRequest extReq = new MockHttpServletRequest("GET", "/product/stock/summary");
        MockHttpServletResponse extResp = new MockHttpServletResponse();
        filter.doFilter(extReq, extResp, new MockFilterChain());
        assertEquals(401, extResp.getStatus());

        // Internal call without secret -> 401
        MockHttpServletRequest intNoSec = new MockHttpServletRequest("POST", "/product/internal/stock/deduct");
        MockHttpServletResponse intNoSecResp = new MockHttpServletResponse();
        filter.doFilter(intNoSec, intNoSecResp, new MockFilterChain());
        assertEquals(401, intNoSecResp.getStatus());

        // Internal call with valid X-Internal-Secret -> 200 pass
        MockHttpServletRequest intOk = new MockHttpServletRequest("POST", "/product/internal/stock/deduct");
        intOk.addHeader("X-Internal-Secret", "int-sec");
        intOk.addHeader("X-User-Email", "billing-svc");
        MockHttpServletResponse intOkResp = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(intOk, intOkResp, chain);
        assertEquals(200, intOkResp.getStatus());
        assertNotNull(chain.getRequest());
    }

    @Test
    @SuppressWarnings("unchecked")
    void getMovements_queriesSpecificationWithOptionalFilters() {
        StockMovement m = new StockMovement();
        m.setSku("SKU-MOV");
        m.setMovementType(StockMovementType.STOCK_RECEIVED);
        m.setQuantityDelta(5);
        m.setQuantityBefore(0);
        m.setQuantityAfter(5);

        Page<StockMovement> page = new PageImpl<>(List.of(m));
        when(movementRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        MainProductResponse resp = stockService.getMovements(null, null, null, null, 0, 20);
        assertEquals("STK-MOVEMENTS-OK", resp.getMetaData().get("SUCC-CODE"));
        assertEquals(1, ((List<?>) resp.getData().get("movements")).size());
    }

    @Test
    void parallelReads_filterOptionsDetailAndBatchedCartVerification() throws Exception {
        Category cat = new Category();
        cat.setCategoryId(1L);
        cat.setCategory("Shirts");
        cat.setIsActive(true);
        when(categoryRepository.findAll()).thenReturn(List.of(cat));
        when(stockRepository.findDistinctColors()).thenReturn(List.of("Blue", "White"));
        when(stockRepository.findDistinctSizes()).thenReturn(List.of("M", "L"));

        MainProductResponse filterResp = stockService.getFilterOptions();
        assertEquals("STK-FILTERS-OK", filterResp.getMetaData().get("SUCC-CODE"));
        assertEquals(List.of("Blue", "White"), filterResp.getData().get("colors"));
        assertEquals(List.of("M", "L"), filterResp.getData().get("sizes"));

        when(stockRepository.findInventoryDetailBySku("SKU-1"))
            .thenReturn(Collections.singletonList(buildDetailRow("SKU-1", 8, 5, "IN_STOCK")));
        when(movementRepository.findTop20BySkuOrderByCreatedAtDescMovementIdDesc("SKU-1"))
            .thenReturn(List.of());
        MainProductResponse detailResp = stockService.getSkuDetail("SKU-1");
        assertEquals("STK-DETAIL-OK", detailResp.getMetaData().get("SUCC-CODE"));

        ProductRepository productRepo = mock(ProductRepository.class);
        VariantRepository variantRepo = mock(VariantRepository.class);
        AttributeRepository attrRepo = mock(AttributeRepository.class);
        AttributeValueRepository attrValRepo = mock(AttributeValueRepository.class);
        ProductService productService = new ProductService(
            productRepo, categoryRepository, variantRepo, itemRepository, attrRepo, attrValRepo, stockRepository
        );

        when(itemRepository.findExistingSkus(any())).thenReturn(List.of("SKU-A", "SKU-B"));
        when(stockRepository.findBySkuIn(any())).thenReturn(List.of(
            buildStock(1L, 11L, "SKU-A", 10, 5),
            buildStock(2L, 12L, "SKU-B", 5, 5)
        ));
        when(attrValRepo.findPriceValuesByItemSkus(any())).thenReturn(List.of(
            new Object[] { "SKU-A", "Selling Price", "450" },
            new Object[] { "SKU-A", "Actual Price", "600" },
            new Object[] { "SKU-B", "Selling Price", "300" },
            new Object[] { "SKU-B", "Actual Price", "400" }
        ));

        CartItemRequest c1 = new CartItemRequest();
        c1.setSku("SKU-A");
        c1.setQuantity(2L);
        CartItemRequest c2 = new CartItemRequest();
        c2.setSku("SKU-B");
        c2.setQuantity(1L);
        CreatCartRequest cartReq = new CreatCartRequest();
        cartReq.setItemList(List.of(c1, c2));

        MainProductResponse cartResp = productService.internalCartVerification(cartReq);
        assertEquals("CRT-VRF-SUCC", cartResp.getMetaData().get("SUCC-CODE"));
        assertEquals("1600.0~1200.0", cartResp.getMetaData().get("CRTDATA"));
        assertEquals("2~450.0~600.0", cartResp.getData().get("SKU-A"));
        verify(itemRepository, times(1)).findExistingSkus(any());
        verify(stockRepository, times(1)).findBySkuIn(any());
        verify(attrValRepo, times(1)).findPriceValuesByItemSkus(any());

        // Parallel findValuesByItemSku check
        when(itemRepository.findItemNameBySku("SKU-A")).thenReturn(Optional.of("Linen Shirt"));
        when(attrValRepo.findValuesByItemSku("SKU-A")).thenReturn(List.<Object[]>of(
            new Object[] { 1L, "Selling Price", "450" }
        ));
        when(stockRepository.findBySku("SKU-A")).thenReturn(Optional.of(buildStock(1L, 11L, "SKU-A", 10, 5)));
        MainProductResponse skuLookup = productService.findValuesByItemSku("SKU-A");
        assertEquals("GET-ATTS-VAL-DTL", skuLookup.getMetaData().get("SUCC-CODE"));
        assertEquals("Linen Shirt", skuLookup.getData().get("itemName"));
        assertEquals(10, skuLookup.getData().get("stockQuantity"));
    }

    @Test
    void masterAttributeToStock_addUpdateDeleteAndBulkSyncsTStockAndMovement() {
        ProductRepository productRepo = mock(ProductRepository.class);
        VariantRepository variantRepo = mock(VariantRepository.class);
        AttributeRepository attrRepo = mock(AttributeRepository.class);
        AttributeValueRepository attrValRepo = mock(AttributeValueRepository.class);

        StockService syncedStockSvc = new StockService(
            stockRepository, movementRepository, itemRepository, categoryRepository, attrRepo, attrValRepo
        );
        ProductService productService = new ProductService(
            productRepo, categoryRepository, variantRepo, itemRepository, attrRepo, attrValRepo,
            stockRepository, movementRepository, syncedStockSvc
        );

        Attribute stockAttr = new Attribute();
        stockAttr.setAttributeId(5L);
        stockAttr.setName("Stock");
        stockAttr.setType("number");

        Attribute priceAttr = new Attribute();
        priceAttr.setAttributeId(6L);
        priceAttr.setName("Selling Price");
        priceAttr.setType("number");

        Item item = new Item();
        item.setItemId(100L);
        item.setVariantId(30L);
        item.setItemName("Silk Kurta");
        item.setSku("SKU-KURTA-1");

        Stock liveStock = buildStock(1L, 100L, "SKU-KURTA-1", 0, 5);

        when(itemRepository.findByItemId(100L)).thenReturn(Optional.of(item));
        when(attrRepo.findAllById(any())).thenReturn(List.of(stockAttr, priceAttr));
        when(attrValRepo.findByItemIdAndAttributeIdIn(eq(100L), any())).thenReturn(List.of());
        when(attrValRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(stockRepository.findBySkuForUpdate("SKU-KURTA-1")).thenReturn(Optional.of(liveStock));
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Add Stock = 25 + Selling Price = 799 via upsertAttributeValues
        AttributeValueRequest stockValReq = new AttributeValueRequest();
        stockValReq.setAttributeId(5L);
        stockValReq.setValue("25");
        AttributeValueRequest priceValReq = new AttributeValueRequest();
        priceValReq.setAttributeId(6L);
        priceValReq.setValue("799");

        CreateAttributeValueReq req = new CreateAttributeValueReq();
        req.setItemId("100");
        req.setValues(List.of(stockValReq, priceValReq));

        MainProductResponse addRes = productService.upsertAttributeValues(req, "admin@shop.com");
        assertEquals("SVD-ATV-DTL", addRes.getMetaData().get("SUCC-CODE"));
        assertEquals(25, liveStock.getQuantity());
        assertEquals(25, addRes.getData().get("syncedStockQuantity"));

        // 2. Update Stock attribute to 40 -> t_stock updates to 40 and logs delta +15
        AttributeValue existingAv = new AttributeValue();
        existingAv.setId(501L);
        existingAv.setItemId(100L);
        existingAv.setAttributeId(5L);
        existingAv.setValue("25");

        when(attrValRepo.findById(501L)).thenReturn(Optional.of(existingAv));
        when(attrRepo.findById(5L)).thenReturn(Optional.of(stockAttr));
        when(attrValRepo.save(any(AttributeValue.class))).thenAnswer(inv -> inv.getArgument(0));

        MainProductResponse updRes = productService.updateAttributeValueById(501L, "40", "admin@shop.com");
        assertEquals("UPD-ATV-DTL", updRes.getMetaData().get("SUCC-CODE"));
        assertEquals("40", existingAv.getValue());
        assertEquals(40, liveStock.getQuantity());

        // 3. Invalid non-numeric / negative Stock rejected
        AttributeValueRequest badReq = new AttributeValueRequest();
        badReq.setAttributeId(5L);
        badReq.setValue("-5");
        CreateAttributeValueReq badEnvelope = new CreateAttributeValueReq();
        badEnvelope.setItemId("100");
        badEnvelope.setValues(List.of(badReq));
        MainProductResponse badRes = productService.upsertAttributeValues(badEnvelope, "admin@shop.com");
        assertEquals("INV-STK-VAL", badRes.getMetaData().get("ERR-CODE"));
        assertEquals(40, liveStock.getQuantity());

        // 4. Bulk import with Stock = 12 initializes t_stock = 12 and auto-generates SKU when blank
        when(attrRepo.findAll()).thenReturn(List.of(stockAttr, priceAttr));
        when(productRepo.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setProductId(201L);
            return p;
        });
        when(variantRepo.save(any(Variant.class))).thenAnswer(inv -> {
            Variant v = inv.getArgument(0);
            v.setVariantId(301L);
            return v;
        });
        when(itemRepository.save(any(Item.class))).thenAnswer(inv -> {
            Item i = inv.getArgument(0);
            i.setItemId(401L);
            return i;
        });
        Stock bulkStock = buildStock(2L, 401L, null, 0, 5);
        when(stockRepository.findByItemId(401L)).thenReturn(Optional.of(bulkStock));

        AttributeValueRequest bulkQty = new AttributeValueRequest();
        bulkQty.setAttributeId(5L);
        bulkQty.setValue("12");
        ItemRequest bulkItem = new ItemRequest();
        bulkItem.setItemName("Bulk Item A");
        bulkItem.setAttributes(List.of(bulkQty));
        VariantRequest bulkVar = new VariantRequest();
        bulkVar.setName("Default");
        bulkVar.setStatus("active");
        bulkVar.setItems(List.of(bulkItem));
        ProductRequest bulkProd = new ProductRequest();
        bulkProd.setName("Bulk Kurta");
        bulkProd.setCategoryId(1L);
        bulkProd.setVariants(List.of(bulkVar));

        MainProductResponse bulkRes = productService.saveBulkProducts(List.of(bulkProd));
        assertEquals("BUK-PRD-SUC", bulkRes.getMetaData().get("SUCC-CODE"));
        assertEquals(12, bulkStock.getQuantity());
        assertNotNull(bulkRes.getData().get("sku"));
        assertEquals(1, bulkRes.getData().get("insertedItems"));

        // 5. Deleting Stock attribute resets t_stock back to 0
        MainProductResponse delRes = productService.deleteValue(501L);
        assertEquals("DEL-ATTR-DTL", delRes.getMetaData().get("SUCC-CODE"));
        assertEquals(0, liveStock.getQuantity());
    }

    @Test
    void billingDeductAndRestore_concurrentlyKeepsTStockAndAttributeValueInSync() throws Exception {
        AttributeRepository attrRepo = mock(AttributeRepository.class);
        AttributeValueRepository attrValRepo = mock(AttributeValueRepository.class);

        Attribute stockAttr = new Attribute();
        stockAttr.setAttributeId(5L);
        stockAttr.setName("Stock");
        stockAttr.setType("number");

        Stock shared = buildStock(1L, 10L, "SKU-SYNC", 5, 2);
        AttributeValue sharedAv = new AttributeValue();
        sharedAv.setId(88L);
        sharedAv.setItemId(10L);
        sharedAv.setAttributeId(5L);
        sharedAv.setValue("5");

        ReentrantLock rowLock = new ReentrantLock();
        ConcurrentHashMap<String, StockMovement> ledger = new ConcurrentHashMap<>();

        StockRepository syncStockRepo = mock(StockRepository.class);
        StockMovementRepository syncMovRepo = mock(StockMovementRepository.class);
        StockService syncService = new StockService(
            syncStockRepo, syncMovRepo, itemRepository, categoryRepository, attrRepo, attrValRepo
        );

        when(attrRepo.findFirstByNameIgnoreCase("Stock")).thenReturn(Optional.of(stockAttr));
        when(syncMovRepo.findByIdempotencyKeyAndMovementType(anyString(), eq(StockMovementType.SALE_DEDUCTION)))
            .thenAnswer(inv -> {
                StockMovement m = ledger.get(inv.getArgument(0));
                return m == null ? List.of() : List.of(m);
            });
        when(syncStockRepo.findBySkuForUpdate("SKU-SYNC")).thenAnswer(inv -> {
            rowLock.lock();
            return Optional.of(shared);
        });
        when(syncStockRepo.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(syncMovRepo.save(any(StockMovement.class))).thenAnswer(inv -> {
            StockMovement m = inv.getArgument(0);
            ledger.put(m.getIdempotencyKey(), m);
            return m;
        });
        when(attrValRepo.findByItemIdInAndAttributeId(any(), eq(5L))).thenReturn(List.of(sharedAv));
        when(attrValRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        // 8 concurrent billing orders for 1 unit each against Stock=5
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch gate = new CountDownLatch(1);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int idx = i;
            tasks.add(() -> {
                gate.await();
                StockDeductRequest.StockLine line = new StockDeductRequest.StockLine();
                line.setSku("SKU-SYNC");
                line.setQuantity(1);
                StockDeductRequest dReq = new StockDeductRequest();
                dReq.setOrderId(900L + idx);
                dReq.setIdempotencyKey("E2E-CONC-" + idx);
                dReq.setItems(List.of(line));
                try {
                    syncService.deductStockForOrder(dReq, "cashier@shop.com");
                    return true;
                } catch (InsufficientStockException ex) {
                    return false;
                } finally {
                    if (rowLock.isHeldByCurrentThread()) rowLock.unlock();
                }
            });
        }
        gate.countDown();
        int succeeded = 0;
        for (Future<Boolean> f : pool.invokeAll(tasks)) {
            if (Boolean.TRUE.equals(f.get())) succeeded++;
        }
        pool.shutdown();

        assertEquals(5, succeeded);
        assertEquals(0, shared.getQuantity());
        assertEquals("0", sharedAv.getValue());

        // Restore on order cancellation (2 units) -> both t_stock and t_attribute_value become 2
        when(syncMovRepo.existsByIdempotencyKeyAndSkuAndMovementType(anyString(), eq("SKU-SYNC"), eq(StockMovementType.ORDER_CANCEL_RESTORE)))
            .thenReturn(false);
        StockRestoreRequest.RestoreLine rLine = new StockRestoreRequest.RestoreLine();
        rLine.setSku("SKU-SYNC");
        rLine.setQuantity(2);
        rLine.setRestock(true);
        StockRestoreRequest rReq = new StockRestoreRequest();
        rReq.setReferenceType("ORDER_CANCEL");
        rReq.setReferenceId("900");
        rReq.setIdempotencyKey("CANCEL-900");
        rReq.setItems(List.of(rLine));

        syncService.restoreStock(rReq, "cashier@shop.com");
        if (rowLock.isHeldByCurrentThread()) rowLock.unlock();
        assertEquals(2, shared.getQuantity());
        assertEquals("2", sharedAv.getValue());
    }
}
