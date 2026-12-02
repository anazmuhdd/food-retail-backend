package com.foodretail.controller;

import com.foodretail.dto.MenuDtos.FoodItemResponse;
import com.foodretail.service.MenuService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public ResponseEntity<List<FoodItemResponse>> getMenu(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(menuService.getPublicMenu(category, search));
    }
}
