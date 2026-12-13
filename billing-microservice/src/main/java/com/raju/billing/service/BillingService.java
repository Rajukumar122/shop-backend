package com.raju.billing.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import jakarta.annotation.PreDestroy;

import com.raju.billing.config.ShopProperties;
import com.raju.billing.dto.BillingItemDetailsDTO;
import com.raju.billing.dto.CancelOrderRequest;
import com.raju.billing.dto.CartItemRequest;
import com.raju.billing.dto.CreatCartRequest;
import com.raju.billing.dto.CreateOrderRequest;
import com.raju.billing.dto.MainAuthResponse;
import com.raju.billing.dto.MainBillingResponse;
import com.raju.billing.dto.MainProductResponse;
import com.raju.billing.dto.OrderHeaderDTO;
import com.raju.billing.dto.OrderHistoryDTO;
import com.raju.billing.dto.PrintItemDetailsDTO;
import com.raju.billing.dto.ReturnOrderRequest;
import com.raju.billing.entity.Cart;
import com.raju.billing.entity.CartItem;
import com.raju.billing.entity.Order;
import com.raju.billing.entity.OrderReturn;
import com.raju.billing.entity.OrderReturnItem;
import com.raju.billing.entity.OrderStatus;
import com.raju.billing.exception.ForbiddenException;
import com.raju.billing.exception.InsufficientStockException;
import com.raju.billing.exception.ResourceNotFoundException;
import com.raju.billing.repository.CartItemRepository;
import com.raju.billing.repository.CartRepository;
import com.raju.billing.repository.OrderRepository;
import com.raju.billing.repository.OrderReturnItemRepository;
import com.raju.billing.repository.OrderReturnRepository;
import com.raju.billing.utility.RoleAuthHelper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;

@Service
public class BillingService {

	private static final Logger log = LoggerFactory.getLogger(BillingService.class);

	private final RestClient productClient;
	private final RestClient authClient;
	private final String internalSecret;

	private final CartRepository cartRepo;
	private final CartItemRepository cartItemRepo;
	private final OrderRepository orderRepo;
	private final OrderReturnRepository orderReturnRepo;
	private final OrderReturnItemRepository orderReturnItemRepo;

	private final ExecutorService ioExecutor = createIoExecutor();

	@Autowired(required = false)
	private ShopProperties shopProperties = new ShopProperties();

	private static ExecutorService createIoExecutor() {
		AtomicInteger counter = new AtomicInteger(1);
		return Executors.newFixedThreadPool(8, runnable -> {
			Thread t = new Thread(runnable, "billing-io-worker-" + counter.getAndIncrement());
			t.setDaemon(true);
			return t;
		});
	}

