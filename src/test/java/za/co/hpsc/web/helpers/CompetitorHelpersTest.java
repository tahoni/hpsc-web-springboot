package za.co.hpsc.web.helpers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CompetitorHelpersTest {

    // toSentenceCaseLastName(String)
    @Test
    void testToSentenceCaseLastName_whenNull_thenReturnsEmptyString() {
        // Act & Assert
        assertEquals("", CompetitorHelpers.toSentenceCaseLastName(null));
    }

    @Test
    void testToSentenceCaseLastName_whenNoParticles_thenReturnsUnchanged() {
        // Act & Assert
        assertEquals("O'Neil-Smith", CompetitorHelpers.toSentenceCaseLastName("O'Neil-Smith"));
    }

    @Test
    void testToSentenceCaseLastName_whenSingleParticle_thenLowerCasesIt() {
        // Act & Assert
        assertEquals("du Plessis", CompetitorHelpers.toSentenceCaseLastName("Du Plessis"));
    }

    @Test
    void testToSentenceCaseLastName_whenMultipleParticles_thenLowerCasesAllOfThem() {
        // Act & Assert
        assertEquals("van der Merwe", CompetitorHelpers.toSentenceCaseLastName("Van Der Merwe"));
    }

    @Test
    void testToSentenceCaseLastName_whenSurnameStartsWithParticleLetters_thenReturnsUnchanged() {
        // Act & Assert
        assertEquals("Dube", CompetitorHelpers.toSentenceCaseLastName("Dube"));
        assertEquals("Vanderbilt", CompetitorHelpers.toSentenceCaseLastName("Vanderbilt"));
    }

    @Test
    void testToSentenceCaseLastName_whenLastWordIsParticle_thenKeepsItCapitalised() {
        // Act & Assert
        assertEquals("Van", CompetitorHelpers.toSentenceCaseLastName("Van"));
        assertEquals("de Van", CompetitorHelpers.toSentenceCaseLastName("De Van"));
    }

    @Test
    void testToSentenceCaseLastName_whenHyphenatedWithParticles_thenLowerCasesThem() {
        // Act & Assert
        assertEquals("Smith-van der Merwe", CompetitorHelpers.toSentenceCaseLastName("Smith-Van Der Merwe"));
        assertEquals("du Plessis-de Villiers", CompetitorHelpers.toSentenceCaseLastName("Du Plessis-De Villiers"));
        assertEquals("Botha-Smith", CompetitorHelpers.toSentenceCaseLastName("Botha-Smith"));
    }

    @Test
    void testToSentenceCaseLastName_whenHyphenatedEndsWithParticle_thenKeepsItCapitalised() {
        // Act & Assert
        assertEquals("Smith-Van", CompetitorHelpers.toSentenceCaseLastName("Smith-Van"));
    }

    @Test
    void testToSentenceCaseLastName_whenMcPrefix_thenCapitalisesTheNextLetter() {
        // Act & Assert
        assertEquals("McDonald", CompetitorHelpers.toSentenceCaseLastName("Mcdonald"));
        assertEquals("McKenzie", CompetitorHelpers.toSentenceCaseLastName("mckenzie"));
        assertEquals("McIntyre", CompetitorHelpers.toSentenceCaseLastName("Mcintyre"));
        assertEquals("Smith-McDonald", CompetitorHelpers.toSentenceCaseLastName("Smith-Mcdonald"));
        assertEquals("van der McDonald", CompetitorHelpers.toSentenceCaseLastName("Van Der Mcdonald"));
    }

    @Test
    void testToSentenceCaseLastName_whenAlreadyMcCased_thenReturnsUnchanged() {
        // Act & Assert
        assertEquals("McDonald", CompetitorHelpers.toSentenceCaseLastName("McDonald"));
    }

    @Test
    void testToSentenceCaseLastName_whenZuluMchOrMcuSurname_thenReturnsUnchanged() {
        // Act & Assert
        assertEquals("Mchunu", CompetitorHelpers.toSentenceCaseLastName("Mchunu"));
        assertEquals("Mcunu", CompetitorHelpers.toSentenceCaseLastName("Mcunu"));
    }

    @Test
    void testToSentenceCaseLastName_whenMcOnly_thenReturnsUnchanged() {
        // Act & Assert
        assertEquals("Mc", CompetitorHelpers.toSentenceCaseLastName("Mc"));
    }

    @Test
    void testToSentenceCaseLastName_whenEmpty_thenReturnsEmpty() {
        // Act & Assert
        assertEquals("", CompetitorHelpers.toSentenceCaseLastName(""));
    }

    // cleanCompetitorName(String)
    @Test
    void testCleanCompetitorName_whenNull_thenReturnsEmptyString() {
        // Act & Assert
        assertEquals("", CompetitorHelpers.cleanCompetitorName(null));
    }

    @Test
    void testCleanCompetitorName_whenPositionPrefix_thenRemovesPosition() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("1 - John Smith"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("12-John Smith"));
        assertEquals("John", CompetitorHelpers.cleanCompetitorName("123-John"));
    }

    @Test
    void testCleanCompetitorName_whenPositionPrefix_thenKeepsHyphensInTheRestOfTheName() {
        // Act & Assert
        assertEquals("Smith-Jones - Sr", CompetitorHelpers.cleanCompetitorName("1 - Smith-Jones - Sr"));
    }

    @Test
    void testCleanCompetitorName_whenRangeOfficerMarker_thenRemovesMarkerWhereverItAppears() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith (RO)"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("1 - John Smith RO"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("RO John Smith"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John (RO) Smith"));
    }

    @Test
    void testCleanCompetitorName_whenRoInsideAWord_thenLeavesItAlone() {
        // Act & Assert
        assertEquals("Romeo Rowe", CompetitorHelpers.cleanCompetitorName("Romeo Rowe"));
        assertEquals("Pedro Smith", CompetitorHelpers.cleanCompetitorName("Pedro Smith"));
    }

    @Test
    void testCleanCompetitorName_whenFullStops_thenRemovesThem() {
        // Act & Assert
        assertEquals("J Smith", CompetitorHelpers.cleanCompetitorName("J. Smith"));
    }

    @Test
    void testCleanCompetitorName_whenExtraWhitespace_thenCollapsesAndTrims() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John  Smith"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("  John \t Smith  "));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John     Smith"));
    }

    @Test
    void testCleanCompetitorName_whenTrailingDigits_thenRemovesAllOfThem() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 2"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 12"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 123"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith12"));
    }

    @Test
    void testCleanCompetitorName_whenFourOrMoreTrailingDigits_thenRemovesAllOfThem() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 1234"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 1234567890"));
    }

    @Test
    void testCleanCompetitorName_whenRangeOfficerMarkerAndTrailingDigits_thenRemovesBoth() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith (RO) 12"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("RO John Smith 123"));
    }

    @Test
    void testCleanCompetitorName_whenTrailingDigitsFollowedByWhitespace_thenRemovesThem() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 12 "));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith 2  \t"));
    }

    @Test
    void testCleanCompetitorName_whenWhitespaceBeforeTrailingDigits_thenRemovesAllOfIt() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith   12"));
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith \t 2 \t "));
    }

    @Test
    void testCleanCompetitorName_whenPositionAndTrailingDigits_thenRemovesBoth() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("1 - John Smith 12"));
    }

    @Test
    void testCleanCompetitorName_whenDigitsNotAtTheEnd_thenKeepsThem() {
        // Act & Assert
        assertEquals("John 2 Smith", CompetitorHelpers.cleanCompetitorName("John 2 Smith"));
        assertEquals("John 12 Smith", CompetitorHelpers.cleanCompetitorName("John 12 Smith"));
    }

    @Test
    void testCleanCompetitorName_whenNothingToClean_thenReturnsUnchanged() {
        // Act & Assert
        assertEquals("John Smith", CompetitorHelpers.cleanCompetitorName("John Smith"));
        assertEquals("Smith-Jones", CompetitorHelpers.cleanCompetitorName("Smith-Jones"));
        assertEquals("-12-John Smith", CompetitorHelpers.cleanCompetitorName("-12-John Smith"));
    }
}
