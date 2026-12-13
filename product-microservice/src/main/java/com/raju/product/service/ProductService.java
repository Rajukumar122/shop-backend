package com.raju.product.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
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
import org.springframework.stereotype.Service;

import com.raju.product.entity.Attribute;
import com.raju.product.entity.AttributeValue;
import com.raju.product.entity.Category;
import com.raju.product.entity.Item;
import com.raju.product.entity.Product;
import com.raju.product.entity.Stock;
import com.raju.product.entity.StockMovement;
import com.raju.product.entity.StockMovementType;
import com.raju.product.entity.Variant;
import com.raju.product.repository.AttributeRepository;
import com.raju.product.repository.AttributeValueRepository;
import com.raju.product.repository.CategoryRepository;
import com.raju.product.repository.ItemRepository;
import com.raju.product.repository.ProductRepository;
import com.raju.product.repository.StockMovementRepository;
import com.raju.product.repository.StockRepository;
import com.raju.product.repository.VariantRepository;
import com.raju.product.utility.ProductUtil;

import jakarta.transaction.Transactional;

import com.raju.product.dto.AttributeAndValue;
import com.raju.product.dto.AttributeValueRequest;
import com.raju.product.dto.CartItemRequest;
import com.raju.product.dto.CreatCartRequest;
import com.raju.product.dto.CreateAttributeReq;
import com.raju.product.dto.CreateAttributeValueReq;
import com.raju.product.dto.CreateItemRequest;
import com.raju.product.dto.CreateProductRequest;
import com.raju.product.dto.CreateVariantRequest;
import com.raju.product.dto.ItemRequest;
import com.raju.product.dto.MainProductResponse;
import com.raju.product.dto.ProductRequest;
import com.raju.product.dto.VariantRequest;

@Service
public class ProductService {
	
	private static final Logger log = LoggerFactory.getLogger(ProductService.class);
	private final CategoryRepository catRepo;
	private final ProductRepository productRepo;
	private final VariantRepository variantRepo;
	private final ItemRepository itemRepo;
	private final AttributeRepository attributeRepository;
	private final AttributeValueRepository attributeValueRepository;
	private final StockRepository stockRepository;
	private final StockMovementRepository stockMovementRepository;
	private final StockService stockService;
	private final ExecutorService readExecutor = createReadExecutor();

	private static ExecutorService createReadExecutor() {
		AtomicInteger counter = new AtomicInteger(1);
		return Executors.newFixedThreadPool(8, runnable -> {
			Thread t = new Thread(runnable, "product-read-worker-" + counter.getAndIncrement());
			t.setDaemon(true);
			return t;
		});
	}

	@PreDestroy
	public void shutdownReadExecutor() {
		readExecutor.shutdown();
	}

	public ProductService(ProductRepository productRepo, CategoryRepository catRepo, VariantRepository variantRepo, ItemRepository itemRepo, AttributeRepository attributeRepository, AttributeValueRepository attributeValueRepository, StockRepository stockRepository) {
		this(productRepo, catRepo, variantRepo, itemRepo, attributeRepository, attributeValueRepository, stockRepository, null, null);
	}

	@Autowired
	public ProductService(
		ProductRepository productRepo,
		CategoryRepository catRepo,
		VariantRepository variantRepo,
		ItemRepository itemRepo,
		AttributeRepository attributeRepository,
		AttributeValueRepository attributeValueRepository,
		StockRepository stockRepository,
		StockMovementRepository stockMovementRepository,
		StockService stockService
	) {
		this.catRepo = catRepo;
		this.productRepo = productRepo;
		this.variantRepo = variantRepo;
		this.itemRepo = itemRepo;
		this.attributeRepository = attributeRepository;
		this.attributeValueRepository = attributeValueRepository;
		this.stockRepository = stockRepository;
		this.stockMovementRepository = stockMovementRepository;
		this.stockService = stockService;
	}

//	public MainProductResponse createProduct(CreateProductRequest req) {
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//
//		if (null == req || null == req.getCategoryId() || null == req.getName() || null == req.getDescription()
//				|| req.getName().isEmpty() || req.getDescription().isEmpty()) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-CAT-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//		
//		// For validation
//		List<Product> optional = productRepo.findProductByCategory(req.getCategoryId(),req.getName());
//
//		if (null != optional && !optional.isEmpty()) {
//			metaData.put("MESSAGE",
//					"This Product is already present, Either update value or take another Product.");
//			metaData.put("ERR-CODE", "VAL-PRD-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		Product product = new Product();
//		product.setCategoryId(req.getCategoryId());
//		product.setCreatedBy("SYSTEM");
//		product.setDescription(req.getDescription());
//		product.setName(req.getName());
//		Product saved = productRepo.save(product);
//
//		data.put("Product", saved);
//
//		metaData.put("MESSAGE", "Product has been saved.");
//		metaData.put("SUCC-CODE", "SVD-PRD-DTL");
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
	
	public MainProductResponse createProduct(CreateProductRequest req) {
	    log.info("➡️ Entering createProduct with request: {}", req);

	    MainProductResponse response = new MainProductResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    if (null == req || null == req.getCategoryId() || null == req.getName() || null == req.getDescription()
	            || req.getName().isEmpty() || req.getDescription().isEmpty()) {
	        metaData.put("MESSAGE", "Please fill all the necessary details.");
	        metaData.put("ERR-CODE", "EMPT-CAT-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: Missing categoryId, name or description in request: {}", req);
	        return response;
	    }

	    // For validation
	    List<Product> optional = productRepo.findProductByCategory(req.getCategoryId(), req.getName());
	    log.debug("Validation check: Found {} products with categoryId {} and name '{}'",
	              (optional != null ? optional.size() : 0), req.getCategoryId(), req.getName());

	    if (null != optional && !optional.isEmpty()) {
	        metaData.put("MESSAGE", "This Product is already present, Either update value or take another Product.");
	        metaData.put("ERR-CODE", "VAL-PRD-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Duplicate product found for categoryId {} and name '{}'", req.getCategoryId(), req.getName());
	        return response;
	    }

	    Product product = new Product();
	    product.setCategoryId(req.getCategoryId());
	    product.setCreatedBy("SYSTEM");
	    product.setDescription(req.getDescription());
	    product.setName(req.getName());

	    Product saved = productRepo.save(product);
	    log.info("✅ Product saved successfully with ID: {}", saved.getProductId());

	    data.put("Product", saved);

	    metaData.put("MESSAGE", "Product has been saved.");
	    metaData.put("SUCC-CODE", "SVD-PRD-DTL");
	    response.setMetaData(metaData);
	    response.setData(data);

	    log.info("⬅️ Returning response from createProduct: {}", response);
	    return response;
	}

	
	
