package com.halu.perfume.model.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

/** Kiểm thử đơn vị DV-36 … DV-38: quy tắc chuyển trạng thái và các cờ của enum. */
class TrangThaiTest {

    @Test
    @DisplayName("DV-36 sơ đồ trạng thái đơn hàng")
    void soDoDonHang() {
        assertThat(TrangThaiDon.CHO_XAC_NHAN.chuyenDuocSang()).containsExactlyInAnyOrder(TrangThaiDon.DA_XAC_NHAN, TrangThaiDon.DA_HUY);
        assertThat(TrangThaiDon.DANG_GIAO.chuyenDuocSang()).containsExactlyInAnyOrder(TrangThaiDon.DA_GIAO, TrangThaiDon.DA_HUY);
        assertThat(TrangThaiDon.DA_GIAO.chuyenDuocSang()).containsExactly(TrangThaiDon.HOAN_TAT);
        assertThat(TrangThaiDon.DA_GIAO.chuyenDuocSang(TrangThaiDon.DA_HUY)).isFalse();
        assertThat(TrangThaiDon.HOAN_TAT.chuyenDuocSang()).isEmpty();
        assertThat(TrangThaiDon.DA_HUY.chuyenDuocSang()).isEmpty();
        assertThat(TrangThaiDon.CHO_XAC_NHAN.chuyenDuocSang(TrangThaiDon.DANG_GIAO)).isFalse();
    }

    @Test
    @DisplayName("DV-37 dangGiuHang đúng 3 trạng thái trước khi bàn giao")
    void dangGiuHang() {
        EnumSet<TrangThaiDon> giu = EnumSet.noneOf(TrangThaiDon.class);
        for (TrangThaiDon t : TrangThaiDon.values()) {
            if (t.dangGiuHang()) {
                giu.add(t);
            }
        }
        assertThat(giu).containsExactlyInAnyOrder(TrangThaiDon.CHO_XAC_NHAN, TrangThaiDon.DA_XAC_NHAN, TrangThaiDon.DANG_DONG_GOI);
    }

    @Test
    @DisplayName("DV-38 trạng thái thanh toán và cách thanh toán")
    void thanhToan() {
        assertThat(TrangThaiTT.CHUA_THANH_TOAN.chuyenDuocSang()).doesNotContain(TrangThaiTT.HOAN_TIEN, TrangThaiTT.DA_DOI_SOAT);
        assertThat(TrangThaiTT.CHO_THU_HO.chuyenDuocSang()).containsExactly(TrangThaiTT.DA_DOI_SOAT);
        assertThat(TrangThaiTT.HOAN_TIEN.chuyenDuocSang()).isEmpty();
        assertThat(TrangThaiTT.DA_THANH_TOAN.daNhanTien()).isTrue();
        assertThat(TrangThaiTT.DA_DOI_SOAT.daNhanTien()).isTrue();
        assertThat(TrangThaiTT.CHO_THU_HO.daNhanTien()).isFalse();
        assertThat(PhuongThuc.COD.traTruoc()).isFalse();
        assertThat(PhuongThuc.CHUYEN_KHOAN.traTruoc()).isTrue();
        assertThat(PhuongThuc.CHUYEN_KHOAN.online()).isFalse();
        assertThat(PhuongThuc.VNPAY.online()).isTrue();
        assertThat(PhuongThuc.values()).containsExactly(PhuongThuc.COD, PhuongThuc.CHUYEN_KHOAN, PhuongThuc.VNPAY);
    }
}
