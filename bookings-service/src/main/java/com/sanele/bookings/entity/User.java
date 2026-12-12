package com.sanele.bookings.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * An application account. The {@code email} doubles as the login username and is the identity used
 * to scope booking ownership (a booking belongs to the user whose email matches its customerEmail).
 * Passwords are stored BCrypt-hashed, never in clear text.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;
}
