package com.quickq.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import jakarta.persistence.*;

/** Single-row table: the name shown in the site header. */
@Entity
@Table(name = "organization")
public class Organization {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;
    @Column(nullable = false, length = 40)
    @NotBlank(message = "Enter the organization name.") @Size(max = 40, message = "Name can be at most 40 characters.")
    private String name;
    @Column(nullable = false, length = 40)
    @NotBlank(message = "Select a type.") @Size(max = 40, message = "Type is too long.")
    private String type;

    public Organization() {}
    public Organization(String name, String type) { this.name = name; this.type = type; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getType() { return type; }
    public void setType(String v) { this.type = v; }
}
