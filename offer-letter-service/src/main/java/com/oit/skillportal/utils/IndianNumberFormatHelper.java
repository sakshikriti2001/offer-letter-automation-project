package com.oit.skillportal.utils;

public class IndianNumberFormatHelper {
    /**
     * Format any salary field (String/Number) into Indian number system with commas.
     * Returns "-" for null, empty, or zero values.
     */
    public static String formatIndianAmount(Object amount) {
        if (amount == null) return "-";
        String valueStr = amount.toString().trim();
        if (valueStr.isEmpty()) return "-";
        double value;
        try {
            value = Double.parseDouble(valueStr);
        } catch (NumberFormatException e) {
            return "-";
        }
        if (value == 0.0) return "-";
        long rounded = Math.round(value);

        // Indian number formatting (lakhs/crores)
        String num = Long.toString(rounded);
        int len = num.length();
        if (len > 3) {
            StringBuilder sb = new StringBuilder();
            int firstGroup = len % 2 == 0 ? 1 : 2;
            sb.append(num.substring(0, firstGroup));
            int i = firstGroup;
            while (i < len - 3) {
                sb.append(",");
                sb.append(num.substring(i, i + 2));
                i += 2;
            }
            sb.append(",");
            sb.append(num.substring(len - 3));
            return sb.toString();
        }
        return num;
    }
}
