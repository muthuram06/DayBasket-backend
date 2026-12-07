package com.daybasket.controller.admin;

import com.daybasket.dto.admin.AdminDtos.OrderStatusRequest;
import com.daybasket.service.admin.AdminOrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    public AdminOrderController(AdminOrderService adminOrderService) {
        this.adminOrderService = adminOrderService;
    }

    // Get all orders or filter by status.
    @GetMapping
    public List<Map<String, Object>> getOrders(
            @RequestParam(required = false) String status) {

        return adminOrderService.getOrders(status);
    }

    // Get complete details of a specific order.
    @GetMapping("/{orderId}")
    public Map<String, Object> getOrderDetails(
            @PathVariable Long orderId) {

        return adminOrderService.getOrderDetails(orderId);
    }

    // Update order status.
    @PatchMapping("/{orderId}/status")
    public Map<String, String> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestBody OrderStatusRequest request) {

        return Map.of(
            "message",
            adminOrderService.updateOrderStatus(
                orderId,
                request.status()
            )
        );
    }

    // Assign delivery partner.
    @PatchMapping("/{orderId}/assign/{partnerId}")
    public Map<String, String> assignDeliveryPartner(
            @PathVariable Long orderId,
            @PathVariable Long partnerId) {

        return Map.of(
            "message",
            adminOrderService.assignDeliveryPartner(
                orderId,
                partnerId
            )
        );
    }

    // Mark a delivered COD order as paid.
    @PatchMapping("/{orderId}/cod-payment")
    public Map<String, String> markCodPaymentAsPaid(
            @PathVariable Long orderId) {

        return Map.of(
            "message",
            adminOrderService.markCodPaymentAsPaid(orderId)
        );
    }
}