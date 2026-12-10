package com.bancosabana.withdrawals.domain;

public final class DocumentRules {

    private DocumentRules() {
    }

    public static boolean validType(String type) {
        return "CC".equals(type) || "CE".equals(type);
    }

    public static boolean validNumber(String type, String number) {
        if (number == null || !number.chars().allMatch(Character::isDigit)) {
            return false;
        }
        int length = number.length();
        if ("CC".equals(type)) {
            return length >= 6 && length <= 10;
        }
        if ("CE".equals(type)) {
            return length >= 6 && length <= 7;
        }
        return false;
    }
}
