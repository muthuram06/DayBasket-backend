package com.daybasket.service.admin;

import com.daybasket.dto.inventory.InventoryAdjustmentRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class InventoryService {

    private final JdbcTemplate jdbcTemplate;

    public InventoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getInventory() {

        return jdbcTemplate.queryForList("""
            SELECT
                p.id AS "productId",
                p.name AS "productName",
                p.sku AS "sku",
                p.brand AS "brand",
                p.category_id AS "categoryId",
                c.name AS "categoryName",
                p.stock_quantity AS "stockQuantity",
                p.unit AS "unit",
                p.price AS "price",
                p.is_active AS "isActive",
                p.updated_at AS "updatedAt"
            FROM products p
            JOIN categories c ON c.id = p.category_id
            ORDER BY p.name ASC
            """);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAdjustments(Long productId) {

        if (productId == null) {
            return jdbcTemplate.queryForList("""
                SELECT
                    id AS "id",
                    product_id AS "productId",
                    product_name AS "productName",
                    product_sku AS "productSku",
                    adjustment_type AS "adjustmentType",
                    quantity AS "quantity",
                    previous_stock AS "previousStock",
                    new_stock AS "newStock",
                    reason AS "reason",
                    created_at AS "createdAt"
                FROM inventory_adjustments
                ORDER BY created_at DESC, id DESC
                LIMIT 300
                """);
        }

        return jdbcTemplate.queryForList("""
            SELECT
                id AS "id",
                product_id AS "productId",
                product_name AS "productName",
                product_sku AS "productSku",
                adjustment_type AS "adjustmentType",
                quantity AS "quantity",
                previous_stock AS "previousStock",
                new_stock AS "newStock",
                reason AS "reason",
                created_at AS "createdAt"
            FROM inventory_adjustments
            WHERE product_id = ?
            ORDER BY created_at DESC, id DESC
            LIMIT 300
            """, productId);
    }

    @Transactional
    public Map<String, Object> adjustStock(
            InventoryAdjustmentRequest request) {

        validateRequest(request);

        String type = request.adjustmentType()
            .trim()
            .toUpperCase(Locale.ROOT);

        if (!type.equals("ADD") && !type.equals("REMOVE")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Adjustment type must be ADD or REMOVE"
            );
        }

        List<Map<String, Object>> products =
            jdbcTemplate.queryForList("""
                SELECT
                    id,
                    name,
                    sku,
                    stock_quantity
                FROM products
                WHERE id = ?
                FOR UPDATE
                """, request.productId());

        if (products.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product not found"
            );
        }

        Map<String, Object> product = products.get(0);

        String productName = String.valueOf(product.get("name"));
        String productSku = String.valueOf(product.get("sku"));

        int previousStock =
            ((Number) product.get("stock_quantity")).intValue();

        int quantity = request.quantity();

        long calculatedStock = type.equals("ADD")
            ? (long) previousStock + quantity
            : (long) previousStock - quantity;

        if (calculatedStock < 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Insufficient stock. Available stock: " + previousStock
            );
        }

        if (calculatedStock > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Stock quantity exceeds the supported limit"
            );
        }

        int newStock = (int) calculatedStock;

        jdbcTemplate.update("""
            UPDATE products
            SET stock_quantity = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """, newStock, request.productId());

        String reason = request.reason().trim();

        jdbcTemplate.update("""
            INSERT INTO inventory_adjustments (
                product_id,
                product_name,
                product_sku,
                adjustment_type,
                quantity,
                previous_stock,
                new_stock,
                reason
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """,
            request.productId(),
            productName,
            productSku,
            type,
            quantity,
            previousStock,
            newStock,
            reason
        );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "Inventory updated successfully");
        response.put("productId", request.productId());
        response.put("productName", productName);
        response.put("adjustmentType", type);
        response.put("quantity", quantity);
        response.put("previousStock", previousStock);
        response.put("newStock", newStock);

        return response;
    }

    private void validateRequest(InventoryAdjustmentRequest request) {

        if (request == null || request.productId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Product is required"
            );
        }

        if (request.quantity() == null || request.quantity() <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Quantity must be greater than zero"
            );
        }

        if (request.adjustmentType() == null
                || request.adjustmentType().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Adjustment type is required"
            );
        }

        if (request.reason() == null || request.reason().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Adjustment reason is required"
            );
        }

        if (request.reason().trim().length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Adjustment reason cannot exceed 1000 characters"
            );
        }
    }
}