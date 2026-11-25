package com.halu.perfume.dto.response;

import java.util.Map;

/**
 * Khung đánh giá ở trang sản phẩm: điểm trung bình (null = chưa có), số đánh giá, số đánh giá theo từng mức sao
 * (khóa "5" … "1"), số đánh giá bị cửa hàng ẩn do vi phạm quy định (để minh bạch), và một trang danh sách.
 */
public record DanhGiaSanPhamResponse(
        Double diemTrungBinh,
        int soDanhGia,
        Map<Integer, Long> theoSao,
        long soDaAn,
        TrangResponse<DanhGiaResponse> danhSach
) {
}
