package com.halu.perfume.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Ảnh nhập bằng link trên web (logo thương hiệu, ảnh sản phẩm): chỉ nhận link http / https đầy đủ. */
public final class LinkAnh {

    public static final String LOI = "Link ảnh phải là địa chỉ đầy đủ, bắt đầu bằng http:// hoặc https://";

    private LinkAnh() {
    }

    /** Link http / https có tên miền, không có khoảng trắng (đã strip hai đầu trước khi gọi). */
    public static boolean hopLe(String link) {
        if (link == null || link.isEmpty()) {
            return false;
        }
        try {
            URI uri = new URI(link);
            String giaoThuc = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            return (giaoThuc.equals("http") || giaoThuc.equals("https")) && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
