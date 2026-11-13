package com.reviewmetrics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "ai_summaries")
@Getter
@Setter
@NoArgsConstructor
public class AiSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false, unique = true)
    private Business business;

    @Column(name = "sentiment", length = 10, nullable = false)
    private String sentiment;

    @Column(name = "sentiment_score", precision = 4, scale = 3)
    private BigDecimal sentimentScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_praises", nullable = false)
    private List<String> topPraises = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_complaints", nullable = false)
    private List<String> topComplaints = new ArrayList<>();

    @Column(name = "model", length = 100)
    private String model;

    @CreationTimestamp
    @Column(name = "generated_at", nullable = false, updatable = false)
    private Instant generatedAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AiSummary that)) return false;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Override
    public String toString() {
        return "AiSummary{" +
                "id=" + id +
                ", sentiment='" + sentiment + '\'' +
                ", sentimentScore=" + sentimentScore +
                ", topPraises=" + topPraises +
                ", topComplaints=" + topComplaints +
                ", model='" + model + '\'' +
                ", generatedAt=" + generatedAt +
                '}';
    }
}

