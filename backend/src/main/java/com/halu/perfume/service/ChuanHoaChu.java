package com.halu.perfume.service;

import java.util.regex.Pattern;

/**
 * Chuẩn hóa chữ người dùng gõ trước khi lưu và kiểm tra trùng:
 * "  Maison   Thu " → "Maison Thu" (gộp mọi khoảng trắng liên tiếp, kể cả dấu cách không ngắt khi copy từ web).
 */
public final class ChuanHoaChu {

    /** UNICODE_CHARACTER_CLASS: \s gồm cả U+00A0 (dấu cách không ngắt), tab, xuống dòng. */
    private static final Pattern KHOANG_TRANG = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);

    private ChuanHoaChu() {
    }

    /** Tên một dòng (thương hiệu, danh mục, sản phẩm, quốc gia). null giữ nguyên null. */
    public static String ten(String chuoi) {
        if (chuoi == null) {
            return null;
        }
        return KHOANG_TRANG.matcher(chuoi).replaceAll(" ").strip();
    }

    /** Như ten(), nhưng chuỗi rỗng sau khi chuẩn hóa thành null (ô không bắt buộc). */
    public static String tenHoacNull(String chuoi) {
        String s = ten(chuoi);
        return (s == null || s.isEmpty()) ? null : s;
    }
}
