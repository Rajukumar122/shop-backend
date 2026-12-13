package com.raju.product.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raju.product.dto.CreateAttributeReq;
import com.raju.product.dto.CreateAttributeValueReq;
import com.raju.product.dto.CreateCategoryRequest;
import com.raju.product.dto.CreatCartRequest;
import com.raju.product.dto.CreateItemRequest;
import com.raju.product.dto.CreateProductRequest;
import com.raju.product.dto.CreateVariantRequest;
import com.raju.product.dto.MainProductResponse;
import com.raju.product.dto.ProductRequest;
import com.raju.product.service.ProductService;
import com.raju.product.utility.RoleAuthHelper;

import jakarta.servlet.http.HttpServletRequest;

@RequestMapping("/product")
@RestController
public class ProductController {
	
	    private final ProductService productService;
	    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

	    public ProductController(ProductService productService) {
	        this.productService = productService;
	    }

	    @PostMapping
	    public ResponseEntity<MainProductResponse> createProduct(@RequestBody CreateProductRequest req) {
	        log.info("➡️ Received request to create product: {}", req);
	        MainProductResponse response = productService.createProduct(req);
	        log.info("⬅️ Returning response from createProduct: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/{productid}")
	    public ResponseEntity<MainProductResponse> getProduct(@PathVariable("productid") Long productId) {
	        log.info("➡️ Received request to get product with ID: {}", productId);
	        MainProductResponse response = productService.getProduct(productId);
	        log.info("⬅️ Returning response from getProduct: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @DeleteMapping("/delete/{productid}")
	    public ResponseEntity<MainProductResponse> deleteProduct(@PathVariable("productid") Long productId) {
	        log.info("➡️ Received request to delete product with ID: {}", productId);
	        MainProductResponse response = productService.deleteProduct(productId);
	        log.info("⬅️ Returning response from deleteProduct: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/all")
	    public ResponseEntity<MainProductResponse> getProducts() {
	        log.info("➡️ Received request to get all products");
	        MainProductResponse response = productService.getProducts();
	        log.info("⬅️ Returning response from getProducts: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @PostMapping("/variant")
	    public ResponseEntity<MainProductResponse> createVariant(@RequestBody CreateVariantRequest req) {
	        log.info("➡️ Received request to create variant: {}", req);
	        MainProductResponse response = productService.createVariant(req);
	        log.info("⬅️ Returning response from createVariant: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/variant/all")
	    public ResponseEntity<MainProductResponse> getVariants() {
	        log.info("➡️ Received request to get all variants");
	        MainProductResponse response = productService.getVariants();
	        log.info("⬅️ Returning response from getVariants: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/variant/{variantid}")
	    public ResponseEntity<MainProductResponse> getVariant(@PathVariable("variantid") Long variantId) {
	        log.info("➡️ Received request to get variant with ID: {}", variantId);
	        MainProductResponse response = productService.getVariant(variantId);
	        log.info("⬅️ Returning response from getVariant: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @DeleteMapping("/variant/delete/{variantid}")
	    public ResponseEntity<MainProductResponse> deleteVariant(@PathVariable("variantid") Long variantId) {
	        log.info("➡️ Received request to delete variant with ID: {}", variantId);
	        MainProductResponse response = productService.deleteVariant(variantId);
	        log.info("⬅️ Returning response from deleteVariant: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @PostMapping("/variant/item")
	    public ResponseEntity<MainProductResponse> createItem(@RequestBody CreateItemRequest req) {
	        log.info("➡️ Received request to create item: {}", req);
	        MainProductResponse response = productService.createItem(req);
	        log.info("⬅️ Returning response from createItem: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/variant/item/{itemid}")
	    public ResponseEntity<MainProductResponse> getItem(@PathVariable("itemid") Long itemId) {
	        log.info("➡️ Received request to get item with ID: {}", itemId);
	        MainProductResponse response = productService.getItem(itemId);
	        log.info("⬅️ Returning response from getItem: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/variant/item/all")
	    public ResponseEntity<MainProductResponse> getItems() {
	        log.info("➡️ Received request to get all items");
	        MainProductResponse response = productService.getItems();
	        log.info("⬅️ Returning response from getItems: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @DeleteMapping("/item/delete/{itemid}")
	    public ResponseEntity<MainProductResponse> deleteItem(@PathVariable("itemid") Long itemId) {
	        log.info("➡️ Received request to delete item with ID: {}", itemId);
	        MainProductResponse response = productService.deleteItem(itemId);
	        log.info("⬅️ Returning response from deleteItem: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @PostMapping("/attribute")
	    public ResponseEntity<MainProductResponse> createAttribute(@RequestBody CreateAttributeReq req) {
	        log.info("➡️ Received request to create attribute: {}", req);
	        MainProductResponse response = productService.createAttribute(req);
	        log.info("⬅️ Returning response from createAttribute: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/attribute/{attributeid}")
	    public ResponseEntity<MainProductResponse> getAttribute(@PathVariable("attributeid") Long attributeId) {
	        log.info("➡️ Received request to get attribute with ID: {}", attributeId);
	        MainProductResponse response = productService.getAttribute(attributeId);
	        log.info("⬅️ Returning response from getAttribute: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/attribute/all")
	    public ResponseEntity<MainProductResponse> getAttributes() {
	        log.info("➡️ Received request to get all attributes");
	        MainProductResponse response = productService.getAttributes();
	        log.info("⬅️ Returning response from getAttributes: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @DeleteMapping("/attribute/delete/{attributeid}")
	    public ResponseEntity<MainProductResponse> deleteAttribute(@PathVariable("attributeid") Long attributeId) {
	        log.info("➡️ Received request to delete attribute with ID: {}", attributeId);
	        MainProductResponse response = productService.deleteAttribute(attributeId);
	        log.info("⬅️ Returning response from deleteAttribute: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @PostMapping("/value")
	    public ResponseEntity<MainProductResponse> createAttributeValue(@RequestBody CreateAttributeValueReq req) {
	        log.info("➡️ Received request to create attribute value: {}", req);
	        MainProductResponse response = productService.createAttributeValue(req);
	        log.info("⬅️ Returning response from createAttributeValue: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @PutMapping("/value")
	    public ResponseEntity<MainProductResponse> upsertAttributeValues(
	            @RequestBody CreateAttributeValueReq req,
	            HttpServletRequest request) {
	        String actor = RoleAuthHelper.resolveActor(request);
	        log.info("➡️ Received request to upsert attribute values: {} by {}", req, actor);
	        return ResponseEntity.ok(productService.upsertAttributeValues(req, actor));
	    }

	    @PutMapping("/value/{valueid}")
	    public ResponseEntity<MainProductResponse> updateAttributeValueById(
	            @PathVariable("valueid") Long valueId,
	            @RequestBody Map<String, String> body,
	            HttpServletRequest request) {
	        String actor = RoleAuthHelper.resolveActor(request);
	        String val = body != null ? body.get("value") : null;
	        log.info("➡️ Received request to update valueId={} by {}", valueId, actor);
	        return ResponseEntity.ok(productService.updateAttributeValueById(valueId, val, actor));
	    }

	    @GetMapping("/variant/item/{itemid}/attribute/{attributeid}")
	    public ResponseEntity<MainProductResponse> getAttributeValue(@PathVariable("itemid") Long itemId,
	                                                                 @PathVariable("attributeid") Long attributeId) {
	        log.info("➡️ Received request to get attribute value for itemId: {}, attributeId: {}", itemId, attributeId);
	        MainProductResponse response = productService.getAttributeValue(itemId, attributeId);
	        log.info("⬅️ Returning response from getAttributeValue: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/attribute/value")
	    public ResponseEntity<MainProductResponse> getAttributeValues() {
	        log.info("➡️ Received request to get all attribute values");
	        MainProductResponse response = productService.getAttributeValues();
	        log.info("⬅️ Returning response from getAttributeValues: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/attributeAndValue/{itemid}")
	    public ResponseEntity<MainProductResponse> getAttributeAndValues(@PathVariable("itemid") Long itemId) {
	        log.info("➡️ Received request to get attribute and values for itemId: {}", itemId);
	        MainProductResponse response = productService.getAttributeAndValues(itemId);
	        log.info("⬅️ Returning response from getAttributeAndValues: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/attributeAndValue/itemName/{itemName}")
	    public ResponseEntity<MainProductResponse> findValuesByItemName(@PathVariable("itemName") String itemName) {
	        log.info("➡️ Received request to find values by itemName: {}", itemName);
	        MainProductResponse response = productService.findValuesByItemName(itemName);
	        log.info("⬅️ Returning response from findValuesByItemName: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/attributeAndValue/itemSku/{itemSku}")
	    public ResponseEntity<MainProductResponse> findValuesByItemSku(@PathVariable("itemSku") String itemSku) throws Exception {
	        log.info("➡️ Received request to find values by itemSku: {}", itemSku);
	        MainProductResponse response = productService.findValuesByItemSku(itemSku);
	        log.info("⬅️ Returning response from findValuesByItemSku: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @DeleteMapping("/value/delete/{valueid}")
	    public ResponseEntity<MainProductResponse> deleteValue(@PathVariable("valueid") Long valueId) {
	        log.info("➡️ Received request to delete value with ID: {}", valueId);
	        MainProductResponse response = productService.deleteValue(valueId);
	        log.info("⬅️ Returning response from deleteValue: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @GetMapping("/populateProduct/{categoryid}")
	    public ResponseEntity<MainProductResponse> getProductOnTheBasisOfCategory(@PathVariable("categoryid") Long categoryId) {
	        log.info("➡️ Received request to get products for categoryId: {}", categoryId);
	        MainProductResponse response = productService.getProductOnTheBasisOfCategory(categoryId);
	        log.info("⬅️ Returning response from getProductOnTheBasisOfCategory: {}", response);
	        return ResponseEntity.ok(response);
	    }

	
	    @GetMapping("/populateVariant/{productid}")
	    public ResponseEntity<MainProductResponse> getVariantOnTheBasisOfProduct(@PathVariable("productid") Long productId) {
	        log.info("➡️ Received request to get variants for productId: {}", productId);
	        MainProductResponse response = productService.getVariantOnTheBasisOfProduct(productId);
	        log.info("⬅️ Returning response from getVariantOnTheBasisOfProduct: {}", response);
	        return ResponseEntity.ok(response);
	    }
	    
	    @PostMapping("/bulk-products")
	    public ResponseEntity<MainProductResponse> insertBulkProducts(@RequestBody List<ProductRequest> products) {
	        log.info("➡️ Received request to insert bulk products. Count: {}", (products != null ? products.size() : 0));
	        MainProductResponse response = productService.saveBulkProducts(products);
	        log.info("⬅️ Returning response from insertBulkProducts: {}", response);
	        return ResponseEntity.ok(response);
	    }

	    @PostMapping("/internal/cartVerification")
	    public ResponseEntity<MainProductResponse> internalCartVerification(@RequestBody CreatCartRequest req) {
	        log.info("➡️ Received request to internalCartVerification. req: {}", req);
	        MainProductResponse response = null;
	        try {
	         response = productService.internalCartVerification(req);
	        } catch (Exception e) {
	        	e.printStackTrace();
	        	if(e instanceof RuntimeException) {
	    	        log.info("⬅️ ERROR response from internalCartVerification: {}", e);
	    	        return ResponseEntity.status(HttpStatusCode.valueOf(500)).body(response);
	        	}
	        }
	        log.info("⬅️ Returning response from internalCartVerification: {}", response);
	        return ResponseEntity.ok(response);
	    }
	
	

//	
//	@DeleteMapping("/delete/{productid}")
//	public ResponseEntity<MainProductResponse> deleteCategory(@PathVariable("productid") Long productId) {
//		MainProductResponse response = productService.deleteProduct(productId);
//		
//		return ResponseEntity.ok(response);
//		
//	}

	
//	@GetMapping("/all")
//	public ResponseEntity<MainProductResponse> getProducts () {
//		MainProductResponse response = productService.getProducts();
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	@PostMapping("/variant")
//	public ResponseEntity<MainProductResponse> createvariant (@RequestBody CreateVariantRequest req){
//		MainProductResponse response = productService.createVariant(req);
//		
//
//		return ResponseEntity.ok(response);
//	}
	
//	@GetMapping("/variant/all")
//	public ResponseEntity<MainProductResponse> getVariants () {
//		MainProductResponse response = productService.getVariants();
//		
//		return ResponseEntity.ok(response);
//		
//	}
	
//	@GetMapping("/variant/{variantid}")
//	public ResponseEntity<MainProductResponse> getVariant(@PathVariable("variantid") Long variantId) {
//	    
//	    MainProductResponse response = productService.getVariant(variantId);
//	    return ResponseEntity.ok(response);
//	}
	
//	@DeleteMapping("/variant/delete/{variantid}")
//	public ResponseEntity<MainProductResponse> deleteVariant(@PathVariable("variantid") Long variantId) {
//		MainProductResponse response = productService.deleteVariant(variantId);
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	@PostMapping("/variant/item")
//	public ResponseEntity<MainProductResponse> createItem (@RequestBody CreateItemRequest req){
//		MainProductResponse response = productService.createItem(req);
//		
//
//		return ResponseEntity.ok(response);
//	}
//	@GetMapping("/variant/item/{itemid}")
//	public ResponseEntity<MainProductResponse> getItem (@PathVariable("itemid") Long itemId){
//		MainProductResponse response = productService.getItem(itemId);
//		
//
//		return ResponseEntity.ok(response);
//	}
//	@GetMapping("/variant/item/all")
//	public ResponseEntity<MainProductResponse> getItems (){
//		MainProductResponse response = productService.getItems();
//		
//
//		return ResponseEntity.ok(response);
//	}
//	
//	@DeleteMapping("/item/delete/{itemid}")
//	public ResponseEntity<MainProductResponse> deleteItem(@PathVariable("itemid") Long itemId) {
//		MainProductResponse response = productService.deleteItem(itemId);
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	
//	// attribute 
//	
//	@PostMapping("/attribute")
//	public ResponseEntity<MainProductResponse> createAttribute (@RequestBody CreateAttributeReq req){
//		MainProductResponse response = productService.createAttribute(req);
//		
//
//		return ResponseEntity.ok(response);
//	}
//	@GetMapping("/attribute/{attributeid}")
//	public ResponseEntity<MainProductResponse> getAttribute(@PathVariable("attributeid") Long attributeId) {
//	    
//	    MainProductResponse response = productService.getAttribute(attributeId);
//	    return ResponseEntity.ok(response);
//	}
//	@GetMapping("/attribute/all")
//	public ResponseEntity<MainProductResponse> getAttributes() {
//	    
//	    MainProductResponse response = productService.getAttributes();
//	    return ResponseEntity.ok(response);
//	}
//	
//	@DeleteMapping("/attribute/delete/{attributeid}")
//	public ResponseEntity<MainProductResponse> deleteAttribute(@PathVariable("attributeid") Long attributeId) {
//		MainProductResponse response = productService.deleteAttribute(attributeId);
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	
//	
//	
//	
//	@PostMapping("/value")
//	public ResponseEntity<MainProductResponse> createAttributeValue (@RequestBody CreateAttributeValueReq req){
//		MainProductResponse response = productService.createAttributeValue(req);
//		
//
//		return ResponseEntity.ok(response);
//	}
//	@GetMapping("/variant/item/{itemid}/attribute/{attributeid}")
//	public ResponseEntity<MainProductResponse> getAttributeValue (@PathVariable("itemid") Long itemId, @PathVariable("attributeid") Long attributeId){
//		MainProductResponse response = productService.getAttributeValue(itemId, attributeId);
//		
//
//		return ResponseEntity.ok(response);
//	}
//	@GetMapping("/attribute/value")
//	public ResponseEntity<MainProductResponse> getAttributeValues() {
//	    
//	    MainProductResponse response = productService.getAttributeValues();
//	    return ResponseEntity.ok(response);
//	}
//	
//	@GetMapping("/attributeAndValue/{itemid}")
//	public ResponseEntity<MainProductResponse> getAttributeAndValues(@PathVariable("itemid") Long itemId) {
//
//		MainProductResponse response = productService.getAttributeAndValues(itemId);
//		return ResponseEntity.ok(response);
//	}
//	
//	
//	@GetMapping("/attributeAndValue/itemName/{itemName}")
//	public ResponseEntity<MainProductResponse> findValuesByItemName(@PathVariable("itemName") String itemName) {
//
//		MainProductResponse response = productService.findValuesByItemName(itemName);
//		return ResponseEntity.ok(response);
//	}
//	
//	
//	@GetMapping("/attributeAndValue/itemSku/{itemSku}")
//	public ResponseEntity<MainProductResponse> findValuesByItemSku(@PathVariable("itemSku") String itemSku) {
//
//		MainProductResponse response = productService.findValuesByItemSku(itemSku);
//		return ResponseEntity.ok(response);
//	}
//	
	
//	@DeleteMapping("/value/delete/{valueid}")
//	public ResponseEntity<MainProductResponse> deleteValue(@PathVariable("valueid") Long valueId) {
//		MainProductResponse response = productService.deleteValue(valueId);
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	
	
	//populate controller
	
//	@GetMapping("/populateAttribute/{itemid}")
//	public ResponseEntity<MainProductResponse> getAttributeOnTheBasisOfItem(@PathVariable("itemid") Long itemId) {
//	    
//	    MainProductResponse response = productService.getAttributeOnTheBasisOfItem(itemId);
//	    return ResponseEntity.ok(response);
//	}
	
//	@GetMapping("/populateProduct/{categoryid}")
//	public ResponseEntity<MainProductResponse> getProductOnTheBasisOfCategory(@PathVariable("categoryid") Long categoryId) {
//	    
//	    MainProductResponse response = productService.getProductOnTheBasisOfCategory(categoryId);
//	    return ResponseEntity.ok(response);
//	}
	
//	@GetMapping("/populateVariant/{productid}")
//	public ResponseEntity<MainProductResponse> getVariantOnTheBasisOfProduct(@PathVariable("productid") Long productId) {
//	    
//	    MainProductResponse response = productService.getVariantOnTheBasisOfProduct(productId);
//	    return ResponseEntity.ok(response);
//	}
//	
	
	// for bulk Insertation data
//	@PostMapping("/bulk-products")
//	public ResponseEntity<MainProductResponse> insertBulkProducts(@RequestBody List<ProductRequest> products) {
//		MainProductResponse response =  productService.saveBulkProducts(products);
//	    return ResponseEntity.ok(response);
//	}

	
	//Validation
	/*resisted the duplicate value entry at individual item.*/
//	@GetMapping("/validateValue/{attributeid}")
//	public ResponseEntity<MainProductResponse> getValueOfIndividualItem(@PathVariable("attributeid") Long attributeId) {
//	    
//	    MainProductResponse response = productService.getValueOfIndividualItem(attributeId);
//	    return ResponseEntity.ok(response);
//	}

}
