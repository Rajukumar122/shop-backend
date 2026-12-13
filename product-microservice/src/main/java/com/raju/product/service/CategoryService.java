package com.raju.product.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.raju.product.entity.Category;
import com.raju.product.entity.Product;
import com.raju.product.repository.CategoryRepository;
import com.raju.product.dto.CreateCategoryRequest;
import com.raju.product.dto.MainProductResponse;

@Service
public class CategoryService {

	private final CategoryRepository categoryRepository;
    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);


	public CategoryService(CategoryRepository categoryRepository) {
		this.categoryRepository = categoryRepository;

	}

	public MainProductResponse createCategory(CreateCategoryRequest req) {
	    log.info("➡️ Entering createCategory with request: {}", req);

	    MainProductResponse response = new MainProductResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    if (null == req || null == req.getCategoryName() || null == req.getCategoryDescription()
	            || req.getCategoryName().isEmpty() || req.getCategoryDescription().isEmpty()) {
	        metaData.put("MESSAGE", "Please fill all the necessary details.");
	        metaData.put("ERR-CODE", "EMPT-CAT-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: Missing categoryName or categoryDescription in request: {}", req);
	        return response;
	    }

	    // For validation
	    List<Category> optional = categoryRepository.searchByCategory(req.getCategoryName());
	    if (null != optional && !optional.isEmpty()) {
	        metaData.put("MESSAGE", "This Category is already present, Either update value or take another parameter.");
	        metaData.put("ERR-CODE", "VAL-PRST-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Duplicate category found with name: {}", req.getCategoryName());
	        return response;
	    }

	    Category category = new Category();
	    category.setCategory(req.getCategoryName());
	    category.setCategoryDescription(req.getCategoryDescription());
	    category.setIsActive(req.getIsActive());
	    category.setCreatedBy("SYSTEM");

	    Category saved = categoryRepository.save(category);
	    log.debug("✅ Category saved successfully with ID: {}", saved.getCategoryId());

	    data.put("Category", saved);

	    metaData.put("MESSAGE", "Category has been saved.");
	    metaData.put("SUCC-CODE", "SVD-CAT-DTL");
	    response.setMetaData(metaData);
	    response.setData(data);

	    log.info("⬅️ Returning response from createCategory: {}", response);
	    return response;
	}

//	public MainProductResponse createCategory(CreateCategoryRequest req) {
//
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//
//		if (null == req || null == req.getCategoryName() || null == req.getCategoryDescription()
//				|| req.getCategoryName().isEmpty() || req.getCategoryDescription().isEmpty()) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-CAT-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//		
//		// For validation
//		List<Category> optional = categoryRepository.searchByCategory(req.getCategoryName());
//
//		if (null != optional && !optional.isEmpty()) {
//			metaData.put("MESSAGE",
//					"This Category is already present, Either update value or take another parameter.");
//			metaData.put("ERR-CODE", "VAL-PRST-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		Category category = new Category();
//
//
//		category.setCategory(req.getCategoryName());
//		category.setCategoryDescription(req.getCategoryDescription());
//		category.setIsActive(req.getIsActive());
//		category.setCreatedBy("SYSTEM");
//		Category saved = categoryRepository.save(category);
//
//		data.put("Category", saved);
//
//		metaData.put("MESSAGE", "Category has been saved.");
//		metaData.put("SUCC-CODE", "SVD-CAT-DTL");
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
	
	public MainProductResponse getCategory(Long categoryId) {
	    log.info("➡️ Entering getCategory with categoryId: {}", categoryId);

	    MainProductResponse response = new MainProductResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    if (null == categoryId) {
	        metaData.put("MESSAGE", "Please fill all the necessary details.");
	        metaData.put("ERR-CODE", "EMPT-CAT-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: categoryId is null");
	        return response;
	    }

	    Optional<Category> optional = categoryRepository.findById(categoryId);
	    if (optional.isEmpty()) {
	        metaData.put("MESSAGE", "Category Not Found");
	        metaData.put("SUCC-CODE", "EMPT-CAT-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ No category found with ID: {}", categoryId);
	        return response;
	    }

	    data.put("Category", optional.get());
	    metaData.put("MESSAGE", "Category has been found.");
	    metaData.put("SUCC-CODE", "GET-CAT-DTL");
	    response.setMetaData(metaData);
	    response.setData(data);

	    log.info("⬅️ Returning response from getCategory: {}", response);
	    return response;
	}


//	public MainProductResponse getCategory(Long catgeoryId) {
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//		if (null == catgeoryId) {
//			metaData.put("MESSAGE", "Please fill all the necessary details.");
//			metaData.put("ERR-CODE", "EMPT-CAT-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//		Optional<Category> optional = categoryRepository.findById(catgeoryId);
//
//		if (optional.isEmpty()) {
//			metaData.put("MESSAGE", "Category Not Found");
//			metaData.put("SUCC-CODE", "EMPT-CAT-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		data.put("Category", optional.get());
//
//		metaData.put("MESSAGE", "Category has been found.");
//		metaData.put("SUCC-CODE", "GET-CAT-DTL");
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
	
	public MainProductResponse getCategories() {
	    log.info("➡️ Entering getCategories");

	    MainProductResponse response = new MainProductResponse();
	    Map<String, Object> data = new HashMap<>();
	    Map<String, Object> metaData = new HashMap<>();

	    List<Category> optional = categoryRepository.findAll();
	    log.debug("Fetched {} categories from repository", (optional != null ? optional.size() : 0));

	    if (optional.isEmpty()) {
	        metaData.put("MESSAGE", "None of the categories have been found");
	        metaData.put("SUCC-CODE", "EMPT-CAT-DTL");
	        response.setMetaData(metaData);
	        log.warn("⚠️ No categories found in database");
	        return response;
	    }

	    data.put("Category", optional);

	    metaData.put("MESSAGE", "Categories found.");
	    metaData.put("SUCC-CODE", "GET-CATS-DTL");
	    response.setMetaData(metaData);
	    response.setData(data);

	    log.info("⬅️ Returning response from getCategories: {}", response);
	    return response;
	}


