package com.halu.perfume.service;

import com.halu.perfume.model.entity.SanPham;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Kiểm thử đơn vị DV-39 … DV-46: các hàm tiện ích và điểm đánh giá. */
class TienIchTest {

    @Test
    @DisplayName("DV-39 slug bỏ dấu tiếng Việt, đ → d")
    void slugTiengViet() {
        assertThat(TaoSlug.tu("Nước hoa Đẹp 100ml", 120)).isEqualTo("nuoc-hoa-dep-100ml");
    }

    @Test
    @DisplayName("DV-40 slug với ký tự đặc biệt và cắt độ dài không để gạch ở cuối")
    void slugDacBiet() {
        assertThat(TaoSlug.tu("  --Chanel N°5!! ", 120)).isEqualTo("chanel-n-5");
        assertThat(TaoSlug.tu("Dior Sauvage EDP", 11)).isEqualTo("dior-sauvag");
        assertThat(TaoSlug.tu("Dior Sauvage EDP", 5)).isEqualTo("dior");
        assertThat(TaoSlug.tu(null, 10)).isEmpty();
    }

    @Test
    @DisplayName("DV-41 slug trùng thì thêm số -2, -3…")
    void slugKhongTrung() {
        Set<String> daCo = Set.of("dior-sauvage", "dior-sauvage-2");
        assertThat(TaoSlug.khongTrung("dior-sauvage", daCo::contains)).isEqualTo("dior-sauvage-3");
        assertThat(TaoSlug.khongTrung("chanel", daCo::contains)).isEqualTo("chanel");
    }

    @Test
    @DisplayName("DV-42 chuẩn hóa tên: gộp khoảng trắng (kể cả dấu cách không ngắt)")
    void chuanHoaTen() {
        assertThat(ChuanHoaChu.ten("  Maison    Thu ")).isEqualTo("Maison Thu");
        assertThat(ChuanHoaChu.tenHoacNull("   ")).isNull();
        assertThat(ChuanHoaChu.ten(null)).isNull();
    }

    @Test
    @DisplayName("DV-43 chuẩn hóa email và mã giảm giá")
    void chuanHoaEmailVaMa() {
        assertThat(TaiKhoanService.chuanHoaEmail("  An@Gmail.COM ")).isEqualTo("an@gmail.com");
        assertThat(MaGiamGiaService.chuanHoa("  sale10 ")).isEqualTo("SALE10");
        assertThat(MaGiamGiaService.chuanHoa(null)).isEmpty();
    }

    @Test
    @DisplayName("DV-44 định dạng tiền Việt Nam")
    void dinhDangTien() {
        assertThat(DinhDangTien.tu(1_250_000)).isEqualTo("1.250.000 ₫");
        assertThat(DinhDangTien.tu(0)).isEqualTo("0 ₫");
    }

    @Test
    @DisplayName("DV-45 số ống chiết gợi ý chừa hao hụt")
    void soOngGoiY() {
        assertThat(KhoService.soOngGoiY(100, 10)).isEqualTo(9);
        assertThat(KhoService.soOngGoiY(100, 20)).isEqualTo(4);
        assertThat(KhoService.soOngGoiY(10, 10)).isEqualTo(1);
    }

    @Test
    @DisplayName("DV-46 điểm đánh giá trung bình làm tròn 1 chữ số")
    void diemDanhGia() {
        SanPham sp = new SanPham("Bleu", "bleu", null, null, null, null, true, null, null);
        assertThat(sp.diemTrungBinh()).isNull();
        sp.themDiem(5);
        sp.themDiem(4);
        sp.themDiem(4);
        assertThat(sp.diemTrungBinh()).isEqualTo(4.3);
        sp.boDiem(5);
        assertThat(sp.diemTrungBinh()).isEqualTo(4.0);
        assertThat(sp.getSoDanhGia()).isEqualTo(2);
    }
}
