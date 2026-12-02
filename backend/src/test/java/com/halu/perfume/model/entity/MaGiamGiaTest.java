package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.LoaiGiam;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Kiểm thử đơn vị DV-14 … DV-19: mã giảm giá. */
class MaGiamGiaTest {

    private static final LocalDate TU = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEN = LocalDate.of(2026, 12, 31);

    private static MaGiamGia phanTram(long phanTram, long toiDa, long toiThieu) {
        return new MaGiamGia("SALE", LoaiGiam.PHAN_TRAM, phanTram, toiDa, toiThieu, TU, DEN, 100);
    }

    @Test
    @DisplayName("DV-14 giảm % chưa chạm mức tối đa")
    void phanTramChuaChamTran() {
        assertThat(phanTram(10, 50_000, 0).tinhGiam(300_000)).isEqualTo(30_000);
    }

    @Test
    @DisplayName("DV-15 giảm % bị chặn bởi mức tối đa")
    void phanTramChamTran() {
        assertThat(phanTram(10, 50_000, 0).tinhGiam(800_000)).isEqualTo(50_000);
    }

    @Test
    @DisplayName("DV-16 đơn tối thiểu (biên) và tiền giảm không vượt tạm tính")
    void donToiThieu() {
        MaGiamGia ma = new MaGiamGia("GIAM50K", LoaiGiam.SO_TIEN, 50_000, 999_999, 500_000, TU, DEN, 10);
        assertThat(ma.tinhGiam(499_999)).isZero();
        assertThat(ma.tinhGiam(500_000)).isEqualTo(50_000);
        assertThat(ma.getGiamToiDa()).isZero(); // mã giảm tiền thì không có "giảm tối đa"
        MaGiamGia lon = new MaGiamGia("GIAM1TR", LoaiGiam.SO_TIEN, 1_000_000, 0, 0, TU, DEN, 10);
        assertThat(lon.tinhGiam(300_000)).isEqualTo(300_000);
        assertThat(lon.tinhGiam(0)).isZero();
    }

    @Test
    @DisplayName("DV-17 hết lượt thì không dùng được; hủy đơn trả lại lượt")
    void luotDung() {
        MaGiamGia ma = new MaGiamGia("BA", LoaiGiam.SO_TIEN, 10_000, 0, 0, TU, DEN, 3);
        ReflectionTestUtils.setField(ma, "daDung", 3);
        assertThat(ma.hetLuot()).isTrue();
        assertThatThrownBy(ma::tangLuotDung).isInstanceOf(IllegalStateException.class)
                .hasMessage("Mã giảm giá đã hết lượt");
        assertThat(ma.getDaDung()).isEqualTo(3);
        ma.giamLuotDung();
        assertThat(ma.hetLuot()).isFalse();
        ma.tangLuotDung();
        assertThat(ma.getDaDung()).isEqualTo(3);
    }

    @Test
    @DisplayName("DV-18 conHieuLuc theo ngày (ngày đầu và ngày cuối vẫn dùng được)")
    void conHieuLucTheoNgay() {
        MaGiamGia ma = phanTram(10, 0, 0);
        assertThat(ma.conHieuLuc(LocalDate.of(2026, 11, 30))).isFalse();
        assertThat(ma.conHieuLuc(TU)).isTrue();
        assertThat(ma.conHieuLuc(LocalDate.of(2026, 12, 15))).isTrue();
        assertThat(ma.conHieuLuc(DEN)).isTrue();
        assertThat(ma.conHieuLuc(LocalDate.of(2027, 1, 1))).isFalse();
    }

    @Test
    @DisplayName("DV-19 lyDoHetHieuLuc báo đúng lý do")
    void lyDoHetHieuLuc() {
        MaGiamGia ma = new MaGiamGia("X", LoaiGiam.SO_TIEN, 10_000, 0, 0, TU, DEN, 1);
        assertThat(ma.lyDoHetHieuLuc(LocalDate.of(2026, 11, 30))).isEqualTo("chưa tới ngày áp dụng");
        assertThat(ma.lyDoHetHieuLuc(LocalDate.of(2026, 12, 10))).isNull();
        assertThat(ma.lyDoHetHieuLuc(LocalDate.of(2027, 1, 1))).isEqualTo("đã hết hạn");
        ma.tangLuotDung();
        assertThat(ma.lyDoHetHieuLuc(LocalDate.of(2026, 12, 10))).isEqualTo("đã hết lượt");
    }
}
