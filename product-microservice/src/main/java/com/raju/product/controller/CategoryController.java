package com.raju.product.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raju.product.dto.CreateCategoryRequest;
import com.raju.product.dto.MainProductResponse;
import com.raju.product.service.CategoryService;

@RequestMapping("/category")
@RestController
public class CategoryController {

    private final CategoryService catService;
    private static final Logger log = LoggerFactory.getLogger(CategoryController.class);

    public CategoryController(CategoryService catService) {
        this.catService = catService;
    }

    @PostMapping
    public ResponseEntity<MainProductResponse> createCategory(@RequestBody CreateCategoryRequest req) {
        log.info("➡️ Received request to create category: {}", req);
        MainProductResponse response = catService.createCategory(req);
        log.info("⬅️ Returning response from createCategory: {}", response);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{categoryid}")
    public ResponseEntity<MainProductResponse> getCategory(@PathVariable("categoryid") Long categoryId) {
        log.info("➡️ Received request to get category with ID: {}", categoryId);
        MainProductResponse response = catService.getCategory(categoryId);
        log.info("⬅️ Returning response from getCategory: {}", response);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/all")
    public ResponseEntity<MainProductResponse> getCategories() {
        log.info("➡️ Received request to get all categories");
        MainProductResponse response = catService.getCategories();
        log.info("⬅️ Returning response from getCategories: {}", response);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete/{categoryid}")
    public ResponseEntity<MainProductResponse> deleteCategory(@PathVariable("categoryid") Long categoryId) {
        log.info("➡️ Received request to delete category with ID: {}", categoryId);
        MainProductResponse response = catService.deleteCategory(categoryId);
        log.info("⬅️ Returning response from deleteCategory: {}", response);
        return ResponseEntity.ok(response);
    }
}


//public class CategoryController {
//	
//	private final CategoryService catService;
//	
//	public CategoryController(CategoryService catService) {
//		this.catService = catService;
//		
//	}
//
//	@PostMapping
//	public ResponseEntity<MainProductResponse> createCategory (@RequestBody CreateCategoryRequest req) {
//		MainProductResponse response = catService.createCategory(req);
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	
//	@GetMapping("/{categoryid}")
//	public ResponseEntity<MainProductResponse> getCategory(@PathVariable("categoryid") Long categoryId) {
//	    
//	    MainProductResponse response = catService.getCategory(categoryId);
//	    return ResponseEntity.ok(response);
//	}
//
//	
//	@GetMapping("/all")
//	public ResponseEntity<MainProductResponse> getCategories () {
//		MainProductResponse response = catService.getCategories();
//		
//		return ResponseEntity.ok(response);
//		
//	}
//	
//	@DeleteMapping("/delete/{categoryid}")
//	public ResponseEntity<MainProductResponse> deleteCategory(@PathVariable("categoryid") Long categoryId) {
//		MainProductResponse response = catService.deleteCategory(categoryId);
//		
//		return ResponseEntity.ok(response);
//		
//	}
//}
