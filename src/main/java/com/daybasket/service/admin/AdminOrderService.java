package com.daybasket.service.admin;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AdminOrderService {

    private final JdbcTemplate jdbcTemplate;

    private static final Set<String> ORDER_STATUSES = Set.of(
        "PLACED",
        "CONFIRMED",
        "PACKED",
        "OUT_FOR_DELIVERY",
        "DELIVERED",
        "CANCELLED"
    );

    private static final Map<String, Set<String>> ALLOWED_TRANSITIONS =
        Map.of(
            "PLACED", Set.of("CONFIRMED", "CANCELLED"),
            "CONFIRMED", Set.of("PACKED", "CANCELLED"),
            "PACKED", Set.of("OUT_FOR_DELIVERY", "CANCELLED"),
            "OUT_FOR_DELIVERY", Set.of("DELIVERED"),
            "DELIVERED", Set.of(),
            "CANCELLED", Set.of()
        );

    public AdminOrderService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ---------------------------------------------------------
    // GET ALL ORDERS OR FILTER BY STATUS
    // ---------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getOrders(String status) {

        List<Map<String, Object>> orders;

        if (status == null || status.isBlank()
                || "ALL".equalsIgnoreCase(status.trim())) {

            orders = jdbcTemplate.queryForList("""
                SELECT
                    o.id AS "orderId",
                    o.order_number AS "orderNumber",
                    o.customer_id AS "customerId",
                    cu.full_name AS "customerName",
                    cu.email AS "customerEmail",
                    cu.phone AS "customerPhone",
                    o.delivery_partner_user_id AS "deliveryPartnerId",
                    dp.full_name AS "deliveryPartnerName",
                    o.total_amount AS "totalAmount",
                    o.status AS "status",
                    o.payment_method AS "paymentMethod",
                    o.payment_status AS "paymentStatus",
                    o.delivery_address AS "deliveryAddress",
                    o.created_at AS "orderedAt"
                FROM orders o
                JOIN customers c ON c.id = o.customer_id
                JOIN users cu ON cu.id = c.user_id
                LEFT JOIN users dp
                    ON dp.id = o.delivery_partner_user_id
                ORDER BY o.created_at DESC
                """);

        } else {

            String normalizedStatus =
                status.trim().toUpperCase(Locale.ROOT);

            if (!ORDER_STATUSES.contains(normalizedStatus)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status"
                );
            }

            orders = jdbcTemplate.queryForList("""
                SELECT
                    o.id AS "orderId",
                    o.order_number AS "orderNumber",
                    o.customer_id AS "customerId",
                    cu.full_name AS "customerName",
                    cu.email AS "customerEmail",
                    cu.phone AS "customerPhone",
                    o.delivery_partner_user_id AS "deliveryPartnerId",
                    dp.full_name AS "deliveryPartnerName",
                    o.total_amount AS "totalAmount",
                    o.status AS "status",
                    o.payment_method AS "paymentMethod",
                    o.payment_status AS "paymentStatus",
                    o.delivery_address AS "deliveryAddress",
                    o.created_at AS "orderedAt"
                FROM orders o
                JOIN customers c ON c.id = o.customer_id
                JOIN users cu ON cu.id = c.user_id
                LEFT JOIN users dp
                    ON dp.id = o.delivery_partner_user_id
                WHERE o.status = ?
                ORDER BY o.created_at DESC
                """, normalizedStatus);
        }

        for (Map<String, Object> order : orders) {

            Long orderId =
                ((Number) order.get("orderId")).longValue();

            order.put("items", getOrderItems(orderId));
        }

        return orders;
    }

    // ---------------------------------------------------------
    // GET COMPLETE ORDER DETAILS
    // ---------------------------------------------------------

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderDetails(Long orderId) {

        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT
                    o.id AS "orderId",
                    o.order_number AS "orderNumber",
                    o.customer_id AS "customerId",
                    cu.full_name AS "customerName",
                    cu.email AS "customerEmail",
                    cu.phone AS "customerPhone",
                    o.delivery_partner_user_id AS "deliveryPartnerId",
                    dp.full_name AS "deliveryPartnerName",
                    o.total_amount AS "totalAmount",
                    o.status AS "status",
                    o.payment_method AS "paymentMethod",
                    o.payment_status AS "paymentStatus",
                    o.delivery_address AS "deliveryAddress",
                    o.created_at AS "orderedAt",
                    o.updated_at AS "updatedAt"
                FROM orders o
                JOIN customers c ON c.id = o.customer_id
                JOIN users cu ON cu.id = c.user_id
                LEFT JOIN users dp
                    ON dp.id = o.delivery_partner_user_id
                WHERE o.id = ?
                """, orderId);

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            );
        }

        Map<String, Object> order =
            new LinkedHashMap<>(results.get(0));

        order.put("items", getOrderItems(orderId));

        return order;
    }

    // ---------------------------------------------------------
    // GET PRODUCTS BELONGING TO AN ORDER
    // ---------------------------------------------------------

    private List<Map<String, Object>> getOrderItems(Long orderId) {

        return jdbcTemplate.queryForList("""
            SELECT
                oi.id AS "itemId",
                oi.product_id AS "productId",
                oi.product_name AS "productName",
                oi.product_sku AS "productSku",
                oi.quantity AS "quantity",
                oi.unit AS "unit",
                oi.unit_price AS "unitPrice",
                oi.subtotal AS "subtotal"
            FROM order_items oi
            WHERE oi.order_id = ?
            ORDER BY oi.id
            """, orderId);
    }

    // ---------------------------------------------------------
    // UPDATE ORDER STATUS
    // ---------------------------------------------------------

    @Transactional
    public String updateOrderStatus(Long orderId, String status) {

        if (status == null || status.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Order status is required"
            );
        }

        String newStatus =
            status.trim().toUpperCase(Locale.ROOT);

        if (!ORDER_STATUSES.contains(newStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid order status"
            );
        }

        // Lock the order row to prevent concurrent modifications.
        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT
                    status,
                    payment_method,
                    payment_status
                FROM orders
                WHERE id = ?
                FOR UPDATE
                """, orderId);

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            );
        }

        Map<String, Object> order = results.get(0);

        String currentStatus =
            String.valueOf(order.get("status"));

        String paymentMethod =
            String.valueOf(order.get("payment_method"));

        String paymentStatus =
            String.valueOf(order.get("payment_status"));

        if (currentStatus.equals(newStatus)) {
            return "Order is already in " + newStatus + " status";
        }

        Set<String> allowedNextStatuses =
            ALLOWED_TRANSITIONS.get(currentStatus);

        if (allowedNextStatuses == null
                || !allowedNextStatuses.contains(newStatus)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cannot change order status from "
                    + currentStatus + " to " + newStatus
            );
        }

        // Restore stock only if stock was previously deducted.
        if ("CANCELLED".equals(newStatus)) {

            boolean stockWasDeducted =
                "COD".equalsIgnoreCase(paymentMethod)
                || "PAID".equalsIgnoreCase(paymentStatus);

            if (stockWasDeducted) {
                restoreProductStock(orderId);
            }
        }

        jdbcTemplate.update("""
            UPDATE orders
            SET status = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """, newStatus, orderId);

        return "Order status updated from "
            + currentStatus + " to " + newStatus;
    }

    // ---------------------------------------------------------
    // RESTORE PRODUCT STOCK FOR CANCELLED ORDER
    // ---------------------------------------------------------

    private void restoreProductStock(Long orderId) {

        String orderNumber = jdbcTemplate.queryForObject("""
            SELECT order_number
            FROM orders
            WHERE id = ?
            """, String.class, orderId);

        if (orderNumber == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order number not found"
            );
        }

        // Aggregate quantities by product.
        List<Map<String, Object>> items =
            jdbcTemplate.queryForList("""
                SELECT
                    product_id,
                    SUM(quantity) AS total_quantity
                FROM order_items
                WHERE order_id = ?
                  AND product_id IS NOT NULL
                GROUP BY product_id
                ORDER BY product_id
                """, orderId);

        if (items.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No products found for stock restoration"
            );
        }

        for (Map<String, Object> item : items) {

            Long productId =
                ((Number) item.get("product_id")).longValue();

            int quantity =
                ((Number) item.get("total_quantity")).intValue();

            if (quantity <= 0) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid product quantity for stock restoration"
                );
            }

            // Lock product row before modifying stock.
            List<Map<String, Object>> products =
                jdbcTemplate.queryForList("""
                    SELECT
                        name,
                        sku,
                        stock_quantity
                    FROM products
                    WHERE id = ?
                    FOR UPDATE
                    """, productId);

            if (products.isEmpty()) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product not found: " + productId
                );
            }

            Map<String, Object> product = products.get(0);

            String productName =
                String.valueOf(product.get("name"));

            // Preserve SQL NULL instead of converting it to "null".
            String productSku =
                product.get("sku") != null
                    ? product.get("sku").toString()
                    : null;

            int previousStock =
                ((Number) product.get("stock_quantity")).intValue();

            int newStock;

            try {
                newStock = Math.addExact(previousStock, quantity);
            } catch (ArithmeticException ex) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock quantity overflow for product: " + productName
                );
            }

            // Update stock and product modification timestamp.
            int updated = jdbcTemplate.update("""
                UPDATE products
                SET stock_quantity = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, newStock, productId);

            if (updated != 1) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to restore stock for product: " + productName
                );
            }

            // Insert inventory audit history.
            // inventory_adjustments does not contain order_id.
            jdbcTemplate.update("""
                INSERT INTO inventory_adjustments (
                    product_id,
                    product_name,
                    product_sku,
                    adjustment_type,
                    quantity,
                    previous_stock,
                    new_stock,
                    reason,
                    created_at
                )
                VALUES (
                    ?, ?, ?, 'ORDER_CANCELLED',
                    ?, ?, ?, ?, CURRENT_TIMESTAMP
                )
                """,
                productId,
                productName,
                productSku,
                quantity,
                previousStock,
                newStock,
                "Stock restored for cancelled order " + orderNumber
            );
        }
    }

    // ---------------------------------------------------------
    // ASSIGN DELIVERY PARTNER
    // ---------------------------------------------------------

    @Transactional
    public String assignDeliveryPartner(
            Long orderId,
            Long partnerId) {

        // First lock the order to prevent concurrent status changes.
        List<Map<String, Object>> orders =
            jdbcTemplate.queryForList("""
                SELECT status
                FROM orders
                WHERE id = ?
                FOR UPDATE
                """, orderId);

        if (orders.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            );
        }

        String orderStatus =
            String.valueOf(orders.get(0).get("status"));

        if ("DELIVERED".equalsIgnoreCase(orderStatus)
                || "CANCELLED".equalsIgnoreCase(orderStatus)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cannot assign a delivery partner to a "
                    + orderStatus + " order"
            );
        }

        // Verify that the selected delivery partner exists and is active.
        Long partnerExists = jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM users u
            JOIN roles r ON r.id = u.role_id
            WHERE u.id = ?
              AND r.name = 'DELIVERY_PARTNER'
              AND u.is_active = TRUE
            """, Long.class, partnerId);

        if (partnerExists == null || partnerExists == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Active delivery partner not found"
            );
        }

        int updated = jdbcTemplate.update("""
            UPDATE orders
            SET delivery_partner_user_id = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """, partnerId, orderId);

        if (updated != 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Unable to assign delivery partner"
            );
        }

        return "Delivery partner assigned successfully";
    }

    // ---------------------------------------------------------
    // MARK COD PAYMENT AS PAID
    // ---------------------------------------------------------

    @Transactional
    public String markCodPaymentAsPaid(Long orderId) {

        // Lock order before checking and updating payment status.
        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT
                    payment_method,
                    payment_status,
                    status
                FROM orders
                WHERE id = ?
                FOR UPDATE
                """, orderId);

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            );
        }

        Map<String, Object> order = results.get(0);

        String paymentMethod =
            String.valueOf(order.get("payment_method"));

        String paymentStatus =
            String.valueOf(order.get("payment_status"));

        String orderStatus =
            String.valueOf(order.get("status"));

        if (!"COD".equalsIgnoreCase(paymentMethod)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This action is only available for COD orders"
            );
        }

        if (!"DELIVERED".equalsIgnoreCase(orderStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only delivered orders can be marked as paid"
            );
        }

        if ("PAID".equalsIgnoreCase(paymentStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "COD payment is already marked as paid"
            );
        }

        if (!"PENDING".equalsIgnoreCase(paymentStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This order cannot be marked as paid"
            );
        }

        jdbcTemplate.update("""
            UPDATE orders
            SET payment_status = 'PAID',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """, orderId);

        return "COD payment marked as paid successfully";
    }
}