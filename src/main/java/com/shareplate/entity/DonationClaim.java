package com.shareplate.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "donation_claims", uniqueConstraints = {
    @UniqueConstraint(name = "uq_active_claim_per_donation", columnNames = "donation_id")
})
public class DonationClaim {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donation_id", nullable = false)
    private Donation donation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ngo_id", nullable = false)
    private NGOProfile ngo;

    @Column(name = "claimed_at", nullable = false, updatable = false)
    private Instant claimedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_status", length = 20, nullable = false)
    private ClaimStatus claimStatus = ClaimStatus.ACTIVE;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UUID.randomUUID().toString();
        }
        if (this.claimedAt == null) {
            this.claimedAt = Instant.now();
        }
        if (this.claimStatus == null) {
            this.claimStatus = ClaimStatus.ACTIVE;
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Donation getDonation() { return donation; }
    public void setDonation(Donation donation) { this.donation = donation; }

    public NGOProfile getNgo() { return ngo; }
    public void setNgo(NGOProfile ngo) { this.ngo = ngo; }

    public Instant getClaimedAt() { return claimedAt; }
    public void setClaimedAt(Instant claimedAt) { this.claimedAt = claimedAt; }

    public ClaimStatus getClaimStatus() { return claimStatus; }
    public void setClaimStatus(ClaimStatus claimStatus) { this.claimStatus = claimStatus; }
}
