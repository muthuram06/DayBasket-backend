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

    // 1. All customers, without filters
    @Query("""
        SELECT c
        FROM Customer c
        JOIN FETCH c.user u
        JOIN FETCH u.role r
        WHERE UPPER(r.name) = 'CUSTOMER'
        ORDER BY u.createdAt DESC
        """)
    List<Customer> findAllAdminCustomers();

    // 2. Customers filtered by active status
    @Query("""
        SELECT c
        FROM Customer c
        JOIN FETCH c.user u
        JOIN FETCH u.role r
        WHERE UPPER(r.name) = 'CUSTOMER'
        AND u.isActive = :active
        ORDER BY u.createdAt DESC
        """)
    List<Customer> findAdminCustomersByActive(
        @Param("active") Boolean active
    );

    // 3. Customers searched by name, email or phone
    @Query("""
        SELECT c
        FROM Customer c
        JOIN FETCH c.user u
        JOIN FETCH u.role r
        WHERE UPPER(r.name) = 'CUSTOMER'
        AND (
            LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(u.phone, '')) LIKE
                LOWER(CONCAT('%', :keyword, '%'))
        )
        ORDER BY u.createdAt DESC
        """)
    List<Customer> searchAdminCustomers(
        @Param("keyword") String keyword
    );

    // 4. Customers searched and filtered by active status
    @Query("""
        SELECT c
        FROM Customer c
        JOIN FETCH c.user u
        JOIN FETCH u.role r
        WHERE UPPER(r.name) = 'CUSTOMER'
        AND (
            LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(u.phone, '')) LIKE
                LOWER(CONCAT('%', :keyword, '%'))
        )
        AND u.isActive = :active
        ORDER BY u.createdAt DESC
        """)
    List<Customer> searchAdminCustomersByActive(
        @Param("keyword") String keyword,
        @Param("active") Boolean active
    );
}