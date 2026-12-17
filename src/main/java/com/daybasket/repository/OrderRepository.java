package com.daybasket.repository;

import com.daybasket.entity.Order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // ==========================================
    // 1. GET CUSTOMER ORDERS
    // ==========================================

    List<Order> findByCustomerIdOrderByCreatedAtDesc(
        Long customerId
    );

    // ==========================================
    // 2. GET A SPECIFIC CUSTOMER ORDER
    // ==========================================

    Optional<Order> findByIdAndCustomerId(
        Long id,
        Long customerId
    );

    // ==========================================
    // 3. FIND ORDER USING ORDER NUMBER
    // ==========================================

    Optional<Order> findByOrderNumberAndCustomerId(
        String orderNumber,
        Long customerId
    );

    // ==========================================
    // 4. CHECK DUPLICATE ORDER NUMBER
    // ==========================================

    boolean existsByOrderNumber(String orderNumber);

    // ==========================================
    // 5. ADMIN - GET CUSTOMER ORDER HISTORY
    // ==========================================

    @Query("""
        SELECT DISTINCT o
        FROM Order o
        JOIN FETCH o.customer c
        JOIN FETCH c.user u
        LEFT JOIN FETCH o.items i
        WHERE c.id = :customerId
        ORDER BY o.createdAt DESC
        """)
    List<Order> findAdminCustomerOrderHistory(
        @Param("customerId") Long customerId
    );

    // ==========================================
    // 6. DELIVERY PARTNER - COUNT ASSIGNED ORDERS
    // ==========================================

    long countByDeliveryPartner_Id(
        Long partnerId
    );

    // ==========================================
    // 7. DELIVERY PARTNER - COUNT COMPLETED DELIVERIES
    // ==========================================

    long countByDeliveryPartner_IdAndStatusIgnoreCase(
        Long partnerId,
        String status
    );
}