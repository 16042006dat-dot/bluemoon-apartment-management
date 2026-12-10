package com.bluemoon.backend.util;

import java.util.Locale;

public final class SearchUtil {

    private SearchUtil() {
    }

    /** " A01 " -> "%a01%"; chuỗi trống -> null (không lọc). */
    public static String likePattern(String keyword) {
        return keyword == null || keyword.isBlank() ? null : "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
    }

    /** Cắt khoảng trắng 2 đầu; chuỗi trống -> null. */
    public static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
