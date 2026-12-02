package com.halu.perfume.model.entity;

import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.model.enums.TrangThaiTT;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Kiểm thử đơn vị DV-20 … DV-35: đơn hàng (dòng đơn, tiền, trạng thái, vận đơn) và thanh toán. */
class DonHangThanhToanTest {

    private static final String NV = "Nhân viên thử";

    private static BienThe bienThe(boolean choPhepDoiTra, long gia, Long giaKM) {
        DanhMuc dm = new DanhMuc(choPhepDoiTra ? "Nam" : "Chiết", choPhepDoiTra ? "nam" : "chiet", 1, choPhepDoiTra);
        SanPham sp = new SanPham("Another 13", "another-13", null, null, null, null, true, dm, null);
        BienThe bt = new BienThe("LL-A13", 100, gia, giaKM, true);
        sp.themBienThe(bt);
        return bt;
    }

    /** Đơn có 1 dòng × soLuong, đã chốt tiền và tạo thanh toán. */
    private static DonHang don(PhuongThuc pt, long gia, int soLuong, long phiShip, long giam) {
        DonHang d = new DonHang("HL261202ABCD", KenhBan.WEBSITE, null, "Nguyễn Văn A", "0912345678", "Hà Nội", null);
        d.themMuc(bienThe(true, gia, null), soLuong);
        d.chotTien(phiShip, giam);
        d.taoThanhToan(pt, LocalDateTime.now().plusMinutes(30));
        d.batDau(NV, "Tạo đơn");
        return d;
    }

    @Test
    @DisplayName("DV-20 dòng đơn chép giá lúc đặt; đổi giá sau không ảnh hưởng")
    void chepGia() {
        BienThe bt = bienThe(true, 2_000_000, 1_800_000L);
        DonHang d = new DonHang("HL1", KenhBan.WEBSITE, null, "A", "0912345678", "HN", null);
        d.themMuc(bt, 2);
        bt.capNhat("LL-A13", 100, 2_500_000, null, true);
        MucDonHang m = d.getDanhSachMuc().get(0);
        assertThat(m.getDonGia()).isEqualTo(1_800_000);
        assertThat(m.thanhTien()).isEqualTo(3_600_000);
        assertThat(m.getTenSanPham()).isEqualTo("Another 13");
    }

    @Test
    @DisplayName("DV-21 dòng đơn chép cờ đổi trả từ danh mục (hàng chiết = không đổi trả)")
    void chepCoDoiTra() {
        DonHang d = new DonHang("HL2", KenhBan.WEBSITE, null, "A", "0912345678", "HN", null);
        d.themMuc(bienThe(true, 2_000_000, null), 1);
        d.themMuc(bienThe(false, 300_000, null), 1);
        assertThat(d.getDanhSachMuc().get(0).isDoiTraDuoc()).isTrue();
        assertThat(d.getDanhSachMuc().get(1).isDoiTraDuoc()).isFalse();
    }

    @Test
    @DisplayName("DV-22 chotTien = tạm tính + phí ship − giảm")
    void chotTien() {
        DonHang d = don(PhuongThuc.COD, 600_000, 2, 30_000, 100_000);
        assertThat(d.getTamTinh()).isEqualTo(1_200_000);
        assertThat(d.getTongTien()).isEqualTo(1_130_000);
        assertThat(d.getThanhToan().getSoTien()).isEqualTo(1_130_000);
    }

    @Test
    @DisplayName("DV-23 tiền giảm không vượt tạm tính")
    void giamKhongVuotTamTinh() {
        DonHang d = don(PhuongThuc.COD, 300_000, 1, 30_000, 500_000);
        assertThat(d.getGiamGia()).isEqualTo(300_000);
        assertThat(d.getTongTien()).isEqualTo(30_000);
    }

    @Test
    @DisplayName("DV-24 chuyển trạng thái đúng sơ đồ thì ghi lịch sử; sai thì lỗi 409")
    void doiTrangThai() {
        DonHang d = don(PhuongThuc.COD, 500_000, 1, 30_000, 0);
        assertThatThrownBy(() -> d.doiTrangThai(TrangThaiDon.DANG_GIAO, NV, null))
                .isInstanceOf(NghiepVuException.class)
                .satisfies(e -> assertThat(((NghiepVuException) e).getTrangThai().value()).isEqualTo(409));
        assertThat(d.getTrangThai()).isEqualTo(TrangThaiDon.CHO_XAC_NHAN);
        d.xacNhan(NV, null);
        assertThat(d.getTrangThai()).isEqualTo(TrangThaiDon.DA_XAC_NHAN);
        assertThat(d.getLichSu()).hasSize(2);
    }

