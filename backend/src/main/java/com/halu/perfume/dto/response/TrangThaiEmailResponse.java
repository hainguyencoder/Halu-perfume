package com.halu.perfume.dto.response;

/** Cấu hình gửi email hiện tại (trang quản trị): đã khai báo Gmail chưa, gửi từ địa chỉ nào. */
public record TrangThaiEmailResponse(boolean daCauHinh, String diaChiGui) {
}
