package com.foodretail.service;

import com.foodretail.dto.MenuDtos.*;
import com.foodretail.entity.FoodItem;
import com.foodretail.exception.ApiException;
import com.foodretail.repository.FoodItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MenuService {

    private static final Logger log = LoggerFactory.getLogger(MenuService.class);

    private final FoodItemRepository foodItemRepository;

    public MenuService(FoodItemRepository foodItemRepository) {
        this.foodItemRepository = foodItemRepository;
    }

    public List<FoodItemResponse> getPublicMenu(String category, String search) {
        return foodItemRepository.findByActiveTrueOrderByCategoryAscNameAsc().stream()
                .filter(item -> category == null || category.isBlank() || category.equalsIgnoreCase("ALL")
                        || item.getCategory().equalsIgnoreCase(category.trim()))
                .filter(item -> search == null || search.isBlank()
                        || item.getName().toLowerCase().contains(search.trim().toLowerCase())
                        || (item.getDescription() != null && item.getDescription().toLowerCase().contains(search.trim().toLowerCase())))
                .map(this::toResponse)
                .toList();
    }

    public List<FoodItemResponse> getAllForAdmin() {
        return foodItemRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FoodItemResponse createItem(FoodItemRequest req) {
        FoodItem item = new FoodItem();
        applyRequest(item, req);
        FoodItem saved = foodItemRepository.save(item);
        log.info("[Menu] Created itemId={} name='{}' category='{}' price={} stock={}",
                saved.getId(), saved.getName(), saved.getCategory(), saved.getPrice(), saved.getStockQuantity());
        return toResponse(saved);
    }

    @Transactional
    public FoodItemResponse updateItem(Long id, FoodItemRequest req) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Food item not found"));
        applyRequest(item, req);
        FoodItem saved = foodItemRepository.save(item);
        log.info("[Menu] Updated itemId={} name='{}' price={} stock={}",
                saved.getId(), saved.getName(), saved.getPrice(), saved.getStockQuantity());
        return toResponse(saved);
    }

    @Transactional
    public FoodItemResponse adjustStock(Long id, StockAdjustRequest req) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Food item not found"));
        int previousStock = item.getStockQuantity();
        item.setStockQuantity(req.stockQuantity());
        if (req.active() != null) {
            item.setActive(req.active());
        }
        FoodItem saved = foodItemRepository.save(item);
        log.info("[Menu] Adjusted stock for itemId={} from {} to {} (active={})",
                saved.getId(), previousStock, saved.getStockQuantity(), saved.isActive());
        return toResponse(saved);
    }

    @Transactional
    public void deleteItem(Long id) {
        if (!foodItemRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Food item not found");
        }
        foodItemRepository.deleteById(id);
        log.info("[Menu] Deleted itemId={}", id);
    }

    private void applyRequest(FoodItem item, FoodItemRequest req) {
        item.setName(req.name().trim());
        item.setDescription(req.description() != null ? req.description().trim() : null);
        item.setCategory(req.category().trim());
        item.setPrice(req.price());
        item.setStockQuantity(req.stockQuantity());
        item.setPrepTimeMinutes(req.prepTimeMinutes());
        item.setImageUrl(req.imageUrl() != null && !req.imageUrl().isBlank() ? req.imageUrl().trim() : null);
        item.setActive(req.active() != null ? req.active() : true);
    }

    public FoodItemResponse toResponse(FoodItem item) {
        String badge;
        if (!item.isActive() || item.getStockQuantity() <= 0) {
            badge = "Sold Out";
        } else if (item.getStockQuantity() <= 5) {
            badge = "Low Stock";
        } else {
            badge = "In Stock";
        }
        return new FoodItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getCategory(),
                item.getPrice(),
                item.getStockQuantity(),
                item.getPrepTimeMinutes(),
                item.getImageUrl(),
                item.isActive(),
                badge
        );
    }
}
