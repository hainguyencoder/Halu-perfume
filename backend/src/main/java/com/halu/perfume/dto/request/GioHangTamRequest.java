package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Giỏ tạm của khách vãng lai (lưu trên trình duyệt): danh sách {bienTheId, soLuong}.
 * Dùng để xem giỏ tạm (tính giá, còn hàng) và để gộp vào giỏ trong CSDL sau khi đăng nhập.
 */
public record GioHangTamRequest(
        @NotNull(message = "Thiếu danh sách sản phẩm")
        @Size(max = 100, message = "Giỏ hàng quá nhiều dòng")
        List<@Valid @NotNull ThemVaoGioRequest> muc
) {
}
