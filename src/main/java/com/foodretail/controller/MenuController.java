package com.foodretail.controller;

import com.foodretail.dto.MenuDtos.FoodItemResponse;
import com.foodretail.service.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/menu")
@Tag(name = "Menu", description = "Public menu browsing")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    @Operation(summary = "Get public menu", description = "Lists active menu items with optional category and search filters")
    @SecurityRequirements
    public ResponseEntity<List<FoodItemResponse>> getMenu(
            @Parameter(description = "Optional category filter (e.g., Burgers, Drinks)") @RequestParam(required = false) String category,
            @Parameter(description = "Optional search keyword matching item name or description") @RequestParam(required = false) String search) {
        return ResponseEntity.ok(menuService.getPublicMenu(category, search));
    }
}
