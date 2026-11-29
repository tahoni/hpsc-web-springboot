package za.co.hpsc.web.utils;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class NumberUtilTest {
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
