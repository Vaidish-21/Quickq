package com.quickq.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import com.quickq.enums.Role;
import jakarta.persistence.*;

/** One table for customers, staff and admins. Role decides what they can do. */
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;
    @Column(nullable = false, length = 60)
    @NotBlank(message = "Enter the name.") @Size(min = 3, max = 60, message = "Name must be 3 to 60 characters.")
    private String name;
    @Column(nullable = false, unique = true, length = 100)
    @NotBlank(message = "Enter the email address.") @Email(message = "Enter a valid email address.") @Size(max = 100, message = "Email is too long.")
    private String email;
    @Column(nullable = false, length = 15)
    @NotBlank(message = "Enter the mobile number.") @Pattern(regexp = "[6-9][0-9]{9}", message = "Enter a valid 10-digit mobile number.")
    private String mobile;
    /** BCrypt hash in the database. Accepted from the browser, but NEVER sent back (write-only). */
    @Column(nullable = false, length = 100)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "Enter a password.") @Pattern(regexp = "(?=.*[A-Za-z])(?=.*[0-9]).{8,64}", message = "Use 8 to 64 characters with at least one letter and one number.")
    private String password;
    /** Never taken from the browser: the server always sets it. */
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Role role;

    public User() {}
    public User(String name, String email, String mobile, String password, Role role) {
        this.name = name; this.email = email; this.mobile = mobile; this.password = password; this.role = role;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
