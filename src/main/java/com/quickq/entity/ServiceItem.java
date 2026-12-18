package com.quickq.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import com.quickq.enums.ServiceStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "services")
public class ServiceItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;
    @Column(nullable = false, length = 50)
    @NotBlank(message = "Enter the service name.") @Size(max = 50, message = "Name can be at most 50 characters.")
    private String serviceName;
    @Column(nullable = false, unique = true, length = 4)
    @NotBlank(message = "Enter the service code.") @Pattern(regexp = "[A-Za-z]{2,4}", message = "Code must be 2 to 4 letters.")
    private String serviceCode;
    @Column(nullable = false)
    @Min(value = 1, message = "Minimum is 1 minute.") @Max(value = 120, message = "Maximum is 120 minutes.")
    private int averageTime;
    @Column(nullable = false, length = 255)
    @NotBlank(message = "Enter a description.") @Size(max = 255, message = "Description can be at most 255 characters.")
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ServiceStatus status = ServiceStatus.ACTIVE;

    public ServiceItem() {}
    public ServiceItem(String name, String code, int avg, String description) {
        this.serviceName = name; this.serviceCode = code; this.averageTime = avg; this.description = description;
    }
    public Long getId() { return id; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String v) { this.serviceName = v; }
    public String getServiceCode() { return serviceCode; }
    public void setServiceCode(String v) { this.serviceCode = v; }
    public int getAverageTime() { return averageTime; }
    public void setAverageTime(int v) { this.averageTime = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public ServiceStatus getStatus() { return status; }
    public void setStatus(ServiceStatus v) { this.status = v; }
}
