package org.institute.alumni.config;

/** Mobile numbers as people type them, turned into one form so the same number always matches. */
public final class Phones {

    private Phones() {
    }

    /**
     * "+919876543210" from "98765 43210", "09876543210", "+91 98765-43210" and the like.
     * A number typed without a country code is taken to be Indian.
     * Returns null when what was typed is not a phone number.
     */
    public static String normalise(String typed) {
        if (typed == null) {
            return null;
        }
        String t = typed.trim();
        if (t.isEmpty() || !t.matches("\\+?[0-9 ().\\-]+")) {
            return null;
        }
        String digits = t.replaceAll("[^0-9]", "");
        if (t.startsWith("+")) {
            return digits.length() >= 8 && digits.length() <= 15 ? "+" + digits : null;
        }
        if (digits.length() == 10) {
            return "+91" + digits;
        }
        if (digits.length() == 11 && digits.startsWith("0")) {
            return "+91" + digits.substring(1);
        }
        if (digits.length() == 12 && digits.startsWith("91")) {
            return "+" + digits;
        }
        return null;
    }

    /** "+91 98765 43210" for an Indian number; any other number as it is stored. */
    public static String pretty(String number) {
        if (number == null) {
            return null;
        }
        if (number.startsWith("+91") && number.length() == 13) {
            return "+91 " + number.substring(3, 8) + " " + number.substring(8);
        }
        return number;
    }
}
