package com.daybasket.service.partner;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PartnerService {

    private final JdbcTemplate jdbcTemplate;

    public PartnerService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ==========================================
    // 1. GET LOGGED-IN PARTNER
    // ==========================================

    private Long getPartnerId(String email) {

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );
        }

        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT
                    u.id,
                    u.full_name,
                    u.email,
                    u.phone,
                    u.is_active,
                    r.name AS role_name
                FROM users u
                JOIN roles r ON r.id = u.role_id
                WHERE LOWER(u.email) = LOWER(?)
                """, email.trim());

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Partner account not found"
            );
        }

        Map<String, Object> partner = results.get(0);

        if (!"DELIVERY_PARTNER".equalsIgnoreCase(
                String.valueOf(partner.get("role_name")))) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Delivery partner access required"
            );
        }

        if (!Boolean.TRUE.equals(partner.get("is_active"))) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Your delivery partner account is inactive"
            );
        }

        return ((Number) partner.get("id")).longValue();
    }

    // ==========================================
    // 2. GET PARTNER PROFILE
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getProfile(String email) {

        Long partnerId = getPartnerId(email);

        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT
                    id AS "partnerId",
                    full_name AS "fullName",
                    email,
                    phone,
                    is_active AS "isActive",
                    created_at AS "joinedAt"
                FROM users
                WHERE id = ?
                """, partnerId);

        return new LinkedHashMap<>(results.get(0));
    }

    // ==========================================
    // 3. GET PARTNER DASHBOARD
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard(String email) {

        Long partnerId = getPartnerId(email);

        Map<String, Object> stats =
            jdbcTemplate.queryForMap("""
                SELECT
                    COUNT(*) AS "totalAssigned",
                    COUNT(*) FILTER (
                        WHERE UPPER(status) = 'OUT_FOR_DELIVERY'
                    ) AS "pendingDeliveries",
                    COUNT(*) FILTER (
                        WHERE UPPER(status) = 'DELIVERED'
                    ) AS "completedDeliveries",
                    COUNT(*) FILTER (
                        WHERE UPPER(status) = 'PACKED'
                    ) AS "readyForPickup"
                FROM orders
                WHERE delivery_partner_user_id = ?
                """, partnerId);

        Map<String, Object> response = new LinkedHashMap<>(stats);

        response.put(
            "recentOrders",
            getPartnerOrdersById(partnerId, false)
                .stream()
                .limit(5)
                .toList()
        );

        response.put("earnings", getEarningsSummary(partnerId));

        return response;
    }

    // ==========================================
    // 4. GET ACTIVE / ASSIGNED ORDERS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyOrders(String email) {

        Long partnerId = getPartnerId(email);

        return getPartnerOrdersById(partnerId, false);
    }

    // ==========================================
    // 5. GET DELIVERY HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getDeliveryHistory(String email) {

        Long partnerId = getPartnerId(email);

        return getPartnerOrdersById(partnerId, true);
    }

    // ==========================================
    // 6. COMMON ORDER QUERY
    // ==========================================

    private List<Map<String, Object>> getPartnerOrdersById(
            Long partnerId,
            boolean history) {

        String statusCondition = history
            ? "AND UPPER(o.status) = 'DELIVERED'"
            : "AND UPPER(o.status) IN ('PACKED', 'OUT_FOR_DELIVERY')";

        List<Map<String, Object>> orders =
            jdbcTemplate.queryForList("""
                SELECT
                    o.id AS "orderId",
                    o.order_number AS "orderNumber",
                    o.customer_id AS "customerId",
                    cu.full_name AS "customerName",
                    cu.phone AS "customerPhone",
                    cu.email AS "customerEmail",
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
                WHERE o.delivery_partner_user_id = ?
                """ + statusCondition + """
                ORDER BY o.created_at DESC
                """, partnerId);

        for (Map<String, Object> order : orders) {

            Long orderId =
                ((Number) order.get("orderId")).longValue();

            order.put("items", getOrderItems(orderId));
        }

        return orders;
    }

    // ==========================================
    // 7. GET SPECIFIC ORDER DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderDetails(
            String email,
            Long orderId) {

        Long partnerId = getPartnerId(email);

        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT
                    o.id AS "orderId",
                    o.order_number AS "orderNumber",
                    o.customer_id AS "customerId",
                    cu.full_name AS "customerName",
                    cu.phone AS "customerPhone",
                    cu.email AS "customerEmail",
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
                WHERE o.id = ?
                  AND o.delivery_partner_user_id = ?
                """, orderId, partnerId);

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found or not assigned to you"
            );
        }

        Map<String, Object> order =
            new LinkedHashMap<>(results.get(0));

        order.put("items", getOrderItems(orderId));

        return order;
    }

    // ==========================================
    // 8. GET ORDER ITEMS
    // ==========================================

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

    // ==========================================
    // 9. UPDATE DELIVERY STATUS
    // ==========================================

    @Transactional
    public Map<String, String> updateDeliveryStatus(
            String email,
            Long orderId,
            String newStatus) {

        Long partnerId = getPartnerId(email);

        if (newStatus == null
                || !"DELIVERED".equalsIgnoreCase(newStatus.trim())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Delivery partner can only mark orders as DELIVERED"
            );
        }

        List<Map<String, Object>> results =
            jdbcTemplate.queryForList("""
                SELECT status
                FROM orders
                WHERE id = ?
                  AND delivery_partner_user_id = ?
                FOR UPDATE
                """, orderId, partnerId);

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found or not assigned to you"
            );
        }

        String currentStatus =
            String.valueOf(results.get(0).get("status"));

        if ("DELIVERED".equalsIgnoreCase(currentStatus)) {

            return Map.of(
                "message",
                "Order has already been delivered",
                "status",
                "DELIVERED"
            );
        }

        if (!"OUT_FOR_DELIVERY".equalsIgnoreCase(currentStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only OUT_FOR_DELIVERY orders can be marked as DELIVERED"
            );
        }

        int updated = jdbcTemplate.update("""
            UPDATE orders
            SET status = 'DELIVERED',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND delivery_partner_user_id = ?
              AND UPPER(status) = 'OUT_FOR_DELIVERY'
            """, orderId, partnerId);

        if (updated != 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Unable to update delivery status"
            );
        }

        // Create one earning record for this completed delivery.
        // The current rate is copied into the earning record.
        createDeliveryEarning(partnerId, orderId);

        return Map.of(
            "message",
            "Order delivered successfully. Earning recorded.",
            "status",
            "DELIVERED"
        );
    }

    // ==========================================
    // 10. CREATE DELIVERY EARNING
    // ==========================================

    private void createDeliveryEarning(Long partnerId, Long orderId) {

        jdbcTemplate.update("""
            INSERT INTO partner_earnings (
                partner_user_id,
                order_id,
                earning_rate,
                earning_amount,
                earned_at
            )
            SELECT
                ?,
                ?,
                COALESCE(
                    (
                        SELECT earning_rate
                        FROM partner_earning_rates
                        WHERE partner_user_id = ?
                    ),
                    40.00
                ),
                COALESCE(
                    (
                        SELECT earning_rate
                        FROM partner_earning_rates
                        WHERE partner_user_id = ?
                    ),
                    40.00
                ),
                CURRENT_TIMESTAMP
            ON CONFLICT (order_id) DO NOTHING
            """,
            partnerId,
            orderId,
            partnerId,
            partnerId
        );
    }

    // ==========================================
    // 11. GET PARTNER EARNINGS SUMMARY
    // ==========================================

    private Map<String, Object> getEarningsSummary(Long partnerId) {

        return jdbcTemplate.queryForMap("""
            SELECT
                COALESCE(
                    (
                        SELECT earning_rate
                        FROM partner_earning_rates
                        WHERE partner_user_id = ?
                    ),
                    40.00
                ) AS "currentRate",

                COALESCE(
                    (
                        SELECT SUM(earning_amount)
                        FROM partner_earnings
                        WHERE partner_user_id = ?
                    ),
                    0.00
                ) AS "totalEarned",

                COALESCE(
                    (
                        SELECT SUM(amount)
                        FROM partner_payments
                        WHERE partner_user_id = ?
                    ),
                    0.00
                ) AS "totalPaid",

                COALESCE(
                    (
                        SELECT SUM(earning_amount)
                        FROM partner_earnings
                        WHERE partner_user_id = ?
                    ),
                    0.00
                )
                -
                COALESCE(
                    (
                        SELECT SUM(amount)
                        FROM partner_payments
                        WHERE partner_user_id = ?
                    ),
                    0.00
                ) AS "pendingBalance"
            """,
            partnerId,
            partnerId,
            partnerId,
            partnerId,
            partnerId
        );
    }

    // ==========================================
    // 12. GET PARTNER EARNINGS AND PAYMENT HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getEarnings(String email) {

        Long partnerId = getPartnerId(email);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("summary", getEarningsSummary(partnerId));

        response.put(
            "earningsHistory",
            jdbcTemplate.queryForList("""
                SELECT
                    pe.id AS "earningId",
                    pe.order_id AS "orderId",
                    o.order_number AS "orderNumber",
                    pe.earning_rate AS "earningRate",
                    pe.earning_amount AS "earningAmount",
                    pe.earned_at AS "earnedAt"
                FROM partner_earnings pe
                JOIN orders o ON o.id = pe.order_id
                WHERE pe.partner_user_id = ?
                ORDER BY pe.earned_at DESC
                """,
                partnerId
            )
        );

        response.put(
            "paymentHistory",
            jdbcTemplate.queryForList("""
                SELECT
                    id AS "paymentId",
                    amount,
                    payment_method AS "paymentMethod",
                    reference_number AS "referenceNumber",
                    notes,
                    paid_at AS "paidAt"
                FROM partner_payments
                WHERE partner_user_id = ?
                ORDER BY paid_at DESC
                """,
                partnerId
            )
        );

        return response;
    }
}