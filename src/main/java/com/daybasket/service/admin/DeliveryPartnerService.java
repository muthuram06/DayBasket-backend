package com.daybasket.service.admin;

import com.daybasket.dto.admin.CreateDeliveryPartnerRequest;
import com.daybasket.dto.admin.DeliveryPartnerResponse;
import com.daybasket.dto.admin.UpdateDeliveryPartnerRequest;

import com.daybasket.entity.Role;
import com.daybasket.entity.User;

import com.daybasket.repository.OrderRepository;
import com.daybasket.repository.RoleRepository;
import com.daybasket.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class DeliveryPartnerService {

    private static final String DELIVERY_PARTNER_ROLE =
        "DELIVERY_PARTNER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public DeliveryPartnerService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            OrderRepository orderRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==========================================
    // 1. GET ALL DELIVERY PARTNERS
    // ==========================================

    @Transactional(readOnly = true)
    public List<DeliveryPartnerResponse> getAllPartners() {

        return userRepository
            .findByRole_NameIgnoreCaseOrderByCreatedAtDesc(
                DELIVERY_PARTNER_ROLE
            )
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    // ==========================================
    // 2. GET PARTNER DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public DeliveryPartnerResponse getPartner(Long partnerId) {

        User partner = findPartner(partnerId);

        return mapToResponse(partner);
    }

    // ==========================================
    // 3. REGISTER DELIVERY PARTNER
    // ==========================================

    @Transactional
    public DeliveryPartnerResponse createPartner(
            CreateDeliveryPartnerRequest request) {

        if (request == null) {
            throw badRequest("Partner details are required");
        }

        String fullName = required(request.fullName(), "Full name");
        String email = normalizeEmail(request.email());
        String phone = required(request.phone(), "Phone");
        String password = required(request.password(), "Password");

        if (password.length() < 8) {
            throw badRequest("Password must contain at least 8 characters");
        }

        if (userRepository.existsByEmail(email)) {
            throw badRequest("Email is already registered");
        }

        if (userRepository.existsByPhone(phone)) {
            throw badRequest("Phone number is already registered");
        }

        Role role = roleRepository.findByName(
            DELIVERY_PARTNER_ROLE
        ).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "DELIVERY_PARTNER role is missing. Create the role first."
        ));

        LocalDateTime now = LocalDateTime.now();

        User partner = new User();

        partner.setFullName(fullName);
        partner.setEmail(email);
        partner.setPhone(phone);

        // Never save a plain-text password.
        partner.setPasswordHash(
            passwordEncoder.encode(password)
        );

        partner.setRole(role);
        partner.setIsActive(true);
        partner.setCreatedAt(now);
        partner.setUpdatedAt(now);

        User savedPartner = userRepository.save(partner);

        return mapToResponse(savedPartner);
    }

    // ==========================================
    // 4. UPDATE DELIVERY PARTNER
    // ==========================================

    @Transactional
    public DeliveryPartnerResponse updatePartner(
            Long partnerId,
            UpdateDeliveryPartnerRequest request) {

        if (request == null) {
            throw badRequest("Partner details are required");
        }

        User partner = findPartner(partnerId);

        String fullName = required(request.fullName(), "Full name");
        String email = normalizeEmail(request.email());
        String phone = required(request.phone(), "Phone");

        if (userRepository.existsByEmailAndIdNot(
                email, partnerId)) {
            throw badRequest("Email is already registered");
        }

        if (userRepository.existsByPhoneAndIdNot(
                phone, partnerId)) {
            throw badRequest("Phone number is already registered");
        }

        partner.setFullName(fullName);
        partner.setEmail(email);
        partner.setPhone(phone);
        partner.setUpdatedAt(LocalDateTime.now());

        User savedPartner = userRepository.save(partner);

        return mapToResponse(savedPartner);
    }

    // ==========================================
    // 5. ACTIVATE / DEACTIVATE PARTNER
    // ==========================================

    @Transactional
    public DeliveryPartnerResponse updatePartnerStatus(
            Long partnerId,
            Boolean active) {

        if (active == null) {
            throw badRequest("Active status is required");
        }

        User partner = findPartner(partnerId);

        partner.setIsActive(active);
        partner.setUpdatedAt(LocalDateTime.now());

        User savedPartner = userRepository.save(partner);

        return mapToResponse(savedPartner);
    }

    // ==========================================
    // 6. RESET DELIVERY PARTNER PASSWORD
    // ==========================================

    @Transactional
    public void resetPartnerPassword(
            Long partnerId,
            String newPassword) {

        if (newPassword == null || newPassword.isBlank()) {
            throw badRequest("New password is required");
        }

        if (newPassword.length() < 8) {
            throw badRequest(
                "Password must contain at least 8 characters"
            );
        }

        if (newPassword.length() > 72) {
            throw badRequest(
                "Password must not exceed 72 characters"
            );
        }

        User partner = findPartner(partnerId);

        // Encode password using BCrypt.
        partner.setPasswordHash(
            passwordEncoder.encode(newPassword)
        );

        partner.setUpdatedAt(LocalDateTime.now());

        userRepository.save(partner);
    }

    // ==========================================
    // 6. FIND DELIVERY PARTNER
    // ==========================================

    private User findPartner(Long partnerId) {

        if (partnerId == null || partnerId <= 0) {
            throw badRequest("Valid partner ID is required");
        }

        User partner = userRepository.findById(partnerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Delivery partner not found"
            ));

        validatePartnerRole(partner);

        return partner;
    }

    // ==========================================
    // 7. VALIDATE DELIVERY PARTNER ROLE
    // ==========================================

    private void validatePartnerRole(User partner) {

        if (partner.getRole() == null
                || partner.getRole().getName() == null
                || !DELIVERY_PARTNER_ROLE.equalsIgnoreCase(
                    partner.getRole().getName().trim()
                )) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Delivery partner not found"
            );
        }
    }

    // ==========================================
    // 8. MAP RESPONSE
    // ==========================================

    private DeliveryPartnerResponse mapToResponse(User partner) {

        Long assignedOrders =
            orderRepository.countByDeliveryPartner_Id(
                partner.getId()
            );

        Long completedDeliveries =
            orderRepository.countByDeliveryPartner_IdAndStatusIgnoreCase(
                partner.getId(),
                "DELIVERED"
            );

        return new DeliveryPartnerResponse(
            partner.getId(),
            partner.getFullName(),
            partner.getEmail(),
            partner.getPhone(),
            partner.getIsActive(),
            partner.getCreatedAt(),
            assignedOrders,
            completedDeliveries
        );
    }

    // ==========================================
    // 9. VALIDATION HELPERS
    // ==========================================

    private String required(String value, String field) {

        if (value == null || value.isBlank()) {
            throw badRequest(field + " is required");
        }

        return value.trim();
    }

    private String normalizeEmail(String email) {

        String normalized = required(email, "Email")
            .toLowerCase(Locale.ROOT);

        if (!normalized.matches(
                "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$"
                .toLowerCase(Locale.ROOT))) {

            throw badRequest("Enter a valid email address");
        }

        return normalized;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            message
        );
    }
}