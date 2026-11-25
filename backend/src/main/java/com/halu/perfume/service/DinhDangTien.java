package com.halu.perfume.service;

import java.text.NumberFormat;
import java.util.Locale;

/** Viết số tiền trong câu thông báo: 1500000 → "1.500.000 ₫" (giống dinhDangTien ở frontend). */
public final class DinhDangTien {

    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    private DinhDangTien() {
    }

    public static String tu(long soTien) {
        NumberFormat f = NumberFormat.getIntegerInstance(VI);
        f.setGroupingUsed(true);
        return f.format(soTien) + " ₫";
    }
}
