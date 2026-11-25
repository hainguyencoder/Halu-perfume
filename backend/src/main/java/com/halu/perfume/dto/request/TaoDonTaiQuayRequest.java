package com.halu.perfume.dto.request;

import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Nhân viên tạo đơn thay khách (UC18): tại quầy, qua Zalo, Facebook.
 * khachHangId: gắn với tài khoản khách (tùy chọn, để khách xem được đơn); trống = khách lẻ.
 * nhanTaiQuay (chỉ kênh CUA_HANG): khách lấy hàng ngay, không giao, không phí ship; phải trả tiền ngay.
 * daNhanTien (chuyển khoản): nhân viên đã thấy tiền vào tài khoản; chưa thì đơn chờ chuyển khoản như đơn web.
 * phiShip: trống = theo quy tắc chuẩn (như web); nhập số = phí nhân viên thỏa thuận với khách.
 * Ô đúng / sai dùng Boolean (thiếu = false): Jackson 3 báo lỗi khi thiếu giá trị cho boolean nguyên thủy.
 */
public record TaoDonTaiQuayRequest(
        @NotNull(message = "Vui lòng chọn kênh bán")
        KenhBan kenh,

        Long khachHangId,

        @NotBlank(message = "Vui lòng nhập tên người nhận")
        @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String nguoiNhan,

        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 số, bắt đầu bằng 0")
        String sdtNhan,

        Boolean nhanTaiQuay,

        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String diaChiGiao,

        @NotNull(message = "Vui lòng chọn cách thanh toán")
        PhuongThuc phuongThuc,

        Boolean daNhanTien,

        @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự")
        String maGiaoDich,

        @Size(max = 40, message = "Mã giảm giá không hợp lệ")
        String maGiamGia,

        @Min(value = 0, message = "Phí giao hàng không được âm")
        Long phiShip,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String ghiChu,

        @NotEmpty(message = "Vui lòng chọn ít nhất 1 sản phẩm")
        @Size(max = 30, message = "Mỗi đơn tối đa 30 dòng")
        List<@Valid MucDatRequest> muc,

        Long tongTienDuKien
) {
}
