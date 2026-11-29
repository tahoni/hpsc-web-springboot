package za.co.hpsc.web.helpers;

import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.exceptions.ValidationException;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Helper methods shared by the services that read or write a {@link ShooterLogPeriod}.
 *
 * @since 16.1.2
 */
public final class ShooterLogPeriodHelpers {

    private ShooterLogPeriodHelpers() {
        // Helper class, not to be instantiated
    }

    /**
     * Checks that every match a shooter log period covers is scheduled on a date within the log's start and end dates,
     * both inclusive.
     *
     * @param shooterLogPeriod the shooter log period to check; must not be null. A log without a start or end date, or without
     *                   matches, has nothing to check.
     * @throws ValidationException if a match is scheduled before the log's start date or after its end date.
     * @since 16.1.2
     */
    public static void validateMatchesWithinDates(ShooterLogPeriod shooterLogPeriod) {
        if ((shooterLogPeriod.getStartDate() == null) || (shooterLogPeriod.getEndDate() == null)
                || (shooterLogPeriod.getMatches() == null)) {
            return;
        }

        for (IpscMatch match : shooterLogPeriod.getMatches()) {
            if (!isWithinDates(match, shooterLogPeriod)) {
                throw new ValidationException("Match with ID " + match.getId() + " is scheduled for "
                        + match.getScheduledDate().toLocalDate() + ", outside the shooter log period's dates "
                        + shooterLogPeriod.getStartDate() + " to " + shooterLogPeriod.getEndDate() + ".");
            }
        }
    }

    /**
     * Whether a match is scheduled within a shooter log period's start and end dates, both inclusive.
     *
     * @param match      the match to check; must not be null.
     * @param shooterLogPeriod the shooter log period whose dates apply; must not be null. A log without a start or end date has
     *                   no bounds to check.
     * @return {@code true} if the match is within the log's dates, or the log has no dates.
     * @since 16.1.2
     */
    public static boolean isWithinDates(IpscMatch match, ShooterLogPeriod shooterLogPeriod) {
        if ((shooterLogPeriod.getStartDate() == null) || (shooterLogPeriod.getEndDate() == null)) {
            return true;
        }
        LocalDate matchDate = match.getScheduledDate().toLocalDate();
        return !matchDate.isBefore(shooterLogPeriod.getStartDate()) && !matchDate.isAfter(shooterLogPeriod.getEndDate());
    }

    /**
     * Describes a match that is scheduled outside a shooter log period's start and end dates, for reporting when the match
     * is read.
     *
     * @param match      the match to check; must not be null.
     * @param shooterLogPeriod the shooter log period that covers the match; must not be null.
     * @return the warning, or empty if the match is within the log's dates.
     * @since 16.4.0
     */
    public static Optional<String> describeOutsideDates(IpscMatch match, ShooterLogPeriod shooterLogPeriod) {
        if (isWithinDates(match, shooterLogPeriod)) {
            return Optional.empty();
        }
        return Optional.of("Match is scheduled for " + match.getScheduledDate().toLocalDate() + ", outside the dates "
                + shooterLogPeriod.getStartDate() + " to " + shooterLogPeriod.getEndDate() + " of shooter log period with ID "
                + shooterLogPeriod.getId() + ".");
    }
}
