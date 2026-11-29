package za.co.hpsc.web.utils;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class NumberUtilTest {
    private static final int SCALE = 5;

    // calculatePercentage(BigDecimal, BigDecimal, int)
    @Test
    void testCalculatePercentage_whenValidInputs_thenReturnsCorrectPercentage() {
        // Arrange
        BigDecimal part = BigDecimal.valueOf(25);
        BigDecimal total = BigDecimal.valueOf(100);
        BigDecimal expected = BigDecimal.valueOf(25).setScale(SCALE,
                RoundingMode.DOWN);

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, SCALE);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenPartZero_thenReturnsZero() {
        // Arrange
        BigDecimal part = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.valueOf(100);
        BigDecimal expected = BigDecimal.ZERO.setScale(SCALE,
                RoundingMode.DOWN);

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, SCALE);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenNegativeValues_thenReturnsCorrectPercentage() {
        // Arrange
        BigDecimal part = BigDecimal.valueOf(-25);
        BigDecimal total = BigDecimal.valueOf(100);
        BigDecimal expected = BigDecimal.valueOf(-25).setScale(SCALE,
                RoundingMode.DOWN);

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, SCALE);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenRoundingNeeded_thenReturnsRoundedPercentage() {
        // Arrange
        BigDecimal part = BigDecimal.valueOf(33);
        BigDecimal total = BigDecimal.valueOf(200);
        BigDecimal expected = BigDecimal.valueOf(16.50).setScale(SCALE,
                RoundingMode.DOWN);

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, SCALE);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenTotalZero_thenReturnsZero() {
        // Arrange
        BigDecimal part = BigDecimal.valueOf(25);
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal expected = BigDecimal.ZERO.setScale(SCALE,
                RoundingMode.DOWN);

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, SCALE);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenNullTotal_thenReturnsZero() {
        // Arrange
        BigDecimal part = BigDecimal.valueOf(25);
        BigDecimal expected = BigDecimal.ZERO.setScale(SCALE,
                RoundingMode.DOWN);

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(null, part, SCALE);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenCustomScale_thenReturnsPercentageWithGivenScale() {
        // Arrange
        BigDecimal part = BigDecimal.ONE;
        BigDecimal total = BigDecimal.valueOf(3);
        BigDecimal expected = new BigDecimal("33.3333");

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, 4);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenZeroScale_thenReturnsWholeNumberCutOff() {
        // Arrange
        BigDecimal part = BigDecimal.valueOf(2);
        BigDecimal total = BigDecimal.valueOf(3);
        BigDecimal expected = new BigDecimal("66");

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(total, part, 0);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testCalculatePercentage_whenDroppedDigitsWouldRoundUp_thenAlwaysRoundsDown() {
        // Act & Assert
        // 2 / 3 is 66.666...%, which half up would give as 66.67
        assertEquals(new BigDecimal("66.66"),
                NumberUtil.calculatePercentage(BigDecimal.valueOf(3), BigDecimal.valueOf(2), 2));
        // 199 / 200 is 99.5%, which half up would give as 100
        assertEquals(new BigDecimal("99"),
                NumberUtil.calculatePercentage(BigDecimal.valueOf(200), BigDecimal.valueOf(199), 0));
        // 999999 / 1000000 is 99.9999%, which would reach 100.00 if rounded
        assertEquals(new BigDecimal("99.99"),
                NumberUtil.calculatePercentage(BigDecimal.valueOf(1000000), BigDecimal.valueOf(999999), 2));
        // 1 / 7 is 14.2857142...%
        assertEquals(new BigDecimal("14.2857"),
                NumberUtil.calculatePercentage(BigDecimal.valueOf(7), BigDecimal.ONE, 4));
    }

    @Test
    void testCalculatePercentage_whenNegativePartWouldRoundUp_thenCutsOffTowardsZero() {
        // Act & Assert
        assertEquals(new BigDecimal("-66.66"),
                NumberUtil.calculatePercentage(BigDecimal.valueOf(3), BigDecimal.valueOf(-2), 2));
    }

    @Test
    void testCalculatePercentage_whenPartEqualsWhole_thenReturnsOneHundred() {
        // Act & Assert
        assertEquals(new BigDecimal("100.00"),
                NumberUtil.calculatePercentage(BigDecimal.valueOf(7), BigDecimal.valueOf(7), 2));
    }

    @Test
    void testCalculatePercentage_whenNullTotalAndCustomScale_thenReturnsZeroWithGivenScale() {
        // Arrange
        BigDecimal expected = new BigDecimal("0.000");

        // Act
        BigDecimal result = NumberUtil.calculatePercentage(null, BigDecimal.TEN, 3);

        // Assert
        assertEquals(expected, result);
    }

    // formatBigDecimal(BigDecimal, int)
    @Test
    void testFormatBigDecimal_whenNonNullValue_thenReturnsFormattedString() {
        // Arrange
        BigDecimal value = new BigDecimal("123.456");
        int scale = 2;
        String expected = "123.45";

        // Act
        String result = NumberUtil.formatBigDecimal(value, scale);

        // Assert
        assertEquals(expected, result);
    }

    @Test
    void testFormatBigDecimal_whenDroppedDigitsWouldRoundUp_thenAlwaysRoundsDown() {
        // Arrange
        int scale = 2;

        // Act & Assert
        // Whatever the dropped digits are, even 9s that would carry into the last kept digit, the value is cut off
        assertEquals("1.23", NumberUtil.formatBigDecimal(new BigDecimal("1.239"), scale));
        assertEquals("1.23", NumberUtil.formatBigDecimal(new BigDecimal("1.235"), scale));
        assertEquals("1.23", NumberUtil.formatBigDecimal(new BigDecimal("1.2399999999"), scale));
        assertEquals("0.99", NumberUtil.formatBigDecimal(new BigDecimal("0.999"), scale));
        assertEquals("99.99", NumberUtil.formatBigDecimal(new BigDecimal("99.9999"), scale));
        assertEquals("0", NumberUtil.formatBigDecimal(new BigDecimal("0.99"), 0));
        assertEquals("123", NumberUtil.formatBigDecimal(new BigDecimal("123.99"), 0));
    }

    @Test
    void testFormatBigDecimal_whenValueNeedsNoRounding_thenKeepsItsDigitsAndPadsWithZeros() {
        // Act & Assert
        assertEquals("1.20", NumberUtil.formatBigDecimal(new BigDecimal("1.2"), 2));
        assertEquals("1.23", NumberUtil.formatBigDecimal(new BigDecimal("1.23"), 2));
        assertEquals("100.00", NumberUtil.formatBigDecimal(new BigDecimal("100"), 2));
    }

    @Test
    void testFormatBigDecimal_whenValueIsZero_thenReturnsZeroPaddedToTheScale() {
        // Act & Assert
        assertEquals("0.00", NumberUtil.formatBigDecimal(BigDecimal.ZERO, 2));
        assertEquals("0.00", NumberUtil.formatBigDecimal(new BigDecimal("0.00"), 2));
        assertEquals("0", NumberUtil.formatBigDecimal(BigDecimal.ZERO, 0));
    }

    @Test
    void testFormatBigDecimal_whenValueIsBelowTheScale_thenReturnsZero() {
        // Act & Assert
        assertEquals("0.00", NumberUtil.formatBigDecimal(new BigDecimal("0.009"), 2));
        assertEquals("0.00", NumberUtil.formatBigDecimal(new BigDecimal("0.001"), 2));
        assertEquals("0.00", NumberUtil.formatBigDecimal(new BigDecimal("1E-10"), 2));
    }

    @Test
    void testFormatBigDecimal_whenValueIsLarge_thenKeepsEveryIntegerDigitAndRoundsDown() {
        // Act & Assert
        assertEquals("123456789012.34", NumberUtil.formatBigDecimal(new BigDecimal("123456789012.349"), 2));
        assertEquals("1000.00", NumberUtil.formatBigDecimal(new BigDecimal("1E+3"), 2));
    }

    @Test
    void testFormatBigDecimal_whenScaleIsHigherThanTheValue_thenPadsWithZerosWithoutChangingIt() {
        // Act & Assert
        assertEquals("1.234500", NumberUtil.formatBigDecimal(new BigDecimal("1.2345"), 6));
        assertEquals("5.0000", NumberUtil.formatBigDecimal(new BigDecimal("5"), 4));
    }

    @Test
    void testFormatBigDecimal_whenValueIsNegative_thenCutsOffTheDigitsTowardsZero() {
        // Act & Assert
        // DOWN truncates, so a negative value is cut off at its scale like a positive one, towards zero
        assertEquals("-1.23", NumberUtil.formatBigDecimal(new BigDecimal("-1.231"), 2));
        assertEquals("-1.23", NumberUtil.formatBigDecimal(new BigDecimal("-1.239"), 2));
        assertEquals("0.00", NumberUtil.formatBigDecimal(new BigDecimal("-0.001"), 2));
        assertEquals("-1.23", NumberUtil.formatBigDecimal(new BigDecimal("-1.23"), 2));
    }

    @Test
    void testFormatBigDecimal_whenNullValueAndNoDecimals_thenReturnsZeroWithoutADecimalPoint() {
        // Act & Assert
        assertEquals("0", NumberUtil.formatBigDecimal(null, 0));
        assertEquals("0.0000", NumberUtil.formatBigDecimal(null, 4));
    }

    @Test
    void testFormatBigDecimal_whenNullValue_thenReturnsZeroString() {
        // Arrange
        int scale = 2;
        String expected = "0.00";

        // Act
        String result = NumberUtil.formatBigDecimal(null, scale);

        // Assert
        assertEquals(expected, result);
    }
}