    @Test
    @DisplayName("DV-25 khách chỉ tự hủy được khi đơn chờ xác nhận")
    void coTheHuy() {
        DonHang d = don(PhuongThuc.COD, 500_000, 1, 30_000, 0);
        assertThat(d.coTheHuy()).isTrue();
        d.xacNhan(NV, null);
        assertThat(d.coTheHuy()).isFalse();
    }

    @Test
    @DisplayName("DV-26 tạo vận đơn: chỉ khi đóng gói; tiền thu hộ theo cách thanh toán")
    void taoVanDon() {
        DonHang cod = don(PhuongThuc.COD, 500_000, 1, 30_000, 0);
        assertThatThrownBy(() -> cod.taoVanDon("GHTK", "S1", 30_000)).isInstanceOf(NghiepVuException.class);
        cod.xacNhan(NV, null);
        cod.doiTrangThai(TrangThaiDon.DANG_DONG_GOI, NV, null);
        assertThat(cod.taoVanDon("GHTK", "S1", 30_000).getTienThuHo()).isEqualTo(530_000);
        assertThatThrownBy(() -> cod.taoVanDon("GHTK", "S2", 30_000)).isInstanceOf(NghiepVuException.class);

        DonHang ck = don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 30_000, 0);
        ck.getThanhToan().xacNhanChuyenKhoan("FT123");
        ck.xacNhan(NV, null);
        ck.doiTrangThai(TrangThaiDon.DANG_DONG_GOI, NV, null);
        assertThat(ck.taoVanDon("GHTK", "S3", 30_000).getTienThuHo()).isZero();
    }

    @Test
    @DisplayName("DV-27 thoiDiemGiao trống khi chưa giao, có giá trị khi đã giao")
    void thoiDiemGiao() {
        DonHang d = don(PhuongThuc.COD, 500_000, 1, 30_000, 0);
        assertThat(d.thoiDiemGiao()).isNull();
        d.xacNhan(NV, null);
        d.doiTrangThai(TrangThaiDon.DANG_DONG_GOI, NV, null);
        d.doiTrangThai(TrangThaiDon.DANG_GIAO, NV, null);
        assertThat(d.thoiDiemGiao()).isNull();
        d.doiTrangThai(TrangThaiDon.DA_GIAO, NV, null);
        assertThat(d.thoiDiemGiao()).isNotNull();
    }

    @Test
    @DisplayName("DV-28 hạn thanh toán chỉ có ở cách trả trước")
    void hanThanhToan() {
        assertThat(don(PhuongThuc.COD, 500_000, 1, 0, 0).getThanhToan().getHanThanhToan()).isNull();
        assertThat(don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 0, 0).getThanhToan().getHanThanhToan()).isNotNull();
        assertThat(don(PhuongThuc.VNPAY, 500_000, 1, 0, 0).getThanhToan().getHanThanhToan()).isNotNull();
    }

    @Test
    @DisplayName("DV-29 quaHan: trả trước, chưa trả và đã qua hạn")
    void quaHan() {
        LocalDateTime sau1Gio = LocalDateTime.now().plusHours(1);
        ThanhToan ck = don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 0, 0).getThanhToan();
        assertThat(ck.quaHan(LocalDateTime.now())).isFalse();
        assertThat(ck.quaHan(sau1Gio)).isTrue();
        assertThat(don(PhuongThuc.COD, 500_000, 1, 0, 0).getThanhToan().quaHan(sau1Gio)).isFalse();
        ck.xacNhanChuyenKhoan(null);
        assertThat(ck.quaHan(sau1Gio)).isFalse();
    }

    @Test
    @DisplayName("DV-30 xác nhận chuyển khoản chỉ cho đơn chuyển khoản")
    void xacNhanChuyenKhoan() {
        ThanhToan cod = don(PhuongThuc.COD, 500_000, 1, 0, 0).getThanhToan();
        assertThatThrownBy(() -> cod.xacNhanChuyenKhoan("FT1")).isInstanceOf(NghiepVuException.class);
        ThanhToan ck = don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 0, 0).getThanhToan();
        ck.xacNhanChuyenKhoan("  FT2  ");
        assertThat(ck.getTrangThai()).isEqualTo(TrangThaiTT.DA_THANH_TOAN);
        assertThat(ck.getMaGiaoDich()).isEqualTo("FT2");
    }

    @Test
    @DisplayName("DV-31 COD thu hộ: đơn 0 ₫ đi thẳng tới đã đối soát")
    void ghiDaThuHo() {
        ThanhToan thuong = don(PhuongThuc.COD, 500_000, 1, 0, 0).getThanhToan();
        thuong.ghiDaThuHo();
        assertThat(thuong.getTrangThai()).isEqualTo(TrangThaiTT.CHO_THU_HO);
        ThanhToan khong = don(PhuongThuc.COD, 500_000, 1, 0, 500_000).getThanhToan();
        khong.ghiDaThuHo();
        assertThat(khong.getTrangThai()).isEqualTo(TrangThaiTT.DA_DOI_SOAT);
    }

    @Test
    @DisplayName("DV-32 đối soát COD: lệch tiền giữ nguyên, khớp thì đã đối soát")
    void doiSoatCOD() {
        ThanhToan tt = don(PhuongThuc.COD, 500_000, 1, 30_000, 0).getThanhToan();
        tt.ghiDaThuHo();
        assertThat(tt.doiSoatCOD(520_000, "BK1")).isFalse();
        assertThat(tt.getTrangThai()).isEqualTo(TrangThaiTT.CHO_THU_HO);
        assertThat(tt.doiSoatCOD(530_000, " BK1 ")).isTrue();
        assertThat(tt.getTrangThai()).isEqualTo(TrangThaiTT.DA_DOI_SOAT);
        assertThat(tt.getMaGiaoDich()).isEqualTo("BK1");
    }

    @Test
    @DisplayName("DV-33 conHoanDuoc: tiền chưa về thì 0")
    void conHoanDuoc() {
        ThanhToan ck = don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 0, 0).getThanhToan();
        assertThat(ck.conHoanDuoc()).isZero();
        ck.xacNhanChuyenKhoan(null);
        assertThat(ck.conHoanDuoc()).isEqualTo(500_000);
        ThanhToan cod = don(PhuongThuc.COD, 500_000, 1, 0, 0).getThanhToan();
        cod.ghiDaThuHo();
        assertThat(cod.conHoanDuoc()).isZero();
    }

    @Test
    @DisplayName("DV-34 hoàn tiền nhiều lần cộng dồn, không vượt số đã nhận")
    void hoanTien() {
        ThanhToan tt = don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 0, 0).getThanhToan();
        tt.xacNhanChuyenKhoan(null);
        tt.hoanTien(200_000, "Trả 1 chai");
        tt.hoanTien(100_000, "Trả thêm");
        assertThat(tt.getTrangThai()).isEqualTo(TrangThaiTT.HOAN_TIEN);
        assertThat(tt.getSoTienHoan()).isEqualTo(300_000);
        assertThat(tt.conHoanDuoc()).isEqualTo(200_000);
        assertThatThrownBy(() -> tt.hoanTien(200_001, null)).isInstanceOf(NghiepVuException.class);
        assertThatThrownBy(() -> tt.hoanTien(0, null)).isInstanceOf(NghiepVuException.class);
        assertThat(tt.getSoTienHoan()).isEqualTo(300_000);
    }

    @Test
    @DisplayName("DV-35 thanh toán VNPay: sai cách thanh toán / đã trả thì không mở cổng lại")
    void batDauThanhToanOnline() {
        ThanhToan ck = don(PhuongThuc.CHUYEN_KHOAN, 500_000, 1, 0, 0).getThanhToan();
        assertThatThrownBy(() -> ck.batDauThanhToanOnline("REF1")).isInstanceOf(NghiepVuException.class);
        ThanhToan vnp = don(PhuongThuc.VNPAY, 500_000, 1, 0, 0).getThanhToan();
        vnp.batDauThanhToanOnline("REF2");
        assertThat(vnp.getMaThamChieu()).isEqualTo("REF2");
        vnp.xacNhanOnline("REF2", "14000001", null);
        assertThat(vnp.getTrangThai()).isEqualTo(TrangThaiTT.DA_THANH_TOAN);
        assertThatThrownBy(() -> vnp.batDauThanhToanOnline("REF3")).isInstanceOf(NghiepVuException.class);
        assertThat(vnp.getMaThamChieu()).isEqualTo("REF2");
    }
}
