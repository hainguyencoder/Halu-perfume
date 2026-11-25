package com.halu.perfume.dto.request;

import java.util.List;

/** Tính trước tiền của đơn tại quầy đang nhập (không kiểm tra các ô khác, không giữ hàng). */
public record XemTruocTaiQuayRequest(
        List<MucDatRequest> muc,
        String maGiamGia,
        Boolean nhanTaiQuay,
        Long phiShip
) {
}
