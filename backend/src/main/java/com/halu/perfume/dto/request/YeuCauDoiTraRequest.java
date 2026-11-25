package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.HinhThucDT;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Lát 9 – khách gửi yêu cầu đổi trả cho đơn đã giao (UC06, S10). Ảnh chai (tùy chọn) gửi kèm ở ô multipart "anh".
 * (Nâng cấp 2026-11-20) Hoàn tiền cho đơn COD / chuyển khoản: bắt buộc tài khoản nhận tiền – đủ nganHang + soTaiKhoan +
 * chuTaiKhoan, hoặc ảnh mã QR ngân hàng ở ô multipart "qr" (hoặc cả hai). Đơn VNPay / MoMo hoàn qua cổng, không cần.
 */
public record YeuCauDoiTraRequest(
        @NotBlank(message = "Thiếu mã đơn")
        @Size(max = 20, message = "Mã đơn không hợp lệ")
        String maDon,

        @NotNull(message = "Vui lòng chọn đổi hàng hoặc hoàn tiền")
        HinhThucDT hinhThuc,

        @NotBlank(message = "Vui lòng nhập lý do đổi trả")
        @Size(max = 1000, message = "Lý do tối đa 1000 ký tự")
        String lyDo,

        @NotEmpty(message = "Vui lòng chọn sản phẩm muốn đổi trả")
        @Size(max = 30, message = "Quá nhiều dòng")
        List<@Valid MucTraRequest> muc,

        @Size(max = 100, message = "Tên ngân hàng tối đa 100 ký tự")
        String nganHang,

        @Size(max = 30, message = "Số tài khoản không hợp lệ")
        String soTaiKhoan,

        @Size(max = 100, message = "Tên chủ tài khoản tối đa 100 ký tự")
        String chuTaiKhoan
) {
    /** Trả bao nhiêu chai của một dòng đơn. */
    public record MucTraRequest(
            @NotNull(message = "Thiếu dòng đơn")
            Long mucDonHangId,

            @NotNull(message = "Vui lòng nhập số lượng")
            Integer soLuong
    ) {
    }
}
