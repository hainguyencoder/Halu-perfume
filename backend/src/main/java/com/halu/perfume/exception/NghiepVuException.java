package com.halu.perfume.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Lỗi nghiệp vụ có chủ đích (sai mật khẩu, email trùng, không tìm thấy...).
 * GlobalExceptionHandler đổi thành phản hồi JSON với mã HTTP tương ứng.
 */
@Getter
public class NghiepVuException extends RuntimeException {

    private final HttpStatus trangThai;
    private final Map<String, String> chiTiet;

    public NghiepVuException(HttpStatus trangThai, String thongBao, Map<String, String> chiTiet) {
        super(thongBao);
        this.trangThai = trangThai;
        this.chiTiet = chiTiet;
    }

    public NghiepVuException(HttpStatus trangThai, String thongBao) {
        this(trangThai, thongBao, null);
    }

    /** 400 – dữ liệu sai, gắn lỗi vào một ô nhập. */
    public static NghiepVuException khongHopLe(String truong, String thongBao) {
        return new NghiepVuException(HttpStatus.BAD_REQUEST, thongBao, Map.of(truong, thongBao));
    }

    /** 400 – nhiều ô nhập sai cùng lúc (key = tên ô, ví dụ "slug", "bienThe[0].sku"). */
    public static NghiepVuException nhieuLoi(Map<String, String> chiTiet) {
        return new NghiepVuException(HttpStatus.BAD_REQUEST, "Dữ liệu nhập chưa hợp lệ", Map.copyOf(chiTiet));
    }

    /** 409 – thao tác không làm được do trạng thái dữ liệu (ví dụ danh mục còn sản phẩm). */
    public static NghiepVuException xungDot(String thongBao) {
        return new NghiepVuException(HttpStatus.CONFLICT, thongBao);
    }

    /** 401 – sai thông tin đăng nhập. */
    public static NghiepVuException saiDangNhap(String thongBao) {
        return new NghiepVuException(HttpStatus.UNAUTHORIZED, thongBao);
    }

    /** 403 – biết là ai nhưng không được làm việc này (ví dụ tài khoản bị khóa). */
    public static NghiepVuException khongCoQuyen(String thongBao) {
        return new NghiepVuException(HttpStatus.FORBIDDEN, thongBao);
    }

    /** 404 – không tìm thấy dữ liệu. */
    public static NghiepVuException khongTimThay(String thongBao) {
        return new NghiepVuException(HttpStatus.NOT_FOUND, thongBao);
    }

    /** 409 – trùng dữ liệu đã có, gắn lỗi vào một ô nhập. */
    public static NghiepVuException trung(String truong, String thongBao) {
        return new NghiepVuException(HttpStatus.CONFLICT, thongBao, Map.of(truong, thongBao));
    }
}
