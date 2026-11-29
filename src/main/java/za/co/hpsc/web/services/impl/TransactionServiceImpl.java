package za.co.hpsc.web.services.impl;

import org.hibernate.Hibernate;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.ShooterLog;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.repositories.CompetitorRepository;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.services.TransactionService;

import java.util.List;

@Service
public class TransactionServiceImpl implements TransactionService {
    private final CompetitorRepository competitorRepository;
    private final IpscMatchRepository ipscMatchRepository;
    private final MatchCompetitorRepository matchCompetitorRepository;
    private final CompetitorResultRepository competitorResultRepository;
    private final CompetitorLogRepository competitorLogRepository;
    private final ShooterLogRepository shooterLogRepository;
    private final TransactionTemplate transactionTemplate;

    public TransactionServiceImpl(CompetitorRepository competitorRepository, IpscMatchRepository ipscMatchRepository,
                                  MatchCompetitorRepository matchCompetitorRepository,
                                  CompetitorResultRepository competitorResultRepository,
                                  CompetitorLogRepository competitorLogRepository,
                                  ShooterLogRepository shooterLogRepository,
                                  PlatformTransactionManager transactionManager) {
        this.competitorRepository = competitorRepository;
        this.ipscMatchRepository = ipscMatchRepository;
        this.matchCompetitorRepository = matchCompetitorRepository;
        this.competitorResultRepository = competitorResultRepository;
        this.competitorLogRepository = competitorLogRepository;
        this.shooterLogRepository = shooterLogRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public Competitor saveCompetitor(Competitor competitor) {
        return transactionTemplate.execute(status -> loadAssociations(competitorRepository.save(competitor)));
    }

    @Override
    public List<Competitor> saveCompetitors(List<Competitor> competitors) {
        return transactionTemplate.execute(status -> competitors.stream()
                .map(competitor -> loadAssociations(competitorRepository.save(competitor)))
                .toList());
    }

    @Override
    public void deleteCompetitor(Competitor competitor) {
        // Flushed inside the transaction rather than at commit, so a foreign-key violation
        // surfaces from this call as a DataIntegrityViolationException the caller can handle.
        transactionTemplate.executeWithoutResult(status -> {
            competitorRepository.delete(competitor);
            competitorRepository.flush();
        });
    }

    @Override
    public IpscMatch saveMatch(IpscMatch match) {
        return transactionTemplate.execute(status -> loadAssociations(ipscMatchRepository.save(match)));
    }

    @Override
    public void deleteMatch(IpscMatch match) {
        // Flushed inside the transaction rather than at commit, so a foreign-key violation
        // surfaces from this call as a DataIntegrityViolationException the caller can handle.
        transactionTemplate.executeWithoutResult(status -> {
            ipscMatchRepository.delete(match);
            ipscMatchRepository.flush();
        });
    }

    @Override
    public MatchCompetitor saveMatchCompetitor(MatchCompetitor matchCompetitor) {
        return transactionTemplate.execute(status -> matchCompetitorRepository.save(matchCompetitor));
    }

    @Override
    public void deleteMatchCompetitor(MatchCompetitor matchCompetitor) {
        // Flushed inside the transaction rather than at commit, so a foreign-key violation
        // surfaces from this call as a DataIntegrityViolationException the caller can handle.
        transactionTemplate.executeWithoutResult(status -> {
            matchCompetitorRepository.delete(matchCompetitor);
            matchCompetitorRepository.flush();
        });
    }

    @Override
    public List<CompetitorResult> replaceCompetitorResults(List<CompetitorResult> toSave, List<CompetitorResult> toDelete) {
        // Deleted and saved in one transaction and flushed inside it, so a constraint violation surfaces
        // from this call as a DataIntegrityViolationException the caller can handle.
        return transactionTemplate.execute(status -> {
            competitorResultRepository.deleteAll(toDelete);
            List<CompetitorResult> saved = toSave.stream()
                    .map(competitorResultRepository::save)
                    .toList();
            competitorResultRepository.flush();
            return saved;
        });
    }

    @Override
    public ShooterLog saveShooterLog(ShooterLog shooterLog) {
        return transactionTemplate.execute(status -> loadAssociations(shooterLogRepository.save(shooterLog)));
    }

    @Override
    public void deleteShooterLog(ShooterLog shooterLog) {
        // Flushed inside the transaction rather than at commit, so a foreign-key violation
        // surfaces from this call as a DataIntegrityViolationException the caller can handle.
        transactionTemplate.executeWithoutResult(status -> {
            shooterLogRepository.delete(shooterLog);
            shooterLogRepository.flush();
        });
    }

    @Override
    public List<CompetitorLog> replaceCompetitorLogResults(List<CompetitorLog> toSave,
                                                             List<CompetitorLog> toDelete) {
        // Deleted and saved in one transaction and flushed inside it, so a constraint violation surfaces
        // from this call as a DataIntegrityViolationException the caller can handle.
        return transactionTemplate.execute(status -> {
            competitorLogRepository.deleteAll(toDelete);
            List<CompetitorLog> saved = toSave.stream()
                    .map(competitorLogRepository::save)
                    .toList();
            competitorLogRepository.flush();
            return saved;
        });
    }

    /**
     * Loads the associations a competitor's response mapping reads, while the transaction is
     * still open.
     *
     * @param competitor the competitor whose associations to load; must not be null.
     * @return {@code competitor}, for chaining.
     */
    protected Competitor loadAssociations(@NonNull Competitor competitor) {
        Hibernate.initialize(competitor.getHomeClub());
        Hibernate.initialize(competitor.getEmailAddresses());
        return competitor;
    }

    /**
     * Loads the associations a match's response mapping reads, while the transaction is still
     * open.
     *
     * @param match the match whose associations to load; must not be null.
     * @return {@code match}, for chaining.
     */
    protected IpscMatch loadAssociations(@NonNull IpscMatch match) {
        Hibernate.initialize(match.getClub());
        return match;
    }

    /**
     * Loads the associations a shooter log's response mapping reads, while the transaction is still
     * open.
     *
     * @param shooterLog the shooter log whose associations to load; must not be null.
     * @return {@code shooterLog}, for chaining.
     */
    protected ShooterLog loadAssociations(@NonNull ShooterLog shooterLog) {
        Hibernate.initialize(shooterLog.getMatches());
        return shooterLog;
    }
}
