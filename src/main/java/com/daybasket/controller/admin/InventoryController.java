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
@PreAuthorize("hasAnyRole('ADMIN', 'DEMO_ADMIN')")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // GET ALL INVENTORY
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getInventory() {
        return ResponseEntity.ok(
            inventoryService.getInventory()
        );
    }

    // GET INVENTORY ADJUSTMENT HISTORY
    @GetMapping("/adjustments")
    public ResponseEntity<List<Map<String, Object>>> getAdjustments(
            @RequestParam(required = false) Long productId) {

        return ResponseEntity.ok(
            inventoryService.getAdjustments(productId)
        );
    }

    // ADD OR REMOVE STOCK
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