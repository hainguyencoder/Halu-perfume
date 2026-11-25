package com.halu.perfume.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Tạo slug cho đường dẫn web: "Nước hoa Đẹp 100ml" → "nuoc-hoa-dep-100ml". */
public final class TaoSlug {

    private static final Pattern DAU = Pattern.compile("\\p{M}+");
    private static final Pattern KHONG_PHAI_CHU_SO = Pattern.compile("[^a-z0-9]+");
    private static final Pattern GACH_HAI_DAU = Pattern.compile("(^-+|-+$)");

    private TaoSlug() {
    }

    public static String tu(String chuoi, int doDaiToiDa) {
        if (chuoi == null) {
            return "";
        }
        String s = Normalizer.normalize(chuoi.trim(), Normalizer.Form.NFD);
        s = DAU.matcher(s).replaceAll("").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        s = KHONG_PHAI_CHU_SO.matcher(s).replaceAll("-");
        s = GACH_HAI_DAU.matcher(s).replaceAll("");
        if (s.length() > doDaiToiDa) {
            s = GACH_HAI_DAU.matcher(s.substring(0, doDaiToiDa)).replaceAll("");
        }
        return s;
    }

    /** Thêm -2, -3… cho tới khi không trùng (dùng khi slug tự tạo từ tên). */
    public static String khongTrung(String goc, Predicate<String> daCo) {
        String slug = goc;
        for (int i = 2; daCo.test(slug); i++) {
            slug = goc + "-" + i;
        }
        return slug;
    }
}
