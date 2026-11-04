package com.gitlab.tirishin.temly.common.utils;

public class DataMaskingUtils {

    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) return "";
        int at = email.indexOf('@');
        if (at <= 0) return "***";

        return email.charAt(0) + "***" + email.substring(at);
    }

}
