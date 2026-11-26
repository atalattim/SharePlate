package com.shareplate.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ngo_profiles")
public class NGOProfile {

    @Id
    @Column(name = "user_id", length = 36)
    private String userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "preferred_servings", nullable = false)
    private int preferredServings = 25;

    @Column(name = "service_area", length = 180)
    private String serviceArea;

    @Column(name = "verification_reference", length = 100)
    private String verificationReference;

    @OneToMany(mappedBy = "ngoProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NGOFoodPreference> foodPreferences = new ArrayList<>();

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public int getPreferredServings() { return preferredServings; }
    public void setPreferredServings(int preferredServings) { this.preferredServings = preferredServings; }

    public String getServiceArea() { return serviceArea; }
    public void setServiceArea(String serviceArea) { this.serviceArea = serviceArea; }

    public String getVerificationReference() { return verificationReference; }
    public void setVerificationReference(String verificationReference) { this.verificationReference = verificationReference; }

    public List<NGOFoodPreference> getFoodPreferences() { return foodPreferences; }
    public void setFoodPreferences(List<NGOFoodPreference> foodPreferences) { this.foodPreferences = foodPreferences; }
}
