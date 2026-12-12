package com.sanele.bookings.controller;

import com.sanele.bookings.dto.BookingRequest;
import com.sanele.bookings.dto.BookingResponse;
import com.sanele.bookings.entity.BookingStatus;
import com.sanele.bookings.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Bookings", description = "Ticket booking operations")
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Validated
public class BookingController {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final BookingService bookingService;

    @Operation(
            summary = "Create a booking",
            description = "Checks availability in events-service, reserves seats atomically, and persists a confirmed booking. " +
                    "The booking is always owned by the authenticated user."
    )
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request) {
        BookingRequest effectiveRequest = request;
        // Non-admins can only book under their own identity — ignore any customerEmail they send
        // and bind the booking to the authenticated principal. Admins may book on behalf of others.
        if (!isAdmin() && currentEmail() != null) {
            effectiveRequest = new BookingRequest(
                    request.eventId(), request.customerName(), currentEmail(), request.quantity());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(effectiveRequest));
    }

    @Operation(summary = "List all bookings (admin only)", description = "Optionally filter by eventId and/or status.")
    @GetMapping
    public ResponseEntity<List<BookingResponse>> getAllBookings(
            @Parameter(description = "Filter by event ID")
            @RequestParam(required = false) Long eventId,
            @Parameter(description = "Filter by booking status")
            @RequestParam(required = false) BookingStatus status) {
        return ResponseEntity.ok(bookingService.getAllBookings(eventId, status));
    }

    @Operation(summary = "Get booking by ID", description = "Only the owning customer or an admin may view a booking.")
    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long id) {
        BookingResponse booking = bookingService.getBookingById(id);
        requireOwnerOrAdmin(booking.customerEmail());
        return ResponseEntity.ok(booking);
    }

    @Operation(
            summary = "Cancel a booking",
            description = "Cancels a confirmed booking and releases the seats back to events-service. " +
                    "Only the owning customer or an admin may cancel it."
    )
    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id) {
        // Load first so ownership is verified against the stored record, never the path id alone.
        BookingResponse existing = bookingService.getBookingById(id);
        requireOwnerOrAdmin(existing.customerEmail());
        return ResponseEntity.ok(bookingService.cancelBooking(id));
    }

    @Operation(
            summary = "Get all bookings for a customer by email",
            description = "A customer may only query their own email; admins may query any email."
    )
    @GetMapping("/customer")
    public ResponseEntity<List<BookingResponse>> getBookingsByEmail(
            @Parameter(description = "Customer email address", required = true)
            @RequestParam @Email(message = "Must be a valid email") String email) {
        requireOwnerOrAdmin(email);
        return ResponseEntity.ok(bookingService.getBookingsByCustomerEmail(email));
    }

    // -----------------------------------------------------------------------
    // Authorization helpers
    // -----------------------------------------------------------------------

    private Authentication currentAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private String currentEmail() {
        Authentication authentication = currentAuthentication();
        return authentication != null ? authentication.getName() : null;
    }

    private boolean isAdmin() {
        Authentication authentication = currentAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ROLE_ADMIN::equals);
    }

    /**
     * Allows the request only when the caller is an admin or when the caller's identity (email)
     * matches the owner of the resource. Throws {@link AccessDeniedException} (→ HTTP 403) otherwise.
     */
    private void requireOwnerOrAdmin(String ownerEmail) {
        if (isAdmin()) {
            return;
        }
        String email = currentEmail();
        if (email == null || ownerEmail == null || !email.equalsIgnoreCase(ownerEmail)) {
            throw new AccessDeniedException("You are not allowed to access this booking.");
        }
    }
}
