package com.daybasket.controller.admin;

import com.daybasket.dto.inventory.InventoryAdjustmentRequest;
import com.daybasket.service.admin.InventoryService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/inventory")
@PreAuthorize("hasRole('ADMIN')")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // ==========================================
    // 1. GET ALL INVENTORY
    // GET /api/admin/inventory
    // ==========================================

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getInventory() {

        return ResponseEntity.ok(
            inventoryService.getInventory()
        );
    }

    // ==========================================
    // 2. GET INVENTORY ADJUSTMENT HISTORY
    // GET /api/admin/inventory/adjustments
    // Optional: ?productId=1
    // ==========================================

    @GetMapping("/adjustments")
    public ResponseEntity<List<Map<String, Object>>> getAdjustments(
            @RequestParam(required = false) Long productId) {

        return ResponseEntity.ok(
            inventoryService.getAdjustments(productId)
        );
    }

    // ==========================================
    // 3. ADD OR REMOVE STOCK
    // POST /api/admin/inventory/adjustments
    // ==========================================

    @PostMapping("/adjustments")
    public ResponseEntity<Map<String, Object>> adjustStock(
            @RequestBody InventoryAdjustmentRequest request) {

        Map<String, Object> response =
            inventoryService.adjustStock(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }
}