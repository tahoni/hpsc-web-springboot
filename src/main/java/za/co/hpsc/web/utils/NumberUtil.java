package za.co.hpsc.web.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Utility class providing methods for numeric calculations and operations.
 *
 * <p>
 * The {@code NumberUtil} class offers static methods for common numerical tasks. These methods
 * are designed to handle various use cases where numerical computations are required.
 * </p>
 *
 * @since 1.1.3
 */
public final class NumberUtil {
    private NumberUtil() {
        // Utility class, not to be instantiated
    }

    /**
     * Calculates the percentage of a portion relative to a total.
     *
     * <p>
     * The result is cut off at the given scale, not rounded, so {@code 2} of {@code 3} is {@code 66.66} at a scale of
     * two. If the whole is null or zero, the method returns a value of zero, to the given scale.
     * </p>
     *
     * @param whole the whole or total value.
     *              Can be null or zero.
     * @param part  the portion or subset of the whole to calculate percentage for.
     *              Must not be null.
     * @param scale the number of decimal places of the result, cut off using {@code RoundingMode.DOWN} rather than
     *              rounded, so the percentage is never rounded up.
     * @return the percentage of {@code part} relative to {@code whole}, scaled to {@code scale}.
     * If {@code whole} is null or zero, returns zero.
     * @since 1.1.3
     */
    public static BigDecimal calculatePercentage(BigDecimal whole, BigDecimal part, int scale) {
        BigDecimal result = BigDecimal.ZERO;
        // Divides to two digits beyond the scale (the factor of 100), then multiplies by 100
        if ((whole != null) && (whole.compareTo(BigDecimal.ZERO) != 0)) {
            result = part.divide(whole, scale + 2, RoundingMode.DOWN)
                    .multiply(BigDecimal.valueOf(100));
        }
        // Scales the result to the given scale
        return result.setScale(scale, RoundingMode.DOWN);
    }

    /**
     * Formats a {@code BigDecimal} value to a specified scale using {@code RoundingMode.DOWN}, so the
     * digits beyond the scale are cut off and the value is never rounded up, whether it is positive or negative.
     * If the input value is null, the method uses {@code BigDecimal.ZERO} as the default value.
     *
     * @param value the {@code BigDecimal} value to format.
     *              Can be null.
     * @param scale the scale to which the value should be formatted.
     * @return the formatted {@code BigDecimal} value as a String, scaled to the specified scale.
     * @since 4.1.0
     */
    public static String formatBigDecimal(BigDecimal value, int scale) {
        BigDecimal result = ValueUtil.nullAsDefault(value, BigDecimal.ZERO);
        // Scales the result to the given scale
        return result.setScale(scale, RoundingMode.DOWN).toString();
    }
}
