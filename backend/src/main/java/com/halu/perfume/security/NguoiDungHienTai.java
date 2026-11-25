package com.halu.perfume.security;

import org.springframework.security.core.Authentication;

/** Lấy id người đang gọi API từ Authentication (NguoiDungJwtConverter đặt tên = id). */
public final class NguoiDungHienTai {

    private NguoiDungHienTai() {
    }

    public static Long id(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
