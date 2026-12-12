package com.seanglay.miniassetregister.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "asset_requests")
public class ChangeRequest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 32)
    private RequestType type;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false, length = 32)
    private DisposalMethod disposalMethod;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_institution_id", nullable = false, updatable = false)
    private Institution fromInstitution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_institution_id", updatable = false)
    private Institution toInstitution;

    @Column(nullable = false, updatable = false, length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RequestStatus status;

    @Column(nullable = false, updatable = false)
    private UUID requestedBy;

    private UUID reviewedBy;

    @Column(length = 1000)
    private String reviewComment;

    private Instant reviewedAt;
}