	private static RestClient buildDefaultRestClient(String baseUrl) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(5));
		factory.setReadTimeout(Duration.ofSeconds(15));
		return RestClient.builder()
			.baseUrl(baseUrl)
			.requestFactory(factory)
			.build();
	}

	@PreDestroy
	public void shutdownIoExecutor() {
		ioExecutor.shutdown();
	}

	public void setShopProperties(ShopProperties shopProperties) {
		this.shopProperties = shopProperties != null ? shopProperties : new ShopProperties();
	}

	public MainBillingResponse getShopProfile() {
		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		ShopProperties effective = shopProperties != null ? shopProperties : new ShopProperties();
		data.put("ShopProfile", effective.toMap());
		metaData.put("MESSAGE", "Shop profile loaded.");
		metaData.put("SUCC-CODE", "SHOP-PROFILE");
		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}

	@Autowired
	public BillingService(
		CartRepository cartRepo,
		CartItemRepository cartItemRepo,
		OrderRepository orderRepo,
		OrderReturnRepository orderReturnRepo,
		OrderReturnItemRepository orderReturnItemRepo,
		@Value("${product.service.url:http://localhost:8002/product}") String productServiceUrl,
		@Value("${auth.service.url:http://localhost:8001/auth}") String authServiceUrl,
		@Value("${internal.service.secret:}") String internalSecret
	) {
		this(
			cartRepo,
			cartItemRepo,
			orderRepo,
			orderReturnRepo,
			orderReturnItemRepo,
			buildDefaultRestClient(productServiceUrl),
			buildDefaultRestClient(authServiceUrl),
			internalSecret
		);
	}

	public BillingService(
		CartRepository cartRepo,
		CartItemRepository cartItemRepo,
		OrderRepository orderRepo,
		OrderReturnRepository orderReturnRepo,
		OrderReturnItemRepository orderReturnItemRepo,
		RestClient productClient,
		RestClient authClient,
		String internalSecret
	) {
		this.cartRepo = cartRepo;
		this.cartItemRepo = cartItemRepo;
		this.orderRepo = orderRepo;
		this.orderReturnRepo = orderReturnRepo;
		this.orderReturnItemRepo = orderReturnItemRepo;
		this.productClient = productClient;
		this.authClient = authClient;
		this.internalSecret = internalSecret != null ? internalSecret : "";
	}

	public MainBillingResponse findValuesByItemSku(String req) throws Exception {
		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (req != null && !req.isEmpty() && !req.isBlank()) {
			metaData.put("MESSAGE", "ITEM has been added.");
			metaData.put("SUCC-CODE", "SVD-ITEM-DTL");
			response.setMetaData(metaData);
			response.setData(data);
		} else {
			metaData.put("MESSAGE", "Invalid request or missing Item SKU.");
			metaData.put("ERR-CODE", "INV-ITEM-UPD");
			response.setMetaData(metaData);
		}
		return response;
	}

	@Transactional(rollbackOn = Exception.class)
	public MainBillingResponse createCart(CreatCartRequest req) throws Exception {
		MainBillingResponse response = new MainBillingResponse();
		MainProductResponse productResponse;
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (req != null && null != req.getItemList() && !req.getItemList().isEmpty()) {
			try {
				log.info("➡️ Calling product service for request: {}", req);
				productResponse = productClient.post()
						.uri("/internal/cartVerification")
						.header("X-Internal-Secret", internalSecret)
						.body(req)
						.retrieve()
						.body(MainProductResponse.class);
				log.info("⬅️ Product service responded: {}", productResponse);
			} catch (Exception e) {
				log.error("❌ Product service unavailable for request: {}", req, e);
				throw new RuntimeException("Product service unavailable", e);
			}

			if (null == productResponse || null == productResponse.getMetaData()) {
				throw new RuntimeException("No response from product Service for req " + req);
			}

			Map<String, Object> productData = productResponse.getData();
			Map<String, Object> productMeta = productResponse.getMetaData();

			Object errCode = productMeta.get("ERR-CODE");
			if (errCode != null) {
				String errMsg = String.valueOf(productMeta.getOrDefault("MESSAGE", "Cart verification failed."));
				if ("INSUFFICIENT-STOCK".equals(String.valueOf(errCode))) {
					throw new InsufficientStockException(errMsg);
				}
				throw new IllegalArgumentException(errMsg);
			}

			if (null == productData) {
				throw new RuntimeException("No cart data returned from product Service.");
			}

			if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
				Optional<Cart> idempotencyKey = cartRepo.findByIdempotencyKey(req.getIdempotencyKey());
				if (idempotencyKey.isPresent()
						&& idempotencyKey.get().getIdempotencyKey() != null
						&& req.getIdempotencyKey().equalsIgnoreCase(idempotencyKey.get().getIdempotencyKey())) {

					List<CartItem> prevListCartItems = cartItemRepo.findByCartId(idempotencyKey.get().getCartId());

					if (hasCartChanged(req.getItemList(), prevListCartItems)) {
						Map<String, CartItem> existingMap = prevListCartItems.stream()
								.collect(Collectors.toMap(CartItem::getItemsku, Function.identity()));

						List<CartItem> finalCartItems = new ArrayList<>();
						String cartData = (String) productMeta.get("CRTDATA");
						String[] cartDataValue = cartData.split("~");

						Cart existingCart = idempotencyKey.get();
						existingCart.setTotalAmount(BigDecimal.valueOf(Double.valueOf(cartDataValue[0])));
						existingCart.setSellingAmount(BigDecimal.valueOf(Double.valueOf(cartDataValue[1])));
						Cart savedCart = cartRepo.save(existingCart);

						for (String sku : productData.keySet()) {
							String value = (String) productData.get(sku);
							if (sku != null && !sku.isBlank() && value != null && !value.isBlank()) {
								String[] valueData = value.split("~");
								Long newQty = Long.valueOf(valueData[0]);
								BigDecimal newSellingPrice = BigDecimal.valueOf(Double.valueOf(valueData[1]));
								BigDecimal newActualPrice = BigDecimal.valueOf(Double.valueOf(valueData[2]));

								CartItem cartItem = existingMap.get(sku);
								if (cartItem != null) {
									cartItem.setQuantity(newQty);
									cartItem.setSellingPrice(newSellingPrice);
									cartItem.setActualPrice(newActualPrice);
								} else {
									cartItem = new CartItem();
									cartItem.setItemsku(sku);
									cartItem.setQuantity(newQty);
									cartItem.setSellingPrice(newSellingPrice);
									cartItem.setActualPrice(newActualPrice);
									cartItem.setCartId(idempotencyKey.get().getCartId());
								}
								finalCartItems.add(cartItem);
							}
						}

						List<CartItem> savedCartItemList = cartItemRepo.saveAll(finalCartItems);
						Set<String> newSkus = productData.keySet();
						for (CartItem oldItem : prevListCartItems) {
							if (!newSkus.contains(oldItem.getItemsku())) {
								cartItemRepo.delete(oldItem);
							}
						}
						if (savedCartItemList.isEmpty()) {
							cartRepo.delete(savedCart);
						}
						data.put("Cart", savedCart);
						data.put("Item", savedCartItemList);
						metaData.put("MESSAGE", "Cart updated successfully with new changes.");
						metaData.put("SUCC-CODE", "CART-UPDATED");
					} else {
						data.put("Cart", idempotencyKey.get());
						metaData.put("MESSAGE", "Cart already exists. No changes detected.");
						metaData.put("ERR-CODE", "CART-EXISTS");
					}
					response.setData(data);
					response.setMetaData(metaData);
					return response;
				}
			}

			String cartData = (String) productMeta.get("CRTDATA");
			String[] cartDataValue = cartData.split("~");

			Cart cart = new Cart();
			cart.setTotalAmount(BigDecimal.valueOf(Double.valueOf(cartDataValue[0])));
			cart.setSellingAmount(BigDecimal.valueOf(Double.valueOf(cartDataValue[1])));
			cart.setIdempotencyKey(req.getIdempotencyKey());
			Cart savedCart = cartRepo.save(cart);

			List<CartItem> cartItemList = new ArrayList<>();
			for (String key : productData.keySet()) {
				String value = (String) productData.get(key);
				if (null != key && !key.isBlank() && null != value && !value.isEmpty()) {
					String[] valueData = value.split("~");
					CartItem cartItem = new CartItem();
					cartItem.setItemsku(key);
					cartItem.setQuantity(Long.valueOf(valueData[0]));
					cartItem.setSellingPrice(BigDecimal.valueOf(Double.valueOf(valueData[1])));
					cartItem.setActualPrice(BigDecimal.valueOf(Double.valueOf(valueData[2])));
					cartItem.setCartId(savedCart.getCartId());
					cartItemList.add(cartItem);
				}
			}
			List<CartItem> savedCartItemList = cartItemRepo.saveAll(cartItemList);

			data.put("Cart", savedCart);
			data.put("Item", savedCartItemList);

			metaData.put("MESSAGE", "Cart Item has been Saved.");
			metaData.put("SUCC-CODE", "SVD-CRT-DTL");
			response.setMetaData(metaData);
			response.setData(data);
		} else {
			metaData.put("MESSAGE", "Invalid request or missing Cart Item.");
			metaData.put("ERR-CODE", "INV-CRT-UPD");
			response.setMetaData(metaData);
		}

		return response;
	}

	@Transactional(rollbackOn = Exception.class)
	public MainBillingResponse createOrder(CreateOrderRequest req, HttpServletRequest request) {
		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (req == null) {
			metaData.put("MESSAGE", "Invalid request or missing Order data.");
			metaData.put("ERR-CODE", "INV-ORD-DTL");
			response.setMetaData(metaData);
			return response;
		}

		if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
			Optional<Order> existingOrder = orderRepo.findByIdempotencyKey(req.getIdempotencyKey());
			if (existingOrder.isPresent()) {
				metaData.put("MESSAGE", "Order has been already Generated.");
				metaData.put("ERR-CODE", "DUP-CRT-UPD");
				response.setMetaData(metaData);
				return response;
			}
		}

		String createdByUserId = (String) request.getAttribute("userId");
		String actor = RoleAuthHelper.resolveActor(request);
		req.getUser().setCreatedBy(createdByUserId);

		CompletableFuture<List<CartItem>> cartItemsFuture = CompletableFuture.supplyAsync(
				() -> cartItemRepo.findByCartId(req.getCartId()), ioExecutor);

		CompletableFuture<MainAuthResponse> authFuture = CompletableFuture.supplyAsync(() -> {
			log.info("➡️ Calling auth service for customer profile: {}", req.getUser());
			return authClient.post()
					.uri("/internal/user/profile")
					.header("X-Internal-Secret", internalSecret)
					.body(req.getUser())
					.retrieve()
					.body(MainAuthResponse.class);
		}, ioExecutor);

		List<CartItem> cartItems;
		try {
			cartItems = cartItemsFuture.get(15, TimeUnit.SECONDS);
		} catch (Exception e) {
			authFuture.cancel(false);
			Throwable cause = (e instanceof CompletionException || e instanceof ExecutionException) && e.getCause() != null
					? e.getCause()
					: e;
			if (cause instanceof RuntimeException re) throw re;
			throw new RuntimeException("Failed to load cart items for cart #" + req.getCartId(), cause);
		}

		if (cartItems == null || cartItems.isEmpty()) {
			authFuture.cancel(false);
			throw new IllegalStateException("Cannot create order for empty or missing cart #" + req.getCartId());
		}

		MainAuthResponse authResponse;
		try {
			authResponse = authFuture.get(15, TimeUnit.SECONDS);
			log.info("⬅️ Auth service responded: {}", authResponse);
		} catch (Exception e) {
			Throwable cause = (e instanceof CompletionException || e instanceof ExecutionException) && e.getCause() != null
					? e.getCause()
					: e;
			log.error("❌ Auth service unavailable for request: {}", req.getUser(), cause);
			throw new RuntimeException("Auth service unavailable", cause);
		}

		if (null == authResponse || null == authResponse.getData() || null == authResponse.getMetaData()) {
			throw new RuntimeException("No response from auth Service for req " + req);
		}

		String userId = String.valueOf(authResponse.getData().get("UserId"));

		Order order = new Order();
		order.setCartId(req.getCartId());
		order.setPaymantMode(req.getPaymentMode().substring(0, 1));
		order.setOnline(req.getOnline());
		order.setCash(req.getCash());
		order.setUserId(Long.valueOf(userId));
		order.setIdempotencyKey(req.getIdempotencyKey());
		order.setStatus(OrderStatus.CONFIRMED.name());
		order.setStockDeducted(false);
		order.setCreatedBy(createdByUserId != null && !createdByUserId.isBlank() ? createdByUserId : actor);
		order.setUpdatedBy(actor);

		Order saved = orderRepo.save(order);

		deductInventoryForOrder(saved, cartItems, req.getIdempotencyKey(), actor);

		saved.setStockDeducted(true);
		saved = orderRepo.save(saved);

		data.put("ORDER", saved);
		metaData.put("MESSAGE", "ORDER has been Saved.");
		metaData.put("SUCC-CODE", "SVD-ORD-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	@Transactional(rollbackOn = Exception.class)
	public MainBillingResponse cancelOrder(Long orderId, CancelOrderRequest req, HttpServletRequest request) {
		String actor = RoleAuthHelper.resolveActor(request);
		Order order = orderRepo.findByIdForUpdate(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

		if (OrderStatus.CANCELLED.name().equalsIgnoreCase(order.getStatus())) {
			throw new IllegalStateException("Order OD" + orderId + " is already cancelled.");
		}
		if (OrderStatus.RETURNED.name().equalsIgnoreCase(order.getStatus())
				|| OrderStatus.PARTIAL_RETURN.name().equalsIgnoreCase(order.getStatus())) {
			throw new IllegalStateException("Order OD" + orderId + " has returned items and cannot be cancelled.");
		}

		String reason = (req != null && StringUtils.hasText(req.getReason()))
				? req.getReason().trim()
				: "Order cancelled at POS";

		if (Boolean.TRUE.equals(order.getStockDeducted())) {
			List<CartItem> cartItems = cartItemRepo.findByCartId(order.getCartId());
			if (cartItems != null && !cartItems.isEmpty()) {
				List<Map<String, Object>> lines = cartItems.stream().map(ci -> {
					Map<String, Object> line = new HashMap<>();
					line.put("sku", ci.getItemsku());
					line.put("quantity", ci.getQuantity().intValue());
					line.put("restock", true);
					return line;
				}).toList();

				String idempKey = (req != null && StringUtils.hasText(req.getIdempotencyKey()))
						? req.getIdempotencyKey().trim()
						: "CANCEL-" + orderId;

				restoreInventory("ORDER_CANCEL", String.valueOf(orderId), idempKey, reason, lines, actor);
			}
		}

		order.setStatus(OrderStatus.CANCELLED.name());
		order.setCancelledAt(LocalDateTime.now());
		order.setCancelledBy(actor);
		order.setCancelReason(reason);
		order.setUpdatedBy(actor);
		Order updated = orderRepo.save(order);

		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		data.put("ORDER", updated);
		metaData.put("MESSAGE", "Order OD" + orderId + " cancelled and inventory restored.");
		metaData.put("SUCC-CODE", "ORD-CANCELLED");
		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}

	@Transactional(rollbackOn = Exception.class)
	public MainBillingResponse returnOrderItems(Long orderId, ReturnOrderRequest req, HttpServletRequest request) {
		String actor = RoleAuthHelper.resolveActor(request);
		Order order = orderRepo.findByIdForUpdate(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

		if (OrderStatus.CANCELLED.name().equalsIgnoreCase(order.getStatus())) {
			throw new IllegalStateException("Cancelled order OD" + orderId + " cannot be returned.");
		}
		if (OrderStatus.RETURNED.name().equalsIgnoreCase(order.getStatus())) {
			throw new IllegalStateException("Order OD" + orderId + " has already been fully returned.");
		}

		if (StringUtils.hasText(req.getIdempotencyKey())) {
			Optional<OrderReturn> existingReturn = orderReturnRepo.findByIdempotencyKey(req.getIdempotencyKey().trim());
			if (existingReturn.isPresent()) {
				MainBillingResponse replay = new MainBillingResponse();
				Map<String, Object> data = new HashMap<>();
				Map<String, Object> meta = new HashMap<>();
				data.put("RETURN", existingReturn.get());
				data.put("ORDER", order);
				meta.put("MESSAGE", "Return already processed for this idempotency key.");
				meta.put("SUCC-CODE", "ORD-RETURN-REPLAY");
				replay.setData(data);
				replay.setMetaData(meta);
				return replay;
			}
		}

		List<CartItem> purchasedItems = cartItemRepo.findByCartId(order.getCartId());
		Map<String, Integer> purchasedBySku = purchasedItems.stream()
				.collect(Collectors.toMap(CartItem::getItemsku, ci -> ci.getQuantity().intValue(), Integer::sum));

		List<OrderReturnItem> priorReturns = orderReturnItemRepo.findByOrderId(orderId);
		Map<String, Integer> returnedBySku = priorReturns.stream()
				.collect(Collectors.toMap(OrderReturnItem::getSku, OrderReturnItem::getQuantity, Integer::sum));

		Map<String, Integer> requestedTotalBySku = new HashMap<>();
		for (ReturnOrderRequest.ReturnItemLine line : req.getItems()) {
			String sku = line.getSku().trim();
			if (!purchasedBySku.containsKey(sku)) {
				throw new IllegalArgumentException("SKU " + sku + " was not part of order OD" + orderId);
			}
			requestedTotalBySku.merge(sku, line.getQuantity(), Integer::sum);
		}

		for (Map.Entry<String, Integer> entry : requestedTotalBySku.entrySet()) {
			String sku = entry.getKey();
			int purchased = purchasedBySku.getOrDefault(sku, 0);
			int alreadyReturned = returnedBySku.getOrDefault(sku, 0);
			int remaining = purchased - alreadyReturned;
			if (entry.getValue() > remaining) {
				throw new IllegalArgumentException(
						"Return quantity (" + entry.getValue() + ") exceeds remaining returnable quantity ("
						+ remaining + ") for SKU " + sku
				);
			}
		}

		OrderReturn orderReturn = new OrderReturn();
		orderReturn.setOrderId(orderId);
		orderReturn.setIdempotencyKey(StringUtils.hasText(req.getIdempotencyKey()) ? req.getIdempotencyKey().trim() : null);
		orderReturn.setReason(req.getReason().trim());
		orderReturn.setCreatedBy(actor);
		OrderReturn savedReturn = orderReturnRepo.save(orderReturn);

		List<OrderReturnItem> savedReturnItems = new ArrayList<>();
		List<Map<String, Object>> restoreLines = new ArrayList<>();

		for (ReturnOrderRequest.ReturnItemLine line : req.getItems()) {
			String sku = line.getSku().trim();
			OrderReturnItem item = new OrderReturnItem();
			item.setReturnId(savedReturn.getReturnId());
			item.setOrderId(orderId);
			item.setSku(sku);
			item.setQuantity(line.getQuantity());
			item.setRestockable(line.isRestockable());
			savedReturnItems.add(orderReturnItemRepo.save(item));

			Map<String, Object> restoreLine = new HashMap<>();
			restoreLine.put("sku", sku);
			restoreLine.put("quantity", line.getQuantity());
			restoreLine.put("restock", line.isRestockable());
			restoreLines.add(restoreLine);

			returnedBySku.merge(sku, line.getQuantity(), Integer::sum);
		}

		String restoreIdempKey = StringUtils.hasText(req.getIdempotencyKey())
				? "RETURN-" + req.getIdempotencyKey().trim()
				: "RETURN-" + savedReturn.getReturnId();

		restoreInventory("ORDER_RETURN", String.valueOf(orderId), restoreIdempKey, req.getReason().trim(), restoreLines, actor);

		boolean allReturned = purchasedBySku.entrySet().stream()
				.allMatch(e -> returnedBySku.getOrDefault(e.getKey(), 0) >= e.getValue());
		order.setStatus(allReturned ? OrderStatus.RETURNED.name() : OrderStatus.PARTIAL_RETURN.name());
		order.setUpdatedBy(actor);
		Order updatedOrder = orderRepo.save(order);

		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		data.put("RETURN", savedReturn);
		data.put("RETURN_ITEMS", savedReturnItems);
		data.put("ORDER", updatedOrder);
		metaData.put("MESSAGE", "Return processed for order OD" + orderId + ".");
		metaData.put("SUCC-CODE", "ORD-RETURNED");
		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}

	private void deductInventoryForOrder(Order order, List<CartItem> cartItems, String idempotencyKey, String actor) {
		List<Map<String, Object>> lines = cartItems.stream().map(ci -> {
			Map<String, Object> line = new HashMap<>();
			line.put("sku", ci.getItemsku());
			line.put("quantity", ci.getQuantity().intValue());
			return line;
		}).toList();

		Map<String, Object> payload = new HashMap<>();
		payload.put("orderId", order.getOrderId());
		payload.put("idempotencyKey", StringUtils.hasText(idempotencyKey) ? idempotencyKey : "ORDER-" + order.getOrderId());
		payload.put("items", lines);

		try {
			MainProductResponse productResp = productClient.post()
					.uri("/internal/stock/deduct")
					.header("X-Internal-Secret", internalSecret)
					.header("X-User-Email", actor)
					.body(payload)
					.retrieve()
					.body(MainProductResponse.class);

			if (productResp != null && productResp.getMetaData() != null
					&& productResp.getMetaData().get("ERR-CODE") != null) {
				String msg = String.valueOf(productResp.getMetaData().getOrDefault("MESSAGE", "Stock deduction failed"));
				throw new InsufficientStockException(msg);
			}
		} catch (RestClientResponseException ex) {
			MainProductResponse errBody = null;
			try {
				errBody = ex.getResponseBodyAs(MainProductResponse.class);
			} catch (Exception ignored) {
			}
			String msg = (errBody != null && errBody.getMetaData() != null && errBody.getMetaData().get("MESSAGE") != null)
					? String.valueOf(errBody.getMetaData().get("MESSAGE"))
					: ("Stock deduction failed: HTTP " + ex.getStatusCode().value());
			if (ex.getStatusCode().value() == 409) {
				throw new InsufficientStockException(msg);
			}
			throw new IllegalStateException(msg, ex);
		}
	}

	private void restoreInventory(
		String referenceType,
		String referenceId,
		String idempotencyKey,
		String reason,
		List<Map<String, Object>> lines,
		String actor
	) {
		Map<String, Object> payload = new HashMap<>();
		payload.put("referenceType", referenceType);
		payload.put("referenceId", referenceId);
		payload.put("idempotencyKey", idempotencyKey);
		payload.put("reason", reason);
		payload.put("items", lines);

		try {
			MainProductResponse resp = productClient.post()
					.uri("/internal/stock/restore")
					.header("X-Internal-Secret", internalSecret)
					.header("X-User-Email", actor)
					.body(payload)
					.retrieve()
					.body(MainProductResponse.class);

			if (resp != null && resp.getMetaData() != null && resp.getMetaData().get("ERR-CODE") != null) {
				throw new IllegalStateException(String.valueOf(resp.getMetaData().getOrDefault("MESSAGE", "Stock restoration failed")));
			}
		} catch (RestClientResponseException ex) {
			throw new IllegalStateException("Failed to restore inventory: HTTP " + ex.getStatusCode().value(), ex);
		}
	}

	private boolean hasCartChanged(List<CartItemRequest> items, List<CartItem> prevItems) {
		if (items.size() != prevItems.size())
			return true;

		for (CartItemRequest item : items) {
			CartItem prevItem = prevItems.stream()
					.filter(p -> p.getItemsku().equals(item.getSku()))
					.findFirst()
					.orElse(null);

			if (prevItem == null || !Objects.equals(prevItem.getQuantity(), item.getQuantity())) {
				return true;
			}
		}
		return false;
	}

	public MainBillingResponse printBillingItemDetails(Long orderId) {
		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		try {
			CompletableFuture<List<PrintItemDetailsDTO>> itemsFuture = CompletableFuture.supplyAsync(() -> {
				List<BillingItemDetailsDTO> printDataList = orderRepo.printBillingItemDetails(orderId);
				List<PrintItemDetailsDTO> printItemList = new ArrayList<>();

				if (printDataList != null && !printDataList.isEmpty()) {
					for (BillingItemDetailsDTO dto : printDataList) {
						PrintItemDetailsDTO printItem = new PrintItemDetailsDTO();
						if (StringUtils.hasText(dto.getSku()))
							printItem.setSku(dto.getSku());
						if (StringUtils.hasText(dto.getItemName()))
							printItem.setItemName(dto.getItemName());
						if (StringUtils.hasText(dto.getColor()))
							printItem.setColor(dto.getColor());
						if (StringUtils.hasText(dto.getSize()))
							printItem.setSize(dto.getSize());
						if (dto.getActualPrice() != null)
							printItem.setActualPrice(new BigDecimal(dto.getActualPrice()));
						if (dto.getSellingPrice() != null)
							printItem.setSellingPrice(new BigDecimal(dto.getSellingPrice()));
						if (dto.getQuantity() != null)
							printItem.setQuantity(dto.getQuantity());
						printItemList.add(printItem);
					}
				}
				return printItemList;
			}, ioExecutor);

			CompletableFuture<OrderHeaderDTO> headerFuture = CompletableFuture.supplyAsync(() -> {
				return orderRepo.fetchOrderHeader(orderId);
			}, ioExecutor);

			CompletableFuture<String> addressFuture = CompletableFuture.supplyAsync(() -> {
				try {
					return orderRepo.findCustomerAddressByOrderId(orderId);
				} catch (Exception ex) {
					log.debug("Customer address lookup skipped for orderId={}: {}", orderId, ex.getMessage());
					return null;
				}
			}, ioExecutor);

			CompletableFuture<String> billedByFuture = CompletableFuture.supplyAsync(() -> {
				try {
					return orderRepo.findCreatedByOrderId(orderId);
				} catch (Exception ex) {
					log.debug("Created-by lookup skipped for orderId={}: {}", orderId, ex.getMessage());
					return null;
				}
			}, ioExecutor);

			CompletableFuture.allOf(itemsFuture, headerFuture, addressFuture, billedByFuture).get(10, TimeUnit.SECONDS);
			List<PrintItemDetailsDTO> printItemList = itemsFuture.get();
			OrderHeaderDTO header = headerFuture.get();
			String customerAddress = addressFuture.get();
			String billedBy = billedByFuture.get();
			if (header != null) {
				if (StringUtils.hasText(customerAddress) && !StringUtils.hasText(header.getCustomerAddress())) {
					header.setCustomerAddress(customerAddress.trim());
				}
				if (StringUtils.hasText(billedBy) && !StringUtils.hasText(header.getBilledBy())) {
					header.setBilledBy(billedBy.trim());
				}
			}

			ShopProperties effectiveShop = shopProperties != null ? shopProperties : new ShopProperties();
			data.put("PrintPageData", printItemList);
			data.put("OrderHeader", header);
			data.put("ShopProfile", effectiveShop.toMap());
			metaData.put("MESSAGE", "Order details fetched successfully.");
			metaData.put("SUCC-CODE", "ORDER-FOUND");
		} catch (Exception e) {
			log.error("❌ Error while fetching order details", e);
			metaData.put("MESSAGE", "Error fetching order details.");
			metaData.put("ERR-CODE", "ORDER-ERROR");
		}

		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}

	public MainBillingResponse showMyBilling(String userEmail, String userId) {
		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		try {
			List<OrderHistoryDTO> orderHistory = orderRepo.fetchOrderHistory(userEmail, userId);
			data.put("orderHistory", orderHistory);

			if (orderHistory != null && !orderHistory.isEmpty()) {
				metaData.put("MESSAGE", "Order history fetched successfully.");
				metaData.put("SUCC-CODE", "ORDER-HISTORY-FOUND");
			} else {
				metaData.put("MESSAGE", "No orders found.");
				metaData.put("SUCC-CODE", "NO-ORDERS-FOUND");
			}
		} catch (Exception e) {
			log.error("❌ Error while fetching order history", e);
			metaData.put("MESSAGE", "Error fetching order history.");
			metaData.put("ERR-CODE", "ORDER-HISTORY-ERROR");
		}

		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}

	public MainBillingResponse getTodaySalesSummary(String userEmail, String userId) {
		return getTodaySalesSummary(userEmail, userId, false, Clock.system(ZoneId.of("Asia/Kolkata")));
	}

	public MainBillingResponse getTodaySalesSummary(String userEmail, String userId, boolean isAdmin) {
		return getTodaySalesSummary(userEmail, userId, isAdmin, Clock.system(ZoneId.of("Asia/Kolkata")));
	}

	public MainBillingResponse getTodaySalesSummary(String userEmail, String userId, Clock clock) {
		return getTodaySalesSummary(userEmail, userId, false, clock);
	}

	public MainBillingResponse getTodaySalesSummary(String userEmail, String userId, boolean isAdmin, Clock clock) {
		String emailNorm = userEmail != null ? userEmail.trim().toLowerCase() : "";
		String userIdNorm = userId != null ? userId.trim().toLowerCase() : "";
		if (!isAdmin && emailNorm.isEmpty() && userIdNorm.isEmpty()) {
			throw new ForbiddenException("Authenticated user identity is required to view personal sales summary.");
		}

		MainBillingResponse response = new MainBillingResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		LocalDate todayIst = LocalDate.now(clock);
		LocalDateTime startOfDay = todayIst.atStartOfDay();
		LocalDateTime endOfDay = todayIst.plusDays(1).atStartOfDay();

		BigDecimal cashSales = BigDecimal.ZERO;
		BigDecimal onlineSales = BigDecimal.ZERO;
		BigDecimal totalSales = BigDecimal.ZERO;
		long orderCount = 0L;

		List<Object[]> rows = isAdmin
				? orderRepo.fetchAllTodaySalesSummary(startOfDay, endOfDay)
				: orderRepo.fetchTodaySalesSummary(startOfDay, endOfDay, emailNorm, userIdNorm);
		if (rows != null && !rows.isEmpty()) {
			Object[] row = rows.get(0);
			if (row != null && row.length >= 4) {
				cashSales = toBigDecimal(row[0]);
				onlineSales = toBigDecimal(row[1]);
				totalSales = cashSales.add(onlineSales);
				orderCount = row[3] != null ? ((Number) row[3]).longValue() : 0L;
			}
		}

		data.put("todayCashSales", cashSales);
		data.put("todayOnlineSales", onlineSales);
		data.put("todayTotalSales", totalSales);
		data.put("todayOrderCount", orderCount);
		data.put("date", todayIst.toString());
		data.put("timezone", "Asia/Kolkata");
		data.put("scope", isAdmin ? "ALL_STORE" : "CASHIER_ACCOUNT");
		data.put("scopeLabel", isAdmin ? "All Store Counters" : "Your Account");
		data.put("user", isAdmin ? "ALL" : (!emailNorm.isEmpty() ? emailNorm : userIdNorm));

		metaData.put("MESSAGE", isAdmin
				? "Today's total store sales summary fetched successfully."
				: "Today's sales summary fetched successfully.");
		metaData.put("SUCC-CODE", "TODAY-SALES-FOUND");

		response.setData(data);
		response.setMetaData(metaData);
		return response;
	}

	private static BigDecimal toBigDecimal(Object value) {
		if (value == null) return BigDecimal.ZERO;
		if (value instanceof BigDecimal bd) return bd;
		return new BigDecimal(String.valueOf(value));
	}
}
