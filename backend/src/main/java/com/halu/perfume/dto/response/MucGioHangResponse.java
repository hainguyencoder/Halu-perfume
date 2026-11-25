package com.halu.perfume.dto.response;

import com.halu.perfume.model.entity.BienThe;
import com.halu.perfume.model.entity.HinhAnh;
import com.halu.perfume.model.entity.SanPham;

/**
 * Một dòng giỏ hàng, giá theo giá hiện tại của biến thể.
 * tinhTrang cho biết dòng có mua được không; canhBao là câu giải thích cho khách (null nếu mua được).
 * Khách không thấy số tồn; chỉ khi chọn nhiều hơn số còn bán mới báo "chỉ còn N sản phẩm".
 * (Lát 13) doiTraDuoc = false: hàng chiết, giỏ và trang đặt hàng hiện nhãn "không áp dụng đổi trả".
 */
public record MucGioHangResponse(
        Long bienTheId,
        Long sanPhamId,
        String tenSanPham,
        String slug,
        String thuongHieu,
        String anh,
        int dungTichMl,
        String sku,
        long donGia,
        Long giaGoc,
        int soLuong,
        long thanhTien,
        TinhTrang tinhTrang,
        String canhBao,
        boolean doiTraDuoc
) {
    public enum TinhTrang {
        /** Mua được với số lượng đang chọn. */
        CO_THE_MUA,
        /** Biến thể hoặc sản phẩm đã bị ẩn. */
        NGUNG_BAN,
        /** Không còn chai nào bán được. */
        HET_HANG,
        /** Chọn nhiều hơn số còn bán được, hoặc vượt giới hạn mỗi sản phẩm. */
        KHONG_DU
    }

    /**
     * @param soLuongToiDa giới hạn số chai mỗi biến thể trong một giỏ (app.gio-hang.so-luong-toi-da)
     */
    public static MucGioHangResponse tu(BienThe bt, int soLuong, int soLuongToiDa) {
        SanPham sp = bt.getSanPham();
        TinhTrang tinhTrang;
        String canhBao = null;
        int conLai = bt.conLai();
        if (!bt.isDangBan() || !sp.isDangBan()) {
            tinhTrang = TinhTrang.NGUNG_BAN;
            canhBao = "Sản phẩm đã ngừng bán, vui lòng xóa khỏi giỏ";
        } else if (conLai == 0) {
            tinhTrang = TinhTrang.HET_HANG;
            canhBao = "Tạm hết hàng";
        } else if (soLuong > conLai) {
            tinhTrang = TinhTrang.KHONG_DU;
            canhBao = "Chỉ còn " + conLai + " sản phẩm, vui lòng giảm số lượng";
        } else if (soLuong > soLuongToiDa) {
            tinhTrang = TinhTrang.KHONG_DU;
            canhBao = "Mỗi sản phẩm mua tối đa " + soLuongToiDa;
        } else {
            tinhTrang = TinhTrang.CO_THE_MUA;
        }
        long donGia = bt.giaHienTai();
        return new MucGioHangResponse(
                bt.getId(), sp.getId(), sp.getTen(), sp.getSlug(), sp.getThuongHieu().getTen(),
                sp.anhChinh().map(HinhAnh::getUrl).orElse(null),
                bt.getDungTichMl(), bt.getSku(),
                donGia, bt.dangKhuyenMai() ? bt.getGia() : null,
                soLuong, donGia * soLuong, tinhTrang, canhBao,
                sp.getDanhMuc().isChoPhepDoiTra());
    }
}
