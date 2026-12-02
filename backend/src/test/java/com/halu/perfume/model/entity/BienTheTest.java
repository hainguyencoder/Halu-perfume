package com.halu.perfume.model.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Kiểm thử đơn vị DV-01 … DV-13: tồn kho của một biến thể (tồn thực, đang giữ, còn bán được). */
class BienTheTest {

    /** Biến thể 100 ml giá 2.000.000 có tonThuc / dangGiu cho trước. */
    private static BienThe bienThe(int tonThuc, int dangGiu) {
        BienThe bt = new BienThe("SKU-100", 100, 2_000_000, null, true);
        ReflectionTestUtils.setField(bt, "tonThuc", tonThuc);
        ReflectionTestUtils.setField(bt, "dangGiu", dangGiu);
        return bt;
    }

    @Test
    @DisplayName("DV-01 conLai = tồn thực − đang giữ")
    void conLai() {
        assertThat(bienThe(10, 3).conLai()).isEqualTo(7);
    }

    @Test
    @DisplayName("DV-02 conLai không âm khi đang giữ nhiều hơn tồn")
    void conLaiKhongAm() {
        assertThat(bienThe(2, 5).conLai()).isZero();
    }

    @Test
    @DisplayName("DV-03 giuHang đúng bằng số còn bán được")
    void giuHangDuSo() {
        BienThe bt = bienThe(10, 3);
        assertThat(bt.giuHang(7)).isTrue();
        assertThat(bt.getDangGiu()).isEqualTo(10);
        assertThat(bt.conLai()).isZero();
    }

    @Test
    @DisplayName("DV-04 giuHang vượt số còn bán được thì không đổi gì")
    void giuHangVuot() {
        BienThe bt = bienThe(10, 3);
        assertThat(bt.giuHang(8)).isFalse();
        assertThat(bt.getDangGiu()).isEqualTo(3);
    }

    @Test
    @DisplayName("DV-05 số lượng 0 hoặc âm bị từ chối")
    void soLuongKhongDuong() {
        BienThe bt = bienThe(10, 0);
        assertThatThrownBy(() -> bt.giuHang(0)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Số lượng phải lớn hơn 0");
        assertThatThrownBy(() -> bt.nhapKho(-2)).isInstanceOf(IllegalArgumentException.class);
        assertThat(bt.getTonThuc()).isEqualTo(10);
        assertThat(bt.getDangGiu()).isZero();
    }

    @Test
    @DisplayName("DV-06 nhaHang nhiều hơn số đang giữ bị từ chối")
    void nhaHangVuot() {
        BienThe bt = bienThe(10, 2);
        assertThatThrownBy(() -> bt.nhaHang(3)).isInstanceOf(IllegalStateException.class)
                .hasMessage("Nhả nhiều hơn số đang giữ");
        assertThat(bt.getDangGiu()).isEqualTo(2);
    }

    @Test
    @DisplayName("DV-07 xuatKho (bàn giao shipper) trừ cả tồn thực và đang giữ")
    void xuatKho() {
        BienThe bt = bienThe(10, 4);
        bt.xuatKho(4);
        assertThat(bt.getTonThuc()).isEqualTo(6);
        assertThat(bt.getDangGiu()).isZero();
        assertThat(bt.conLai()).isEqualTo(6);
    }

    @Test
    @DisplayName("DV-08 xuatKho nhiều hơn số đang giữ bị từ chối")
    void xuatKhoVuot() {
        BienThe bt = bienThe(10, 2);
        assertThatThrownBy(() -> bt.xuatKho(3)).isInstanceOf(IllegalStateException.class);
        assertThat(bt.getTonThuc()).isEqualTo(10);
    }

    @Test
    @DisplayName("DV-09 ghiHong không được lấn vào hàng đã giữ cho đơn")
    void ghiHongVuot() {
        BienThe bt = bienThe(5, 4);
        assertThatThrownBy(() -> bt.ghiHong(2)).isInstanceOf(IllegalStateException.class)
                .hasMessage("Số hỏng vượt số chai không bị giữ cho đơn");
        assertThat(bt.getTonThuc()).isEqualTo(5);
        bt.ghiHong(1);
        assertThat(bt.getTonThuc()).isEqualTo(4);
    }

    @Test
    @DisplayName("DV-10 xuatChiet trừ chai nguồn, không lấn hàng đang giữ")
    void xuatChiet() {
        BienThe bt = bienThe(3, 2);
        assertThatThrownBy(() -> bt.xuatChiet(2)).isInstanceOf(IllegalStateException.class);
        bt.xuatChiet(1);
        assertThat(bt.getTonThuc()).isEqualTo(2);
        assertThat(bt.getDangGiu()).isEqualTo(2);
    }

    @Test
    @DisplayName("DV-11 dieuChinh (kiểm kê) trả chênh lệch, không cho nhỏ hơn số đang giữ")
    void dieuChinh() {
        BienThe bt = bienThe(10, 3);
        assertThat(bt.dieuChinh(12)).isEqualTo(2);
        assertThat(bt.dieuChinh(9)).isEqualTo(-3);
        assertThat(bt.getTonThuc()).isEqualTo(9);
        assertThatThrownBy(() -> bt.dieuChinh(2)).isInstanceOf(IllegalStateException.class);
        assertThat(bt.getTonThuc()).isEqualTo(9);
    }

    @Test
    @DisplayName("DV-12 giaHienTai chỉ dùng giá khuyến mãi khi hợp lệ")
    void giaHienTai() {
        assertThat(new BienThe("A", 50, 2_000_000, 1_500_000L, true).giaHienTai()).isEqualTo(1_500_000);
        assertThat(new BienThe("B", 50, 2_000_000, null, true).giaHienTai()).isEqualTo(2_000_000);
        assertThat(new BienThe("C", 50, 2_000_000, 0L, true).giaHienTai()).isEqualTo(2_000_000);
        assertThat(new BienThe("D", 50, 2_000_000, 2_500_000L, true).giaHienTai()).isEqualTo(2_000_000);
    }

    @Test
    @DisplayName("DV-13 conHang / coTonKho / laHangChiet")
    void conHangCoTonKho() {
        BienThe ngungBan = new BienThe("E", 100, 1_000_000, null, false);
        ReflectionTestUtils.setField(ngungBan, "tonThuc", 5);
        assertThat(ngungBan.conHang()).isFalse();

        BienThe daGiuHet = bienThe(2, 2);
        assertThat(daGiuHet.conHang()).isFalse();
        assertThat(daGiuHet.coTonKho()).isTrue();
        assertThat(bienThe(0, 0).coTonKho()).isFalse();

        BienThe chiet = new BienThe("CHIET-10", 10, 300_000, null, true);
        assertThat(chiet.laHangChiet()).isFalse();
        chiet.datNguon(bienThe(5, 0));
        assertThat(chiet.laHangChiet()).isTrue();
    }
}