	public MainProductResponse deleteProduct(Long productId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> metaData = new HashMap<>();

		if (null == productId) {
			metaData.put("MESSAGE", "Please provide product ID.");
			metaData.put("ERR-CODE", "INV-CAT-ID");
			response.setMetaData(metaData);
			return response;
		}

		try {
			
			List<Variant> variant = variantRepo.findVariantByProduct(productId);
			if(!variant.isEmpty()) {
				metaData.put("MESSAGE", "Product have invested multiple Variant value, so YOU need to delete all the associated Variant.");
				metaData.put("ERR-CODE", "VAD-PRD-FOUND");
				response.setMetaData(metaData);
				return response;
			}
			
			Optional<Product> optional = productRepo.findById(productId);

			if (optional.isEmpty()) {
				metaData.put("MESSAGE", "Product not found.");
				metaData.put("ERR-CODE", "CAT-NOT-FOUND");
				response.setMetaData(metaData);
				return response;
			}

			productRepo.deleteById(productId);

			metaData.put("MESSAGE", "Product has been deleted successfully.");
			metaData.put("SUCC-CODE", "DEL-CAT-DTL");
			response.setMetaData(metaData);

			return response;
		} catch (Exception e) {
			metaData.put("MESSAGE", "Error deleting product: " + e.getMessage());
			metaData.put("ERR-CODE", "DEL-CAT-ERR");
			response.setMetaData(metaData);
			return response;
		}
	}
	
	

	public MainProductResponse getProduct(Long productId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == productId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}
		Optional<Product> optional = productRepo.findByProductId(productId);

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Product Not Found");
			metaData.put("SUCC-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Product", optional.get());

