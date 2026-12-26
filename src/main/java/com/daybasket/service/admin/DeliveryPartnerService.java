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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class DeliveryPartnerService {

    private static final String DELIVERY_PARTNER_ROLE =
        "DELIVERY_PARTNER";

    private static final BigDecimal DEFAULT_EARNING_RATE =
        new BigDecimal("40.00");

    private static final Set<String> ALLOWED_PAYMENT_METHODS =
        Set.of("UPI", "BANK_TRANSFER", "CASH", "OTHER");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public DeliveryPartnerService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            OrderRepository orderRepository,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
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

        partner.setPasswordHash(
            passwordEncoder.encode(newPassword)
        );

        partner.setUpdatedAt(LocalDateTime.now());

        userRepository.save(partner);
    }

    // ==========================================
    // 7. GET PARTNER EARNINGS
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getPartnerEarnings(Long partnerId) {

        findPartner(partnerId);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put(
            "summary",
            getEarningsSummary(partnerId)
        );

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
                    pp.id AS "paymentId",
                    pp.amount,
                    pp.payment_method AS "paymentMethod",
                    pp.reference_number AS "referenceNumber",
                    pp.notes,
                    pp.paid_at AS "paidAt",
                    admin.full_name AS "recordedBy"
                FROM partner_payments pp
                LEFT JOIN users admin ON admin.id = pp.recorded_by
                WHERE pp.partner_user_id = ?
                ORDER BY pp.paid_at DESC
                """,
                partnerId
            )
        );

        return response;
    }

    // ==========================================
    // 8. UPDATE PARTNER EARNING RATE
    // ==========================================

    @Transactional
    public Map<String, Object> updateEarningRate(
            Long partnerId,
            BigDecimal earningRate) {

        findPartner(partnerId);

        if (earningRate == null) {
            throw badRequest("Earning rate is required");
        }

        if (earningRate.compareTo(BigDecimal.ZERO) < 0) {
            throw badRequest("Earning rate cannot be negative");
        }

        if (earningRate.scale() > 2) {
            throw badRequest(
                "Earning rate can contain at most two decimal places"
            );
        }

        if (earningRate.precision() > 12) {
            throw badRequest("Earning rate is too large");
        }

        jdbcTemplate.update("""
            INSERT INTO partner_earning_rates (
                partner_user_id,
                earning_rate,
                updated_at
            )
            VALUES (?, ?, CURRENT_TIMESTAMP)
            ON CONFLICT (partner_user_id)
            DO UPDATE SET
                earning_rate = EXCLUDED.earning_rate,
                updated_at = CURRENT_TIMESTAMP
            """,
            partnerId,
            earningRate
        );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("partnerId", partnerId);
        response.put("earningRate", earningRate);
        response.put("message", "Partner earning rate updated successfully");

        return response;
    }

    // ==========================================
    // 9. RECORD PARTNER PAYMENT
    // ==========================================

    @Transactional
    public Map<String, Object> recordPartnerPayment(
            Long partnerId,
            BigDecimal amount,
            String paymentMethod,
            String referenceNumber,
            String notes,
            String adminEmail) {

        // Lock the partner row to serialize simultaneous payouts.
        List<Map<String, Object>> lockedPartner =
            jdbcTemplate.queryForList("""
                SELECT id
                FROM users
                WHERE id = ?
                FOR UPDATE
                """,
                partnerId
            );

        if (lockedPartner.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Delivery partner not found"
            );
        }

        findPartner(partnerId);

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("Payment amount must be greater than zero");
        }

        if (amount.scale() > 2 || amount.precision() > 12) {
            throw badRequest("Enter a valid payment amount");
        }

        String normalizedMethod = required(
            paymentMethod,
            "Payment method"
        ).toUpperCase(Locale.ROOT);

        if (!ALLOWED_PAYMENT_METHODS.contains(normalizedMethod)) {
            throw badRequest(
                "Payment method must be UPI, BANK_TRANSFER, CASH or OTHER"
            );
        }

        String normalizedAdminEmail = normalizeEmail(adminEmail);

        List<Map<String, Object>> admins =
            jdbcTemplate.queryForList("""
                SELECT id
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """,
                normalizedAdminEmail
            );

        if (admins.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Admin account could not be identified"
            );
        }

        Long adminId =
            ((Number) admins.get(0).get("id")).longValue();

        Map<String, Object> summary = getEarningsSummary(partnerId);

        BigDecimal pendingBalance =
            (BigDecimal) summary.get("pendingBalance");

        if (amount.compareTo(pendingBalance) > 0) {
            throw badRequest(
                "Payment exceeds the pending balance of ₹"
                    + pendingBalance.toPlainString()
            );
        }

        String normalizedReference =
            referenceNumber == null || referenceNumber.isBlank()
                ? null
                : referenceNumber.trim();

        String normalizedNotes =
            notes == null || notes.isBlank()
                ? null
                : notes.trim();

        Long paymentId = jdbcTemplate.queryForObject("""
            INSERT INTO partner_payments (
                partner_user_id,
                amount,
                payment_method,
                reference_number,
                notes,
                paid_at,
                recorded_by
            )
            VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?)
            RETURNING id
            """,
            Long.class,
            partnerId,
            amount,
            normalizedMethod,
            normalizedReference,
            normalizedNotes,
            adminId
        );

        BigDecimal updatedPendingBalance =
            pendingBalance.subtract(amount);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("paymentId", paymentId);
        response.put("partnerId", partnerId);
        response.put("amount", amount);
        response.put("paymentMethod", normalizedMethod);
        response.put("referenceNumber", normalizedReference);
        response.put("pendingBalance", updatedPendingBalance);
        response.put("message", "Partner payment recorded successfully");

        return response;
    }

    // ==========================================
    // 10. GET EARNINGS SUMMARY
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
    // 11. FIND DELIVERY PARTNER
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
    // 12. VALIDATE DELIVERY PARTNER ROLE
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
    // 13. MAP RESPONSE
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
    // 14. VALIDATION HELPERS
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