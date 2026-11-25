package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Lát 9 – NV bán hàng hoàn tất yêu cầu đổi trả (S18) sau khi kho đã kiểm tra.
 * Hoàn tiền: soTienHoan (bắt buộc, ≤ số còn hoàn được), ghiChu = mã giao dịch chuyển khoản trả khách.
 * Đổi hàng: muc = biến thể giao cho khách (giá hiện tại; giá trị hàng trả được trừ vào, khách bù chênh lệch khi nhận),
 * nguoiNhan / sdtNhan / diaChiGiao trống = lấy theo đơn gốc; nhanTaiQuay = khách lấy hàng đổi tại cửa hàng ngay.
 */
public record HoanTatDoiTraRequest(
        Long soTienHoan,

        @Size(max = 200, message = "Ghi chú tối đa 200 ký tự")
        String ghiChu,

        @Size(max = 30, message = "Mỗi đơn tối đa 30 dòng")
        List<@Valid MucDatRequest> muc,

        Boolean nhanTaiQuay,

        @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String nguoiNhan,

        @Pattern(regexp = "^(0\\d{9})?$", message = "Số điện thoại gồm 10 số, bắt đầu bằng 0")
        String sdtNhan,

        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String diaChiGiao
) {
}
