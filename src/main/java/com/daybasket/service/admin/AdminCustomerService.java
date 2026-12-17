package com.daybasket.service.admin;

import com.daybasket.dto.admin.AdminCustomerAddressResponse;
import com.daybasket.dto.admin.AdminCustomerDetailResponse;
import com.daybasket.dto.admin.AdminCustomerOrderItemResponse;
import com.daybasket.dto.admin.AdminCustomerOrderResponse;
import com.daybasket.dto.admin.AdminCustomerResponse;

import com.daybasket.entity.Customer;
import com.daybasket.entity.CustomerAddress;
import com.daybasket.entity.Order;
import com.daybasket.entity.OrderItem;
import com.daybasket.entity.User;

import com.daybasket.repository.CustomerAddressRepository;
import com.daybasket.repository.CustomerRepository;
import com.daybasket.repository.OrderRepository;
import com.daybasket.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class AdminCustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminCustomerService(
            CustomerRepository customerRepository,
            CustomerAddressRepository customerAddressRepository,
            UserRepository userRepository,
            OrderRepository orderRepository) {

        this.customerRepository = customerRepository;
        this.customerAddressRepository = customerAddressRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    // ==========================================
    // 1. GET ALL CUSTOMERS
    // ==========================================

   
    @Transactional(readOnly = true)
    public List<AdminCustomerResponse> getCustomers(
            String search,
            Boolean active) {

        String keyword = search == null || search.isBlank()
            ? null
            : search.trim().toLowerCase(Locale.ROOT);

        List<Customer> customers;

        if (keyword == null && active == null) {
            customers = customerRepository.findAllAdminCustomers();

        } else if (keyword == null) {
            customers = customerRepository.findAdminCustomersByActive(active);

        } else if (active == null) {
            customers = customerRepository.searchAdminCustomers(keyword);

        } else {
            customers = customerRepository.searchAdminCustomersByActive(
                keyword,
                active
            );
        }

        return customers.stream()
            .map(this::mapToCustomerResponse)
            .toList();
    }


    // ==========================================
    // 2. GET CUSTOMER DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public AdminCustomerDetailResponse getCustomerDetails(
            Long customerId) {

        Customer customer = findCustomer(customerId);

        User user = customer.getUser();

        validateCustomerRole(user);

        // Fetch customer addresses
        List<AdminCustomerAddressResponse> addresses =
            customerAddressRepository
                .findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(
                    customer.getId()
                )
                .stream()
                .map(this::mapToAddressResponse)
                .toList();

        // Fetch customer's order history
        List<AdminCustomerOrderResponse> orders =
            orderRepository.findAdminCustomerOrderHistory(customerId)
                .stream()
                .map(this::mapToOrderResponse)
                .toList();

        return new AdminCustomerDetailResponse(
            customer.getId(),
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getPhone(),
            user.getIsActive(),
            user.getCreatedAt(),
            addresses,
            orders
        );
    }

    // ==========================================
    // 3. ACTIVATE / DEACTIVATE CUSTOMER
    // ==========================================

    @Transactional
    public AdminCustomerResponse updateCustomerStatus(
            Long customerId,
            Boolean active) {

        if (active == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Active status is required"
            );
        }

        Customer customer = findCustomer(customerId);

        User user = customer.getUser();

        validateCustomerRole(user);

        user.setIsActive(active);

        User savedUser = userRepository.save(user);

        return mapToCustomerResponse(customer, savedUser);
    }

    // ==========================================
    // 4. FIND CUSTOMER
    // ==========================================

    private Customer findCustomer(Long customerId) {

        if (customerId == null || customerId <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Valid customer ID is required"
            );
        }

        return customerRepository.findById(customerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Customer not found"
            ));
    }

    // ==========================================
    // 5. VERIFY CUSTOMER ROLE
    // ==========================================

    private void validateCustomerRole(User user) {

        if (user == null
                || user.getRole() == null
                || user.getRole().getName() == null
                || !"CUSTOMER".equalsIgnoreCase(
                    user.getRole().getName().trim()
                )) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Customer account not found"
            );
        }
    }

    // ==========================================
    // 6. MAP CUSTOMER RESPONSE
    // ==========================================

    private AdminCustomerResponse mapToCustomerResponse(
            Customer customer) {

        return mapToCustomerResponse(
            customer,
            customer.getUser()
        );
    }

    private AdminCustomerResponse mapToCustomerResponse(
            Customer customer,
            User user) {

        return new AdminCustomerResponse(
            customer.getId(),
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getPhone(),
            user.getIsActive(),
            user.getCreatedAt()
        );
    }

    // ==========================================
    // 7. MAP ADDRESS RESPONSE
    // ==========================================

    private AdminCustomerAddressResponse mapToAddressResponse(
            CustomerAddress address) {

        return new AdminCustomerAddressResponse(
            address.getId(),
            address.getAddressLine(),
            address.getCity(),
            address.getState(),
            address.getPincode(),
            address.getLandmark(),
            address.getIsDefault()
        );
    }

    // ==========================================
    // 8. MAP ORDER RESPONSE
    // ==========================================

    private AdminCustomerOrderResponse mapToOrderResponse(
            Order order) {

        List<AdminCustomerOrderItemResponse> items =
            order.getItems()
                .stream()
                .map(this::mapToOrderItemResponse)
                .toList();

        return new AdminCustomerOrderResponse(
            order.getId(),
            order.getOrderNumber(),
            order.getTotalAmount(),
            order.getStatus(),
            order.getPaymentMethod(),
            order.getPaymentStatus(),
            order.getDeliveryAddress(),
            order.getCreatedAt(),
            items
        );
    }

    // ==========================================
    // 9. MAP ORDER ITEM RESPONSE
    // ==========================================

    private AdminCustomerOrderItemResponse mapToOrderItemResponse(
            OrderItem item) {

        return new AdminCustomerOrderItemResponse(
            item.getId(),
            item.getProductName(),
            item.getProductSku(),
            item.getQuantity(),
            item.getUnit(),
            item.getUnitPrice(),
            item.getSubtotal()
        );
    }
}