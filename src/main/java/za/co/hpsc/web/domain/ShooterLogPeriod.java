package za.co.hpsc.web.domain;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@Entity
@Table(name = "shooter_log_period")
public class ShooterLogPeriod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_date")
    private LocalDate startDate;
    @Column(name = "end_date")
    private LocalDate endDate;

    /**
     * The number of a competitor's best matches in this shooter log period that count towards their overall percentage, or
     * {@code null} if none is set.
     */
    @Column(name = "best_matches_count")
    private Integer bestMatchesCount;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "shooter_log_period_match",
            joinColumns = @JoinColumn(name = "shooter_log_period_id"),
            inverseJoinColumns = @JoinColumn(name = "match_id"))
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private List<IpscMatch> matches;

    @CreationTimestamp
    @Column(name = "date_created", updatable = false)
    private LocalDateTime dateCreated;

    @UpdateTimestamp
    @Column(name = "date_updated")
    private LocalDateTime dateUpdated;
}
