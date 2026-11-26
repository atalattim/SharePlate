package com.shareplate.entity;

import java.io.Serializable;
import java.util.Objects;

public class NGOFoodPreferenceId implements Serializable {
    private String ngoId;
    private String category;

    public NGOFoodPreferenceId() {}

    public NGOFoodPreferenceId(String ngoId, String category) {
        this.ngoId = ngoId;
        this.category = category;
    }

    public String getNgoId() { return ngoId; }
    public void setNgoId(String ngoId) { this.ngoId = ngoId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NGOFoodPreferenceId that)) return false;
        return Objects.equals(ngoId, that.ngoId) && Objects.equals(category, that.category);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ngoId, category);
    }
}
