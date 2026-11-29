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
