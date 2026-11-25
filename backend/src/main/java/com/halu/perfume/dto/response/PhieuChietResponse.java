package com.halu.perfume.dto.response;

import java.util.List;

/** (Lát 13) Kết quả lập phiếu chiết: các dòng lịch sử cùng maPhieu, tồn mới của chai nguồn và hàng chiết, cảnh báo sắp hết. */
public record PhieuChietResponse(
        String thongBao,
        String maPhieu,
        List<BienDongKhoResponse> bienDong,
        TonKhoResponse nguon,
        List<TonKhoResponse> hangChiet,
        List<String> canhBao
) {
}
