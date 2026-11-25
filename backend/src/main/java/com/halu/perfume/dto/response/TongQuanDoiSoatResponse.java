package com.halu.perfume.dto.response;

import java.util.List;

/**
 * Lát 7 – số đơn, số tiền đang chờ đối soát (đầu trang Đối soát, thẻ ở Tổng quan).
 * codTheoDonVi: mỗi đơn vị vận chuyển một dòng; donVi = "TAI_QUAY" là tiền mặt thu tại cửa hàng.
 */
public record TongQuanDoiSoatResponse(
        long soChuyenKhoan,
        long tienChuyenKhoan,
        long soCod,
        long tienCod,
        List<NhomCod> codTheoDonVi
) {
    public record NhomCod(String donVi, long soDon, long tongTien) {
    }
}
