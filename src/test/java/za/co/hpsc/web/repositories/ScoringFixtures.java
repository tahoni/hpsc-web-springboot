package za.co.hpsc.web.repositories;

import jakarta.persistence.EntityManager;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.Club;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.enums.PowerFactor;

import java.time.LocalDate;

/**
 * Persists the minimal valid scoring and shooter-log-period records the repository integration tests
 * need, so each test only states what it's actually checking. A plain helper rather than a Spring
 * bean, so it never takes part in component scanning.
 */
final class ScoringFixtures {

    private ScoringFixtures() {
    }

    static Club club(EntityManager entityManager) {
        Club club = new Club();
        club.setName("Test Club");
        club.setIdentifier(IpscConstants.HOME_CLUB_IDENTIFIER);
        entityManager.persist(club);
        return club;
    }

    static Competitor competitor(EntityManager entityManager, String firstName) {
        Competitor competitor = new Competitor();
        competitor.setFirstName(firstName);
        competitor.setLastName("Doe");
        entityManager.persist(competitor);
        return competitor;
    }

    static IpscMatch match(EntityManager entityManager, String name) {
        IpscMatch match = new IpscMatch();
        match.setName(name);
        match.setScheduledDate(LocalDate.of(2026, 9, 12).atStartOfDay());
        entityManager.persist(match);
        return match;
    }

    static MatchCompetitor matchCompetitor(EntityManager entityManager, Competitor competitor, IpscMatch match) {
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setMatch(match);
        matchCompetitor.setCompetitorCategory(CompetitorCategory.NONE);
        matchCompetitor.setFirearmType(FirearmType.HANDGUN);
        matchCompetitor.setDivision(Division.OPEN);
        matchCompetitor.setPowerFactor(PowerFactor.MAJOR);
        entityManager.persist(matchCompetitor);
        return matchCompetitor;
    }

    static ShooterLogPeriod shooterLogPeriod(EntityManager entityManager) {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setStartDate(LocalDate.of(2026, 9, 1));
        shooterLogPeriod.setEndDate(LocalDate.of(2026, 9, 30));
        entityManager.persist(shooterLogPeriod);
        return shooterLogPeriod;
    }
}
