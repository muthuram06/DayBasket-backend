package com.daybasket.repository;

import com.daybasket.entity.Customer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    // Admin: retrieve only CUSTOMER role accounts.
    // Supports optional search and active/inactive filtering.
    @Query("""
        SELECT c
        FROM Customer c
        JOIN FETCH c.user u
        JOIN FETCH u.role r
        WHERE UPPER(r.name) = 'CUSTOMER'
        AND (
            :keyword IS NULL
            OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(u.phone, '')) LIKE
                LOWER(CONCAT('%', :keyword, '%'))
        )
        AND (
            :active IS NULL
            OR u.isActive = :active
        )
        ORDER BY u.createdAt DESC
        """)
    List<Customer> findAdminCustomers(
        @Param("keyword") String keyword,
        @Param("active") Boolean active
    );
}