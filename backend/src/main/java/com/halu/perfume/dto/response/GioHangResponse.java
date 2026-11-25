package com.halu.perfume.dto.response;

import java.util.List;

/**
 * Giỏ hàng trả về sau mỗi thao tác (sơ đồ S6: "giỏ hàng mới, tổng tiền").
 * tamTinh chỉ cộng các dòng mua được; coTheDatHang = có ít nhất 1 dòng và mọi dòng đều mua được.
 * thongBao: các dòng bị bỏ / giảm số lượng khi gộp giỏ tạm sau đăng nhập (thường rỗng).
 */
public record GioHangResponse(
        List<MucGioHangResponse> muc,
        int tongSoLuong,
        long tamTinh,
        boolean coTheDatHang,
        int soLuongToiDa,
        List<String> thongBao
) {
    public static GioHangResponse tu(List<MucGioHangResponse> muc, int soLuongToiDa, List<String> thongBao) {
        int tongSoLuong = muc.stream().mapToInt(MucGioHangResponse::soLuong).sum();
        long tamTinh = muc.stream()
                .filter(m -> m.tinhTrang() == MucGioHangResponse.TinhTrang.CO_THE_MUA)
                .mapToLong(MucGioHangResponse::thanhTien).sum();
        boolean coTheDatHang = !muc.isEmpty()
                && muc.stream().allMatch(m -> m.tinhTrang() == MucGioHangResponse.TinhTrang.CO_THE_MUA);
        return new GioHangResponse(muc, tongSoLuong, tamTinh, coTheDatHang, soLuongToiDa, List.copyOf(thongBao));
    }
}
