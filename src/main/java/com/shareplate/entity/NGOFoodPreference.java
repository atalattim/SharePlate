package com.shareplate.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "ngo_food_preferences")
@IdClass(NGOFoodPreferenceId.class)
public class NGOFoodPreference {

    @Id
    @Column(name = "ngo_id", length = 36)
    private String ngoId;

    @Id
    @Column(length = 80)
    private String category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ngo_id", insertable = false, updatable = false)
    private NGOProfile ngoProfile;

    public NGOFoodPreference() {}

    public NGOFoodPreference(String ngoId, String category) {
        this.ngoId = ngoId;
        this.category = category;
    }

    public String getNgoId() { return ngoId; }
    public void setNgoId(String ngoId) { this.ngoId = ngoId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public NGOProfile getNgoProfile() { return ngoProfile; }
    public void setNgoProfile(NGOProfile ngoProfile) { this.ngoProfile = ngoProfile; }
}
