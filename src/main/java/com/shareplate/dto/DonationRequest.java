package com.shareplate.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DonationRequest {

    @NotBlank(message = "Food name is required")
    @Size(min = 2, max = 160, message = "Food name must be between 2 and 160 characters")
    private String foodName;

    @NotBlank(message = "Category is required")
    @Size(max = 80)
    private String category;

    @NotNull(message = "Quantity (kg) is required")
    @DecimalMin(value = "0.1", message = "Quantity must be greater than 0 kg")
    @DecimalMax(value = "10000.0", message = "Quantity cannot exceed 10,000 kg")
    private BigDecimal quantityKg;

    @Min(value = 1, message = "Available servings must be at least 1")
    @Max(value = 50000, message = "Servings cannot exceed 50,000")
    private int servings;

    @NotNull(message = "Preparation date & time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime preparedAt;

    @NotNull(message = "Expiry date & time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime expiresAt;

    @NotBlank(message = "Pickup address is required")
    @Size(min = 4, max = 255, message = "Pickup address must be between 4 and 255 characters")
    private String pickupAddress;

    @Size(max = 1500, message = "Description cannot exceed 1500 characters")
    private String description;

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getQuantityKg() { return quantityKg; }
    public void setQuantityKg(BigDecimal quantityKg) { this.quantityKg = quantityKg; }

    public int getServings() { return servings; }
    public void setServings(int servings) { this.servings = servings; }

    public LocalDateTime getPreparedAt() { return preparedAt; }
    public void setPreparedAt(LocalDateTime preparedAt) { this.preparedAt = preparedAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