//	public MainProductResponse getCategories() {
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> data = new HashMap<>();
//		Map<String, Object> metaData = new HashMap<>();
//		
//		List<Category> optional = categoryRepository.findAll();
//
//		if (optional.isEmpty()) {
//			metaData.put("MESSAGE", "None of the categories have been found");
//			metaData.put("SUCC-CODE", "EMPT-CAT-DTL");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		data.put("Category", optional);
//
//		metaData.put("MESSAGE", "Categories found.");
//		metaData.put("SUCC-CODE", "GET-CATS-DTL");
//		response.setMetaData(metaData);
//		response.setData(data);
//
//		return response;
//	}
	
	public MainProductResponse deleteCategory(Long categoryId) {
	    log.info("➡️ Entering deleteCategory with categoryId: {}", categoryId);

	    MainProductResponse response = new MainProductResponse();
	    Map<String, Object> metaData = new HashMap<>();

	    if (null == categoryId) {
	        metaData.put("MESSAGE", "Please provide category ID.");
	        metaData.put("ERR-CODE", "INV-CAT-ID");
	        response.setMetaData(metaData);
	        log.warn("⚠️ Validation failed: categoryId is null");
	        return response;
	    }

	    try {
	        List<Product> product = categoryRepository.findCategoryByProduct(categoryId);
	        log.debug("Fetched {} products associated with categoryId: {}", (product != null ? product.size() : 0), categoryId);

	        if (!product.isEmpty()) {
	            metaData.put("MESSAGE", "This Category is already associated Product, Please delete product first.");
	            metaData.put("ERR-CODE", "VAD-CAT-DTL");
	            response.setMetaData(metaData);
	            log.warn("⚠️ Category {} cannot be deleted because it is associated with products", categoryId);
	            return response;
	        }

	        Optional<Category> optional = categoryRepository.findById(categoryId);
	        if (optional.isEmpty()) {
	            metaData.put("MESSAGE", "Category not found.");
	            metaData.put("ERR-CODE", "CAT-NOT-FOUND");
	            response.setMetaData(metaData);
	            log.warn("⚠️ No category found with ID: {}", categoryId);
	            return response;
	        }

	        categoryRepository.deleteById(categoryId);
	        log.info("✅ Category deleted successfully with ID: {}", categoryId);

	        metaData.put("MESSAGE", "Category has been deleted successfully.");
	        metaData.put("SUCC-CODE", "DEL-CAT-DTL");
	        response.setMetaData(metaData);

	        log.info("⬅️ Returning response from deleteCategory: {}", response);
	        return response;
	    } catch (Exception e) {
	        metaData.put("MESSAGE", "Error deleting category: " + e.getMessage());
	        metaData.put("ERR-CODE", "DEL-CAT-ERR");
	        response.setMetaData(metaData);
	        log.error("❌ Exception while deleting category with ID: {}", categoryId, e);
	        return response;
	    }
	}


//	public MainProductResponse deleteCategory(Long categoryId) {
//		MainProductResponse response = new MainProductResponse();
//		Map<String, Object> metaData = new HashMap<>();
//
//		if (null == categoryId) {
//			metaData.put("MESSAGE", "Please provide category ID.");
//			metaData.put("ERR-CODE", "INV-CAT-ID");
//			response.setMetaData(metaData);
//			return response;
//		}
//
//		try {
//			
//			List<Product> product = categoryRepository.findCategoryByProduct(categoryId);
//			
//			if(!product.isEmpty()) {
//				metaData.put("MESSAGE", "This Category is already associated Product ,Please delete product .");
//				metaData.put("ERR-CODE", "VAD-CAT-DTL");
//				response.setMetaData(metaData);
//				return response;
//			}
//			
//			Optional<Category> optional = categoryRepository.findById(categoryId);
//
//			if (optional.isEmpty()) {
//				metaData.put("MESSAGE", "Category not found.");
//				metaData.put("ERR-CODE", "CAT-NOT-FOUND");
//				response.setMetaData(metaData);
//				return response;
//			}
//
//			categoryRepository.deleteById(categoryId);
//
//			metaData.put("MESSAGE", "Category has been deleted successfully.");
//			metaData.put("SUCC-CODE", "DEL-CAT-DTL");
//			response.setMetaData(metaData);
//
//			return response;
//		} catch (Exception e) {
//			metaData.put("MESSAGE", "Error deleting category: " + e.getMessage());
//			metaData.put("ERR-CODE", "DEL-CAT-ERR");
//			response.setMetaData(metaData);
//			return response;
//		}
//	}
}
