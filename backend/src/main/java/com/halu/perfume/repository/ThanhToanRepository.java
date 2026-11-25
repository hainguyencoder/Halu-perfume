package com.halu.perfume.repository;

import com.halu.perfume.model.entity.ThanhToan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Lát 11 – số liệu tiền cho báo cáo (UC16, S15). Doanh thu chỉ tính tiền đã về thật: DA_THANH_TOAN, DA_DOI_SOAT
 * và HOAN_TIEN (đơn đã nhận tiền rồi mới hoàn), theo lúc nhận tiền của khách (thoiGianTT); tiền hoàn trừ theo
 * đúng lúc hoàn từng lần (đơn hủy: thoiGianHoan; đổi trả: ngày hoàn tất của từng yêu cầu).
 */
public interface ThanhToanRepository extends JpaRepository<ThanhToan, Long> {

    /** Mỗi dòng [thoiGianTT, soTien, KenhBan, PhuongThuc] của tiền nhận trong kỳ [tu, den) (bỏ đơn 0 ₫). */
    @Query("""
            select t.thoiGianTT, t.soTien, d.kenh, t.phuongThuc from ThanhToan t join t.donHang d
            where t.trangThai in (com.halu.perfume.model.enums.TrangThaiTT.DA_THANH_TOAN,
                                  com.halu.perfume.model.enums.TrangThaiTT.DA_DOI_SOAT,
                                  com.halu.perfume.model.enums.TrangThaiTT.HOAN_TIEN)
              and t.soTien > 0 and t.thoiGianTT >= :tu and t.thoiGianTT < :den""")
    List<Object[]> tienNhan(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /**
     * Tiền hoàn của đơn hủy (và mọi khoản hoàn không đi qua yêu cầu đổi trả): mỗi dòng [thoiGianHoan, số tiền, KenhBan, PhuongThuc].
     * Số tiền = soTienHoan cộng dồn − phần đã hoàn qua các yêu cầu đổi trả (phần đó lấy ở {@link #tienHoanDoiTra}).
     * Đơn hủy chỉ hoàn một lần nên thoiGianHoan là đúng ngày hoàn.
     */
    @Query("""
            select t.thoiGianHoan, t.soTienHoan - coalesce((select sum(y.soTienHoan) from YeuCauDoiTra y
                       where y.donHang = d and y.trangThai = com.halu.perfume.model.enums.TrangThaiDT.HOAN_TAT), 0),
                   d.kenh, t.phuongThuc
            from ThanhToan t join t.donHang d
            where t.soTienHoan > 0 and t.thoiGianHoan >= :tu and t.thoiGianHoan < :den
              and t.soTienHoan > coalesce((select sum(y2.soTienHoan) from YeuCauDoiTra y2
                       where y2.donHang = d and y2.trangThai = com.halu.perfume.model.enums.TrangThaiDT.HOAN_TAT), 0)""")
    List<Object[]> tienHoanKhac(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /**
     * Tiền hoàn qua yêu cầu đổi trả (hình thức hoàn tiền, đã hoàn tất): mỗi yêu cầu một dòng
     * [ngayHoanTat, soTienHoan, KenhBan, PhuongThuc] – một đơn trả nhiều lần thì mỗi lần tính vào đúng ngày của nó.
     */
    @Query("""
            select y.ngayHoanTat, y.soTienHoan, d.kenh, t.phuongThuc
            from YeuCauDoiTra y join y.donHang d join d.thanhToan t
            where y.trangThai = com.halu.perfume.model.enums.TrangThaiDT.HOAN_TAT and y.soTienHoan > 0
              and y.ngayHoanTat >= :tu and y.ngayHoanTat < :den""")
    List<Object[]> tienHoanDoiTra(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /** COD shipper / quầy đã thu nhưng chưa đối soát (tiền chưa về, chưa tính doanh thu): một dòng [số đơn, tổng tiền]. */
    @Query("""
            select count(t), coalesce(sum(t.soTien), 0) from ThanhToan t
            where t.trangThai = com.halu.perfume.model.enums.TrangThaiTT.CHO_THU_HO""")
    List<Object[]> tongChoThuHo();
}
