package za.co.hpsc.web.domain;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import za.co.hpsc.web.converters.CompetitorCategoryConverter;
import za.co.hpsc.web.converters.DivisionConverter;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@Entity
@Table(name = "competitor_log",
        uniqueConstraints = @UniqueConstraint(columnNames = {"shooter_log_period_id", "competitor_id", "division"}))
public class CompetitorLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shooter_log_period_id", nullable = false)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private ShooterLogPeriod shooterLogPeriod;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "competitor_id", nullable = false)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Competitor competitor;

    @Convert(converter = CompetitorCategoryConverter.class)
    @Column(name = "competitor_category", nullable = false)
    private CompetitorCategory competitorCategory;

    @Convert(converter = DivisionConverter.class)
    @Column(name = "division", nullable = false)
    private Division division;

    @Column(name = "rank_in_log")
    private Integer rankInLog;

    @Column(name = "percentage_in_log", precision = 19, scale = 6)
    private BigDecimal percentageInLog;

    /**
     * The matches used to calculate this overall, being the best matches in the shooter log period's matches.
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "competitor_log_match",
            joinColumns = @JoinColumn(name = "competitor_log_id"),
            inverseJoinColumns = @JoinColumn(name = "match_id"))
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private List<IpscMatch> matches;

    @Column(name = "date_calculated")
    private LocalDateTime dateCalculated;

    @CreationTimestamp
    @Column(name = "date_created", updatable = false)
    private LocalDateTime dateCreated;

    @UpdateTimestamp
    @Column(name = "date_updated")
    private LocalDateTime dateUpdated;
}