		metaData.put("MESSAGE", "Product has been found.");
		metaData.put("SUCC-CODE", "GET-PRD-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}
	
	public MainProductResponse getProductOnTheBasisOfCategory(Long categoryId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == categoryId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}
		List<Product> optional = productRepo.findByCategoryId(categoryId);

		if (null == optional || optional.isEmpty()) {
			metaData.put("MESSAGE", "Products Not Found in this category");
			metaData.put("SUCC-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Product", optional);

		metaData.put("MESSAGE", "Products have been found.");
		metaData.put("SUCC-CODE", "GET-PRD-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse getProducts() {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		List<Product> optional = productRepo.findAll();

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "None of the products have been found");
			metaData.put("SUCC-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Products", optional);

		metaData.put("MESSAGE", "Products found.");
		metaData.put("SUCC-CODE", "GET-CATS-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	
	//variant service
	public MainProductResponse createVariant(CreateVariantRequest req) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (null == req || null == req.getProductId() || null == req.getVariantName() || req.getProductId().isEmpty()
				|| req.getVariantName().isEmpty()) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-CAT-DTL");
			response.setMetaData(metaData);
			return response;
		}
		
		// For validation
		List<Variant> optional = variantRepo.searchByVariantAndProduct(Long.valueOf(req.getProductId()),
				req.getVariantName());
		
		System.out.println("CREATED request value "+Long.valueOf(req.getProductId()) +" "+req.getVariantName());
		System.out.println("CREATED responce Value  "+optional+"size  "+optional.size());

		if (null != optional && !optional.isEmpty()) {
			metaData.put("MESSAGE", "This Variant is already present for this product ID "+ optional.get(0).getProductId() + " Either update value or take another parameter.");
			metaData.put("ERR-CODE", "VAL-VRNT-DTL");
			response.setMetaData(metaData);
			return response;
		}

		Variant variant = new Variant();
		variant.setProductId(Long.valueOf(req.getProductId()));
		variant.setName(req.getVariantName());
		variant.setCreatedBy("SYSTEM");
		Variant saved = variantRepo.save(variant);

		data.put("Variant", saved);

		metaData.put("MESSAGE", "Variant has been saved.");
		metaData.put("SUCC-CODE", "SVD-VRNT-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse getVariant(Long variantId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == variantId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-VRNT-DTL");
			response.setMetaData(metaData);
			return response;
		}
		Optional<Variant> optional = variantRepo.findByVariantId(variantId);

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Variant Not Found");
			metaData.put("SUCC-CODE", "EMPT-VRNT-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Variant", optional.get());

		metaData.put("MESSAGE", "Variant has been found.");
		metaData.put("SUCC-CODE", "GET-VRNT-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse getVariants() {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		List<Variant> optional = variantRepo.findAll();

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "None of the variant have been found");
			metaData.put("SUCC-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Variants", optional);

		metaData.put("MESSAGE", "Variants found.");
		metaData.put("SUCC-CODE", "GET-CATS-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}
	
	
	public MainProductResponse deleteVariant(Long variantId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> metaData = new HashMap<>();

		if (null == variantId) {
			metaData.put("MESSAGE", "Please provide Variant ID.");
			metaData.put("ERR-CODE", "INV-CAT-ID");
			response.setMetaData(metaData);
			return response;
		}

		try {
			List<Item> item = itemRepo.findByVariant(variantId);
			if(!item.isEmpty()) {
				metaData.put("MESSAGE", "variant have invested multiple item value, so YOU need to delete all the associated Item.");
				metaData.put("ERR-CODE", "VAD-ITM-FOUND");
				response.setMetaData(metaData);
				return response;
			}
			
			
			Optional<Variant> optional = variantRepo.findById(variantId);

			if (optional.isEmpty()) {
				metaData.put("MESSAGE", "Variant not found.");
				metaData.put("ERR-CODE", "CAT-NOT-FOUND");
				response.setMetaData(metaData);
				return response;
			}

			variantRepo.deleteById(variantId);

			metaData.put("MESSAGE", "Varaiant has been deleted successfully.");
			metaData.put("SUCC-CODE", "DEL-CAT-DTL");
			response.setMetaData(metaData);

			return response;
		} catch (Exception e) {
			metaData.put("MESSAGE", "Error deleting Variant: " + e.getMessage());
			metaData.put("ERR-CODE", "DEL-CAT-ERR");
			response.setMetaData(metaData);
			return response;
		}
	}
	
	
	

	// item service
	public MainProductResponse createItem(CreateItemRequest req) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (null == req || null == req.getVariantId() || req.getVariantId().isEmpty()) {
			metaData.put("MESSAGE", "Please fill all the necessary details. SKU code has not been Generated.");
			metaData.put("ERR-CODE", "EMPT-CAT-DTL");
			response.setMetaData(metaData);
			return response;
		}

		Optional<Variant> variant = variantRepo.findByVariantId(Long.valueOf(req.getVariantId()));
		Optional<Product> product = productRepo.findByProductId(variant.get().getProductId());
		Optional<Category> category = catRepo.findByCategoryId(product.get().getCategoryId());
		
		Item item = new Item();
		item.setVariantId(Long.valueOf(req.getVariantId()));
		item.setItemName(req.getItemName());
		item.generateSku();
		item.setCreatedBy("SYSTEM");
		Item saved = itemRepo.save(item);
		ensureInitialStock(saved, "SYSTEM");

		data.put("Item", saved);

		metaData.put("MESSAGE", "Item has been saved. SKU code has been Generated Successfully.");
		metaData.put("SUCC-CODE", "SVD-PRD-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse deleteItem(Long itemId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> metaData = new HashMap<>();

		if (null == itemId) {
			metaData.put("MESSAGE", "Please provide Item ID.");
			metaData.put("ERR-CODE", "INV-ITM-ID");
			response.setMetaData(metaData);
			return response;
		}

		try {
			
			List<AttributeValue> itemValue = itemRepo.findValueByItem(itemId);
			if(!itemValue.isEmpty()) {
				metaData.put("MESSAGE", "Item have multiple item value, so YOU need to delete all the associated Value.");
				metaData.put("ERR-CODE", "VAD-ATR-FOUND");
				response.setMetaData(metaData);
				return response;
			}
			
			
			
			Optional<Item> optional = itemRepo.findById(itemId);

			if (optional.isEmpty()) {
				metaData.put("MESSAGE", "Item not found.");
				metaData.put("ERR-CODE", "CAT-NOT-FOUND");
				response.setMetaData(metaData);
				return response;
			}

			itemRepo.deleteById(itemId);

			metaData.put("MESSAGE", "Item has been deleted successfully.");
			metaData.put("SUCC-CODE", "DEL-ITM-DTL");
			response.setMetaData(metaData);

			return response;
		} catch (Exception e) {
			metaData.put("MESSAGE", "Error deleting Item: " + e.getMessage());
			metaData.put("ERR-CODE", "DEL-ITM-ERR");
			response.setMetaData(metaData);
			return response;
		}
	}
	
	
	public MainProductResponse getItem(Long itemId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		Map<String, Map<String, String>> itemValue = new HashMap<>();
		
		if (null == itemId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}
		CompletableFuture<Optional<Item>> itemFuture = CompletableFuture.supplyAsync(
				() -> itemRepo.findByItemId(itemId), readExecutor);
		CompletableFuture<List<Object[]>> valueFuture = CompletableFuture.supplyAsync(
				() -> itemRepo.findItemPropertyValue(itemId), readExecutor);

		Optional<Item> optional;
		List<Object[]> valueList;
		try {
			CompletableFuture.allOf(itemFuture, valueFuture).get(10, TimeUnit.SECONDS);
			optional = itemFuture.get();
			valueList = valueFuture.get();
		} catch (Exception ex) {
			Throwable cause = (ex instanceof CompletionException || ex instanceof ExecutionException) && ex.getCause() != null
					? ex.getCause() : ex;
			throw new IllegalStateException("Failed to fetch item details: " + itemId, cause);
		}

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Item Not Found");
			metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
			response.setMetaData(metaData);
			return response;
		}

		Map<String, String> attValMap = ProductUtil.convertObjectArr2Map(valueList);
		itemValue.put(String.valueOf(optional.get().getSku()), attValMap);

		data.put("Item", optional.get());
		data.put("Item Attributes", itemValue);
		
		
		metaData.put("MESSAGE", "Item has been found.");
		metaData.put("SUCC-CODE", "GET-ITM-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse getItems() {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		
		List<Item> optional = itemRepo.findAll();

		

		data.put("Items", optional);

		metaData.put("MESSAGE", "Items have been found.");
		metaData.put("SUCC-CODE", "GET-ITMS-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}
	
	
	
	//attribute
	
	public MainProductResponse createAttribute(CreateAttributeReq req) {

		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (null == req || null == req.getName() || req.getName().isEmpty() ||null == req.getType()|| req.getType().isEmpty()) {
			metaData.put("MESSAGE", "Please fill all the necessary details. SKU code has not been Generated.");
			metaData.put("ERR-CODE", "EMPT-CAT-DTL");
			response.setMetaData(metaData);
			return response;
		}

		List<Attribute> optional = attributeRepository.findByAttributeNameAndType(req.getName(),req.getType());
		if(!optional.isEmpty()) {
			metaData.put("MESSAGE", "Attribute and its Type alread Present. Please Check");
			metaData.put("SUCC-CODE", "ALP-ATT-DTL");
			response.setMetaData(metaData);
			return response;
		}
		
		Attribute attribute = new Attribute();
		attribute.setName(req.getName());
		attribute.setType(req.getType());
		Attribute saved = attributeRepository.save(attribute);

		data.put("Item", saved);

		metaData.put("MESSAGE", "Attribute has been saved.");
		metaData.put("SUCC-CODE", "SVD-PRD-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	
	}

	public MainProductResponse getAttribute(Long attributeId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == attributeId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}
		List<Attribute> optional = attributeRepository.findByAttributeId(attributeId);

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Attribute Not Found");
			metaData.put("SUCC-CODE", "EMPT-ATT-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Attribute", optional);

		metaData.put("MESSAGE", "Attribute has been found.");
		metaData.put("SUCC-CODE", "GET-ATT-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	
	//Attribute

	public MainProductResponse getAttributes() {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		
		List<Attribute> optional = attributeRepository.findAll();

		
		data.put("Attribute", optional);

		metaData.put("MESSAGE", "Attributes have been found.");
		metaData.put("SUCC-CODE", "GET-ATTS-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	
	public MainProductResponse deleteAttribute(Long attributeId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> metaData = new HashMap<>();

		if (null == attributeId) {
			metaData.put("MESSAGE", "Please provide Attribute ID.");
			metaData.put("ERR-CODE", "INV-ATTR-ID");
			response.setMetaData(metaData);
			return response;
		}

		try {
			Optional<Attribute> optional = attributeRepository.findById(attributeId);

			if (optional.isEmpty()) {
				metaData.put("MESSAGE", "attribute not found.");
				metaData.put("ERR-CODE", "CAT-NOT-FOUND");
				response.setMetaData(metaData);
				return response;
			}
			MainProductResponse responseOfValue = new MainProductResponse();
			responseOfValue = getAttributeValueByAttributeId(attributeId);
			if(!responseOfValue.getData().isEmpty()) {
				metaData.put("MESSAGE", "attribute have invested multiple item value, so YOU need to delete all the associated Value.");
				metaData.put("ERR-CODE", "VAD-ATR-FOUND");
				responseOfValue.setMetaData(metaData);
				return responseOfValue;
			}

			attributeRepository.deleteById(attributeId);

			metaData.put("MESSAGE", "attribute has been deleted successfully.");
			metaData.put("SUCC-CODE", "DEL-ATTR-DTL");
			response.setMetaData(metaData);

			return response;
		} catch (Exception e) {
			metaData.put("MESSAGE", "Error deleting attribute: " + e.getMessage());
			metaData.put("ERR-CODE", "DEL-ATTR-ERR");
			response.setMetaData(metaData);
			return response;
		}
	}
	
	//value
	@Transactional(rollbackOn = Exception.class)
	public MainProductResponse createAttributeValue(CreateAttributeValueReq req) {
		return saveOrUpsertAttributeValues(req, false, "MASTER_ATTR");
	}

	@Transactional(rollbackOn = Exception.class)
	public MainProductResponse upsertAttributeValues(CreateAttributeValueReq req, String actor) {
		return saveOrUpsertAttributeValues(req, true, actor);
	}

	private MainProductResponse saveOrUpsertAttributeValues(CreateAttributeValueReq req, boolean upsertMode, String actor) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (null == req || null == req.getValues() || null == req.getItemId() || req.getItemId().isBlank() || req.getValues().isEmpty()) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-ATV-DTL");
			response.setMetaData(metaData);
			return response;
		}

		final Long itemId = Long.valueOf(req.getItemId().trim());
		final String cleanActor = (actor != null && !actor.isBlank()) ? actor.trim() : "MASTER_ATTR";
		List<Long> attrIds = req.getValues().stream()
				.map(AttributeValueRequest::getAttributeId)
				.filter(java.util.Objects::nonNull)
				.distinct()
				.toList();

		if (attrIds.isEmpty()) {
			metaData.put("MESSAGE", "Please provide valid attribute IDs.");
			metaData.put("ERR-CODE", "EMPT-ATV-DTL");
			response.setMetaData(metaData);
			return response;
		}

		// Parallel pre-fetch: Item, Attributes metadata, and existing AttributeValues run concurrently
		CompletableFuture<Optional<Item>> itemFuture = CompletableFuture.supplyAsync(
				() -> itemRepo.findByItemId(itemId), readExecutor);
		CompletableFuture<List<Attribute>> attrsFuture = CompletableFuture.supplyAsync(
				() -> attributeRepository.findAllById(attrIds), readExecutor);
		CompletableFuture<List<AttributeValue>> existingValsFuture = CompletableFuture.supplyAsync(
				() -> attributeValueRepository.findByItemIdAndAttributeIdIn(itemId, attrIds), readExecutor);

		Optional<Item> itemOpt;
		Map<Long, Attribute> attrMap = new HashMap<>();
		Map<Long, AttributeValue> existingMap = new HashMap<>();
		try {
			CompletableFuture.allOf(itemFuture, attrsFuture, existingValsFuture).get(10, TimeUnit.SECONDS);
			itemOpt = itemFuture.get();
			List<Attribute> attrs = attrsFuture.get();
			if (attrs != null) {
				attrs.forEach(a -> attrMap.put(a.getAttributeId(), a));
			}
			List<AttributeValue> existingList = existingValsFuture.get();
			if (existingList != null) {
				existingList.forEach(v -> existingMap.put(v.getAttributeId(), v));
			}
		} catch (Exception ex) {
			Throwable cause = (ex instanceof CompletionException || ex instanceof ExecutionException) && ex.getCause() != null
					? ex.getCause() : ex;
			if (cause instanceof RuntimeException re) throw re;
			throw new IllegalStateException("Failed loading attribute metadata for itemId=" + itemId, cause);
		}

		if (itemOpt.isEmpty()) {
			metaData.put("MESSAGE", "Item not found for ID: " + itemId);
			metaData.put("ERR-CODE", "INV-ITM-ID");
			response.setMetaData(metaData);
			return response;
		}

		if (!upsertMode) {
			for (AttributeValueRequest r : req.getValues()) {
				if (r.getAttributeId() != null && existingMap.containsKey(r.getAttributeId())) {
					metaData.put("MESSAGE",
							"This attribute's value is already present, Either update value or take another parameter.");
					metaData.put("ERR-CODE", "VAL-PRST-DTL");
					response.setMetaData(metaData);
					return response;
				}
			}
		}

		Integer syncedStockQty = null;
		List<AttributeValue> saveList = new ArrayList<>(req.getValues().size());

		for (AttributeValueRequest avReq : req.getValues()) {
			if (avReq.getAttributeId() == null) continue;
			Long attrId = avReq.getAttributeId();
			String cleanVal = avReq.getValue() != null ? avReq.getValue().trim() : "";

			Attribute attrMeta = attrMap.get(attrId);
			if (attrMeta != null && "Stock".equalsIgnoreCase(attrMeta.getName() != null ? attrMeta.getName().trim() : "")) {
				try {
					syncedStockQty = StockService.parseNonNegativeStockQuantity(cleanVal);
					cleanVal = String.valueOf(syncedStockQty);
				} catch (IllegalArgumentException ex) {
					metaData.put("MESSAGE", ex.getMessage());
					metaData.put("ERR-CODE", "INV-STK-VAL");
					response.setMetaData(metaData);
					return response;
				}
			}

			AttributeValue value = existingMap.get(attrId);
			if (value == null) {
				value = new AttributeValue();
				value.setItemId(itemId);
				value.setAttributeId(attrId);
				value.setCreatedBy(cleanActor);
			}
			value.setValue(cleanVal);
			value.setUpdatedBy(cleanActor);
			saveList.add(value);
		}

		List<AttributeValue> savedValuedList = attributeValueRepository.saveAll(saveList);

		if (syncedStockQty != null) {
			Stock syncedStock = syncStockFromAttribute(
					itemOpt.get(),
					syncedStockQty,
					null,
					"Updated via Stock attribute on Master",
					cleanActor
			);
			if (syncedStock != null) {
				data.put("syncedStockQuantity", syncedStock.getQuantity());
			}
		}

		data.put("Attribute Value List ", savedValuedList);

		metaData.put("MESSAGE", syncedStockQty != null
				? "Attribute Value saved and t_stock synced to " + syncedStockQty + "."
				: "Attribute Value has been saved.");
		metaData.put("SUCC-CODE", "SVD-ATV-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	@Transactional(rollbackOn = Exception.class)
	public MainProductResponse updateAttributeValueById(Long valueId, String rawValue, String actor) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (valueId == null || rawValue == null || rawValue.isBlank()) {
			metaData.put("MESSAGE", "Value ID and non-empty value are required.");
			metaData.put("ERR-CODE", "EMPT-ATV-DTL");
			response.setMetaData(metaData);
			return response;
		}

		Optional<AttributeValue> existingOpt = attributeValueRepository.findById(valueId);
		if (existingOpt.isEmpty()) {
			metaData.put("MESSAGE", "Attribute value not found.");
			metaData.put("ERR-CODE", "CAT-NOT-FOUND");
			response.setMetaData(metaData);
			return response;
		}

		AttributeValue existing = existingOpt.get();
		String cleanVal = rawValue.trim();
		String cleanActor = (actor != null && !actor.isBlank()) ? actor.trim() : "MASTER_ATTR";

		CompletableFuture<Optional<Attribute>> attrFuture = CompletableFuture.supplyAsync(
				() -> attributeRepository.findById(existing.getAttributeId()), readExecutor);
		CompletableFuture<Optional<Item>> itemFuture = CompletableFuture.supplyAsync(
				() -> itemRepo.findByItemId(existing.getItemId()), readExecutor);

		Optional<Attribute> attrOpt;
		Optional<Item> itemOpt;
		try {
			CompletableFuture.allOf(attrFuture, itemFuture).get(10, TimeUnit.SECONDS);
			attrOpt = attrFuture.get();
			itemOpt = itemFuture.get();
		} catch (Exception ex) {
			Throwable cause = (ex instanceof CompletionException || ex instanceof ExecutionException) && ex.getCause() != null
					? ex.getCause() : ex;
			if (cause instanceof RuntimeException re) throw re;
			throw new IllegalStateException("Failed loading item/attribute metadata for valueId=" + valueId, cause);
		}

		boolean isStockAttr = attrOpt.isPresent()
				&& "Stock".equalsIgnoreCase(attrOpt.get().getName() != null ? attrOpt.get().getName().trim() : "");

		Integer syncedQty = null;
		if (isStockAttr) {
			try {
				syncedQty = StockService.parseNonNegativeStockQuantity(cleanVal);
				cleanVal = String.valueOf(syncedQty);
			} catch (IllegalArgumentException ex) {
				metaData.put("MESSAGE", ex.getMessage());
				metaData.put("ERR-CODE", "INV-STK-VAL");
				response.setMetaData(metaData);
				return response;
			}
		}

		existing.setValue(cleanVal);
		existing.setUpdatedBy(cleanActor);
		AttributeValue saved = attributeValueRepository.save(existing);

		if (syncedQty != null && itemOpt.isPresent()) {
			Stock syncedStock = syncStockFromAttribute(
					itemOpt.get(),
					syncedQty,
					StockMovementType.MANUAL_ADJUSTMENT,
					"Updated via Stock attribute #" + valueId,
					cleanActor
			);
			if (syncedStock != null) {
				data.put("syncedStockQuantity", syncedStock.getQuantity());
			}
		}

		data.put("AttributeValue", saved);
		metaData.put("MESSAGE", syncedQty != null
				? "Stock attribute updated and t_stock synced to " + syncedQty + "."
				: "Attribute value updated successfully.");
		metaData.put("SUCC-CODE", "UPD-ATV-DTL");
		response.setMetaData(metaData);
		response.setData(data);
		return response;
	}
	
	
	public MainProductResponse getAttributeValueByAttributeId(Long attributeId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == attributeId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}
		List<AttributeValue> optional = attributeValueRepository.findByAttributeId(attributeId);

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Value Not Found");
			metaData.put("SUCC-CODE", "EMPT-ATT-VAL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Value", optional);

		metaData.put("MESSAGE", "Value has been found.");
		metaData.put("SUCC-CODE", "GET-ATT-VAL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}
	
	

	public MainProductResponse getAttributeValue(Long itemId, Long attributeId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == itemId || null == attributeId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-PRD-DTL");
			response.setMetaData(metaData);
			return response;
		}
		List<AttributeValue> optional = attributeValueRepository.findByItemIdAndAttributeId(itemId, attributeId);

		if (optional.isEmpty()) {
			metaData.put("MESSAGE", "Value Not Found");
			metaData.put("SUCC-CODE", "EMPT-ATT-VAL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Value", optional);

		metaData.put("MESSAGE", "Value has been found.");
		metaData.put("SUCC-CODE", "GET-ATT-VAL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse getVariantOnTheBasisOfProduct(Long productId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == productId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-VAR-DTL");
			response.setMetaData(metaData);
			return response;
		}
		List<Variant> optional = variantRepo.findByProductId(productId);

		if (null == optional || optional.isEmpty()) {
			metaData.put("MESSAGE", "Variants Not Found in this product");
			metaData.put("SUCC-CODE", "EMPT-VAR-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Variants", optional);

		metaData.put("MESSAGE", "Variants have been found.");
		metaData.put("SUCC-CODE", "GET-VAR-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}

	public MainProductResponse getAttributeValues() {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		
		List<AttributeValue> optional = attributeValueRepository.findAll();

		
		data.put("Attribute", optional);

		metaData.put("MESSAGE", "Attributes Value have been found.");
		metaData.put("SUCC-CODE", "GET-ATTS-VAL-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	
	}
	
	public MainProductResponse getAttributeAndValues(Long itemId) {
		
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		
		List<AttributeAndValue> attributeAndValue = attributeValueRepository.findAttributeAndValuesByItemId(itemId);
		
		data.put("attributeAndValue", attributeAndValue);

		metaData.put("MESSAGE", "Attributes And Value have been found.");
		metaData.put("SUCC-CODE", "GET-ATTS-VAL-DTL");
		response.setMetaData(metaData);
		response.setData(data);
		
		return response;
	}
	
	public MainProductResponse findValuesByItemName(String itemName) {
		
		 Logger logger = LoggerFactory.getLogger(getClass());

		    logger.info("➡️ Entered findValuesByItemName with itemName: {}", itemName);

		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		
		if (null == itemName || itemName.isEmpty()) {
			metaData.put("MESSAGE", "Item can not Emptry");
			metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
			response.setMetaData(metaData);
			return response;
		}

		//List<AttributeAndValue> attributeAndValue = attributeValueRepository.findValuesByItemName(itemName);
		
		

	    logger.debug("Fetching values from repository for itemName: {}", itemName);
	    List<Object[]> valueList = attributeValueRepository.findValuesByItemName(itemName);
	    
	 // Convert Object[] → DTO list
	    List<Map<String,Object>> attValList = new ArrayList<>();
	    for(Object[] row : valueList){
	        Map<String,Object> obj = new HashMap<>();
	        obj.put("id", row[0]);
	        obj.put("name", row[1]);
	        obj.put("value", row[2]);
	        attValList.add(obj);
	    }

	    //attValMap = ProductUtil.convertObjectArr2Map(valueList);
	    logger.debug("Converted attribute values: {}", attValList);

	    if(attValList.isEmpty()) {
	        logger.error("❌ No attribute values found for itemName: {}", itemName);
	        metaData.put("MESSAGE", "Item can not found. Please Enter Valid Item Name no.");
	        metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
	        response.setMetaData(metaData);
	        return response;
	    }

	    data.put("attributeAndValue", attValList);

	    metaData.put("MESSAGE", "Attributes And Value have been found.");
	    metaData.put("SUCC-CODE", "GET-ATTS-VAL-DTL");
	    response.setMetaData(metaData);
	    response.setData(data);

	    logger.info("✅ Successfully returning response for itemName: {}", itemName);

	    return response;
		
	}
	

	public MainProductResponse findValuesByItemSku(String itemSku)throws Exception {

	    Logger logger = LoggerFactory.getLogger(getClass());

	    logger.info("➡️ Entered findValuesByItemSku with itemSku: {}", itemSku);

	    MainProductResponse response = new MainProductResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();
	    Map<String, String> attValMap = new HashMap<>();

	    if (null == itemSku || itemSku.isEmpty()) {
	        logger.warn("⚠️ Item Sku is empty or null");
	        metaData.put("MESSAGE", "Item Sku can not Emptry");
	        metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
	        response.setMetaData(metaData);
	        return response;
	    }

	    logger.debug("Fetching item metadata, attributes, and stock in parallel for itemSku: {}", itemSku);

	    CompletableFuture<Optional<String>> itemNameFuture = CompletableFuture.supplyAsync(
	        () -> itemRepo.findItemNameBySku(itemSku), readExecutor);
	    CompletableFuture<List<Object[]>> valueListFuture = CompletableFuture.supplyAsync(
	        () -> attributeValueRepository.findValuesByItemSku(itemSku), readExecutor);
	    CompletableFuture<Optional<Stock>> stockFuture = CompletableFuture.supplyAsync(
	        () -> stockRepository.findBySku(itemSku), readExecutor);

	    CompletableFuture.allOf(itemNameFuture, valueListFuture, stockFuture).get(10, TimeUnit.SECONDS);

	    Optional<String> itemNameOpt = itemNameFuture.get();
	    if (itemNameOpt.isPresent()) {
	        String itemName = itemNameOpt.get();
	        data.put("itemName", itemName);
	    }

	    List<Object[]> valueList = valueListFuture.get();
	    
	 // Convert Object[] → DTO list
	    List<Map<String,Object>> attValList = new ArrayList<>();
	    for(Object[] row : valueList){
	        Map<String,Object> obj = new HashMap<>();
	        obj.put("id", row[0]);
	        obj.put("name", row[1]);
	        obj.put("value", row[2]);
	        attValList.add(obj);
	    }

	    logger.debug("Converted attribute values: {}", attValList);

	    if(attValList.isEmpty()) {
	        logger.error("❌ No attribute values found for itemSku: {}", itemSku);
	        metaData.put("MESSAGE", "Item can not found. Please Enter Valid Item Sku no.");
	        metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
	        response.setMetaData(metaData);
	        return response;
	    }

	    data.put("attributeAndValue", attValList);
	    stockFuture.get().ifPresent(stock -> {
	        data.put("stockQuantity", stock.getQuantity());
	        data.put("reorderThreshold", stock.getReorderThreshold());
	        data.put("stockStatus", stock.resolveStatus().name());
	    });

	    metaData.put("MESSAGE", "Attributes And Value have been found.");
	    metaData.put("SUCC-CODE", "GET-ATTS-VAL-DTL");
	    response.setMetaData(metaData);
	    response.setData(data);

	    logger.info("✅ Successfully returning response for itemSku: {}", itemSku);

	    return response;
	}

	
	
//	public MainProductResponse findValuesByItemSku(String itemSku)throws Exception {
//
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//		Map<String, String> attValMap = new HashMap<>();
//		
//		
//		if (null == itemSku || itemSku.isEmpty()) {
//			metaData.put("MESSAGE", "Item Sku can not Emptry");
//			metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		List<Object[]> valueList = attributeValueRepository.findValuesByItemSku(itemSku);
//		attValMap =  ProductUtil.convertObjectArr2Map(valueList);
//		
//		if(attValMap == null) {
//			metaData.put("MESSAGE", "Item can not found. Please Enter Valid Item Sku no.");
//			metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		data.put("attributeAndValue", attValMap);
//
//		metaData.put("MESSAGE", "Attributes And Value have been found.");
//		metaData.put("SUCC-CODE", "GET-ATTS-VAL-DTL");
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
	
	
	@Transactional(rollbackOn = Exception.class)
	public MainProductResponse deleteValue(Long valueId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> metaData = new HashMap<>();

		if (null == valueId) {
			metaData.put("MESSAGE", "Please provide Value ID.");
			metaData.put("ERR-CODE", "INV-ATTR-ID");
			response.setMetaData(metaData);
			return response;
		}

		try {
			Optional<AttributeValue> optional = attributeValueRepository.findById(valueId);

			if (optional.isEmpty()) {
				metaData.put("MESSAGE", "values not found.");
				metaData.put("ERR-CODE", "CAT-NOT-FOUND");
				response.setMetaData(metaData);
				return response;
			}

			AttributeValue av = optional.get();
			Optional<Attribute> attrOpt = attributeRepository.findById(av.getAttributeId());
			boolean isStockAttr = attrOpt.isPresent()
					&& "Stock".equalsIgnoreCase(attrOpt.get().getName() != null ? attrOpt.get().getName().trim() : "");

			attributeValueRepository.deleteById(valueId);

			if (isStockAttr) {
				itemRepo.findByItemId(av.getItemId()).ifPresent(item ->
					syncStockFromAttribute(item, 0, StockMovementType.MANUAL_ADJUSTMENT, "Stock attribute value deleted", "MASTER_ATTR")
				);
			}

			metaData.put("MESSAGE", isStockAttr
					? "Stock attribute deleted and t_stock reset to 0."
					: "attribute has been deleted successfully.");
			metaData.put("SUCC-CODE", "DEL-ATTR-DTL");
			response.setMetaData(metaData);

			return response;
		} catch (Exception e) {
			metaData.put("MESSAGE", "Error deleting attribute: " + e.getMessage());
			metaData.put("ERR-CODE", "DEL-ATTR-ERR");
			response.setMetaData(metaData);
			return response;
		}
	}
	
	
	public MainProductResponse getAttributeOnTheBasisOfItem(Long itemId) {
		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();
		if (null == itemId) {
			metaData.put("MESSAGE", "Please fill all the necessary details.");
			metaData.put("ERR-CODE", "EMPT-ITM-DTL");
			response.setMetaData(metaData);
			return response;
		}
		List<Product> optional = productRepo.findByCategoryId(itemId);

		if (null == optional || optional.isEmpty()) {
			metaData.put("MESSAGE", "Items Not Found in this category");
			metaData.put("SUCC-CODE", "EMPT-ITM-DTL");
			response.setMetaData(metaData);
			return response;
		}

		data.put("Attribute", optional);

		metaData.put("MESSAGE", "Items have been found.");
		metaData.put("SUCC-CODE", "GET-PRD-DTL");
		response.setMetaData(metaData);
		response.setData(data);

		return response;
	}
	
	
	// for Bulk insertation of data
	@Transactional
	public MainProductResponse saveBulkProducts(List<ProductRequest> products) {

		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		if (products == null || products.isEmpty()) {
			metaData.put("MESSAGE", "No products provided for bulk import.");
			metaData.put("ERR-CODE", "BUK-PRD-ERR");
			response.setMetaData(metaData);
			return response;
		}

		try {
			// Load attribute catalog once and pre-validate Stock quantities in parallel
			List<Attribute> allAttributes = attributeRepository.findAll();
			Map<Long, Attribute> attrById = new HashMap<>();
			if (allAttributes != null) {
				allAttributes.forEach(a -> attrById.put(a.getAttributeId(), a));
			}

			List<CompletableFuture<Void>> validationFutures = new ArrayList<>();
			for (ProductRequest productReq : products) {
				if (productReq.getVariants() == null) continue;
				for (VariantRequest variantReq : productReq.getVariants()) {
					if (variantReq.getItems() == null) continue;
					for (ItemRequest itemReq : variantReq.getItems()) {
						if (itemReq.getAttributes() == null) continue;
						validationFutures.add(CompletableFuture.runAsync(() -> {
							for (AttributeValueRequest attrReq : itemReq.getAttributes()) {
								Attribute attrMeta = attrById.get(attrReq.getAttributeId());
								if (attrMeta != null && "Stock".equalsIgnoreCase(attrMeta.getName() != null ? attrMeta.getName().trim() : "")) {
									StockService.parseNonNegativeStockQuantity(attrReq.getValue());
								}
							}
						}, readExecutor));
					}
				}
			}
			CompletableFuture.allOf(validationFutures.toArray(new CompletableFuture[0])).join();

			int insertedItems = 0;
			List<AttributeValue> allSavedAttrs = new ArrayList<>();

			for (ProductRequest productReq : products) {
				Product product = new Product();
				product.setName(productReq.getName());
				product.setDescription(productReq.getDescription());
				product.setCategoryId(productReq.getCategoryId());
				productRepo.save(product);
				data.put("productName", product.getName());

				if (productReq.getVariants() == null) continue;
				for (VariantRequest variantReq : productReq.getVariants()) {
					Variant variant = new Variant();
					variant.setName(variantReq.getName());
					variant.setStatus(variantReq.getStatus());
					variant.setProductId(product.getProductId());
					variantRepo.save(variant);
					data.put("variantName", variant.getName());

					if (variantReq.getItems() == null) continue;
					for (ItemRequest itemReq : variantReq.getItems()) {
						Item item = new Item();
						item.setItemName(itemReq.getItemName());
						item.setVariantId(variant.getVariantId());
						if (itemReq.getSku() != null && !itemReq.getSku().isBlank()) {
							item.setSku(itemReq.getSku().trim());
						} else {
							item.generateSku();
						}
						item.setCreatedBy("BULK_IMPORT");
						itemRepo.save(item);
						insertedItems++;
						data.put("itemName", item.getItemName());
						data.put("sku", item.getSku());

						int initialQty = 0;
						if (itemReq.getAttributes() != null) {
							for (AttributeValueRequest attrReq : itemReq.getAttributes()) {
								Attribute attrMeta = attrById.get(attrReq.getAttributeId());
								String cleanVal = attrReq.getValue() != null ? attrReq.getValue().trim() : "";
								if (attrMeta != null && "Stock".equalsIgnoreCase(attrMeta.getName() != null ? attrMeta.getName().trim() : "")) {
									initialQty = StockService.parseNonNegativeStockQuantity(cleanVal);
									cleanVal = String.valueOf(initialQty);
								}
								AttributeValue attrValue = new AttributeValue();
								attrValue.setValue(cleanVal);
								attrValue.setAttributeId(attrReq.getAttributeId());
								attrValue.setItemId(item.getItemId());
								attrValue.setCreatedBy("BULK_IMPORT");
								allSavedAttrs.add(attrValue);
							}
						}

						if (initialQty > 0) {
							syncStockFromAttribute(item, initialQty, StockMovementType.INITIAL, "Initial stock from Bulk Import", "BULK_IMPORT");
						} else {
							ensureInitialStock(item, "BULK_IMPORT");
						}
					}
				}
			}

			if (!allSavedAttrs.isEmpty()) {
				attributeValueRepository.saveAll(allSavedAttrs);
			}

			data.put("insertedItems", insertedItems);
			metaData.put("MESSAGE", "Bulk product import completed successfully (" + insertedItems + " item(s)).");
			metaData.put("SUCC-CODE", "BUK-PRD-SUC");
			response.setData(data);
			response.setMetaData(metaData);
		} catch (Exception e) {
			Throwable cause = (e instanceof CompletionException && e.getCause() != null) ? e.getCause() : e;
			metaData.put("MESSAGE", "Error Bulk Inserting Product: " + cause.getMessage());
			metaData.put("ERR-CODE", "BUK-PRD-ERR");
			response.setMetaData(metaData);
			return response;
		}
		return response;
	}

	private Stock syncStockFromAttribute(Item item, int quantity, StockMovementType movementType, String reason, String actor) {
		if (stockService != null) {
			return stockService.syncStockFromAttributeQuantity(item, quantity, movementType, reason, actor);
		}
		if (item == null || item.getItemId() == null || stockRepository == null) {
			return null;
		}
		Stock stock = stockRepository.findByItemId(item.getItemId()).orElseGet(() -> {
			Stock created = new Stock();
			created.setItemId(item.getItemId());
			created.setVariantId(item.getVariantId());
			created.setSku(item.getSku());
			created.setQuantity(0);
			created.setReorderThreshold(Stock.DEFAULT_REORDER_THRESHOLD);
			created.setCreatedBy(actor);
			return created;
		});
		int before = stock.getQuantity() != null ? stock.getQuantity() : 0;
		stock.setQuantity(quantity);
		stock.setUpdatedBy(actor);
		Stock saved = stockRepository.save(stock);
		if (stockMovementRepository != null && quantity != before) {
			StockMovement mv = new StockMovement();
			mv.setStockId(saved.getStockId());
			mv.setItemId(item.getItemId());
			mv.setSku(item.getSku());
			mv.setMovementType(movementType != null ? movementType : (before == 0 ? StockMovementType.INITIAL : StockMovementType.MANUAL_ADJUSTMENT));
			mv.setQuantityDelta(quantity - before);
			mv.setQuantityBefore(before);
			mv.setQuantityAfter(quantity);
			mv.setReferenceType("ATTRIBUTE_SYNC");
			mv.setReferenceId(String.valueOf(item.getItemId()));
			mv.setReason(reason);
			mv.setCreatedBy(actor);
			stockMovementRepository.save(mv);
		}
		return saved;
	}

	public MainProductResponse internalCartVerification(CreatCartRequest req) throws Exception {

		MainProductResponse response = new MainProductResponse();
		Map<String, Object> data = new HashMap<>();
		Map<String, Object> metaData = new HashMap<>();

		BigDecimal totalAmount = new BigDecimal(0);
		BigDecimal sellingAmount = new BigDecimal(0);
		try {
			Map<String, Long> aggregatedQty = new LinkedHashMap<>();
			for (CartItemRequest itemReq : req.getItemList()) {
				String sku = itemReq.getSku() != null ? itemReq.getSku().trim() : "";
				Long requantity = itemReq.getQuantity();
				if (sku.isEmpty() || requantity == null || requantity <= 0) {
					metaData.put("MESSAGE", "Invalid SKU or quantity in cart request.");
					metaData.put("ERR-CODE", "INV-CART-REQ");
					response.setMetaData(metaData);
					return response;
				}
				aggregatedQty.merge(sku, requantity, Long::sum);
			}

			if (aggregatedQty.isEmpty()) {
				metaData.put("MESSAGE", "Cart item list cannot be empty.");
				metaData.put("ERR-CODE", "INV-CART-REQ");
				response.setMetaData(metaData);
				return response;
			}

			Set<String> skuSet = aggregatedQty.keySet();
			CompletableFuture<Set<String>> existingSkusFuture = CompletableFuture.supplyAsync(
				() -> new HashSet<>(itemRepo.findExistingSkus(skuSet)), readExecutor);
			CompletableFuture<Map<String, Integer>> stockMapFuture = CompletableFuture.supplyAsync(() -> {
				Map<String, Integer> stockBySku = new HashMap<>();
				for (Stock s : stockRepository.findBySkuIn(skuSet)) {
					stockBySku.put(s.getSku(), s.getQuantity() != null ? s.getQuantity() : 0);
				}
				return stockBySku;
			}, readExecutor);
			CompletableFuture<Map<String, BigDecimal[]>> priceMapFuture = CompletableFuture.supplyAsync(() -> {
				Map<String, BigDecimal[]> pricesBySku = new HashMap<>();
				for (Object[] row : attributeValueRepository.findPriceValuesByItemSkus(skuSet)) {
					if (row == null || row.length < 3 || row[0] == null || row[1] == null || row[2] == null) continue;
					String rowSku = String.valueOf(row[0]);
					String attrName = String.valueOf(row[1]);
					BigDecimal[] pair = pricesBySku.computeIfAbsent(rowSku, k -> new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO });
					if ("Selling Price".equals(attrName)) {
						pair[0] = BigDecimal.valueOf(Double.parseDouble(String.valueOf(row[2])));
					} else if ("Actual Price".equals(attrName)) {
						pair[1] = BigDecimal.valueOf(Double.parseDouble(String.valueOf(row[2])));
					}
				}
				return pricesBySku;
			}, readExecutor);

			CompletableFuture.allOf(existingSkusFuture, stockMapFuture, priceMapFuture).get(15, TimeUnit.SECONDS);
			Set<String> existingSkus = existingSkusFuture.get();
			Map<String, Integer> stockBySku = stockMapFuture.get();
			Map<String, BigDecimal[]> pricesBySku = priceMapFuture.get();

			for (Map.Entry<String, Long> entry : aggregatedQty.entrySet()) {
				String sku = entry.getKey();
				Long requantity = entry.getValue();

				if (!existingSkus.contains(sku)) {
					metaData.put("MESSAGE", "SKU not found: " + sku);
					metaData.put("ERR-CODE", "SKU-NOT-FOUND");
					response.setMetaData(metaData);
					return response;
				}

				int available = stockBySku.getOrDefault(sku, 0);
				if (available < requantity) {
					metaData.put("MESSAGE", "Insufficient stock for SKU " + sku + " (available: " + available + ", requested: " + requantity + ").");
					metaData.put("ERR-CODE", "INSUFFICIENT-STOCK");
					response.setMetaData(metaData);
					return response;
				}

				BigDecimal[] pair = pricesBySku.get(sku);
				BigDecimal sp = pair != null ? pair[0] : BigDecimal.ZERO;
				BigDecimal ap = pair != null ? pair[1] : BigDecimal.ZERO;

				sellingAmount = sellingAmount.add(sp.multiply(BigDecimal.valueOf(requantity)));
				totalAmount = totalAmount.add(ap.multiply(BigDecimal.valueOf(requantity)));

				String value = requantity + "~" + sp + "~" + ap;
				data.put(sku, value);
			}
			String cartData = totalAmount + "~" + sellingAmount;

			metaData.put("CRTDATA", cartData);
			metaData.put("MESSAGE", "Cart Verification from Product is done successfully.");
			metaData.put("SUCC-CODE", "CRT-VRF-SUCC");
			response.setMetaData(metaData);
			response.setData(data);
		} catch (Exception e) {
			metaData.put("MESSAGE", "Error internalCartVerification: " + e.getMessage());
			metaData.put("ERR-CODE", "CRT-VRF-ERR");
			response.setMetaData(metaData);
			return response;
		}
		return response;
	}

	private void ensureInitialStock(Item item, String actor) {
		if (item == null || item.getItemId() == null) {
			return;
		}
		if (stockRepository.findByItemId(item.getItemId()).isEmpty()) {
			Stock stock = new Stock();
			stock.setItemId(item.getItemId());
			stock.setVariantId(item.getVariantId());
			stock.setSku(item.getSku());
			stock.setQuantity(0);
			stock.setReorderThreshold(Stock.DEFAULT_REORDER_THRESHOLD);
			stock.setCreatedBy(actor);
			stock.setUpdatedBy(actor);
			stockRepository.save(stock);
		}
	}


	
	/* Validation method*/
//	public MainProductResponse getValueOfIndividualItem(Long attributeId) {
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//		if (null == attributeId) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-VAR-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//		List<AttributeValue> optional = attributeValueRepository.findByProductId(attributeId);
//
//		if (null == optional || optional.isEmpty()) {
//			metaData.put("MESSAGE", "Variants Not Found in this product");
//			metaData.put("SUCC-CODE", "EMPT-VAR-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		data.put("Variants", optional);
//
//		metaData.put("MESSAGE", "Variants have been found.");
//		metaData.put("SUCC-CODE", "GET-VAR-DTL");
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
//	
	


}
