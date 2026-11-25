package com.halu.perfume.dto.response;

import java.util.List;

/**
 * Kết quả gợi ý mùi hương (S4).
 * tieuChi: câu trả lời đã đổi thành bộ lọc (để khách hiểu vì sao ra kết quả này).
 * khopDayDu = false khi không có sản phẩm nào hợp nhóm hương đã chọn, danh sách là các sản phẩm gần nhất.
 */
public record GoiYResponse(
        List<String> tieuChi,
        boolean khopDayDu,
        List<SanPhamGoiY> sanPham
) {
    /** diemPhuHop càng cao càng hợp; lyDo = các điểm hợp với câu trả lời. */
    public record SanPhamGoiY(SanPhamTomTatResponse sanPham, int diemPhuHop, List<String> lyDo) {
    }
}
