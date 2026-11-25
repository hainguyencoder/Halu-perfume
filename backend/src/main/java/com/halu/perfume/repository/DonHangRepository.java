package com.halu.perfume.repository;

import com.halu.perfume.model.entity.DonHang;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Danh sách đơn ở trang quản trị dùng JpaSpecificationExecutor + DonHangDieuKien. */
public interface DonHangRepository extends JpaRepository<DonHang, Long>, JpaSpecificationExecutor<DonHang> {

    boolean existsByMaDon(String maDon);

    Optional<DonHang> findByMaDonAndNguoiDungId(String maDon, Long nguoiDungId);

    /** Mã giảm giá đã gắn với đơn nào (kể cả đơn đã hủy) thì không xóa được. */
    boolean existsByMaGiamGiaId(Long maGiamGiaId);

    /** Đơn chờ xác nhận, trả trước nhưng chưa nhận tiền và đã quá hạn thanh toán. */
    @Query("""
            select d.id from DonHang d join d.thanhToan t
            where d.trangThai = com.halu.perfume.model.enums.TrangThaiDon.CHO_XAC_NHAN
              and t.trangThai = com.halu.perfume.model.enums.TrangThaiTT.CHUA_THANH_TOAN
              and t.hanThanhToan < :luc
            order by d.id""")
    List<Long> timIdQuaHanThanhToan(@Param("luc") LocalDateTime luc);

    /** Khóa đơn tới hết giao dịch: tác vụ tự hủy và nhân viên xác nhận / đối soát không chạy chồng lên nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DonHang d where d.id = :id")
    Optional<DonHang> khoaTheoId(@Param("id") Long id);

    /** Lát 12: IPN của cổng thanh toán tìm đơn theo mã (không gắn người dùng) và khóa tới hết giao dịch. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DonHang d where d.maDon = :maDon")
    Optional<DonHang> khoaTheoMaDon(@Param("maDon") String maDon);

    /**
     * Lát 9 – khóa đơn của khách theo mã ngay câu đọc đầu tiên của giao dịch, để các câu đọc sau (yêu cầu đổi trả đã có)
     * thấy dữ liệu mới nhất: hai lần bấm "Gửi yêu cầu" cùng lúc không tạo được hai yêu cầu.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DonHang d where d.maDon = :maDon and d.nguoiDung.id = :nguoiDungId")
    Optional<DonHang> khoaTheoMaDonCuaKhach(@Param("maDon") String maDon, @Param("nguoiDungId") Long nguoiDungId);

    /** Số đơn theo từng trạng thái (các thẻ trên trang xử lý đơn): mỗi dòng [TrangThaiDon, Long]. */
    @Query("select d.trangThai, count(d) from DonHang d group by d.trangThai")
    List<Object[]> demTheoTrangThai();

    /** Lát 7 – số đơn của một khách theo từng trạng thái (các thẻ ở "Đơn hàng của tôi"). */
    @Query("select d.trangThai, count(d) from DonHang d where d.nguoiDung.id = :nguoiDungId group by d.trangThai")
    List<Object[]> demCuaKhach(@Param("nguoiDungId") Long nguoiDungId);

    /** Lát 7 – chuyển khoản chờ đối soát: một dòng [số đơn, tổng tiền]. */
    @Query("""
            select count(d), coalesce(sum(t.soTien), 0) from DonHang d join d.thanhToan t
            where t.phuongThuc = com.halu.perfume.model.enums.PhuongThuc.CHUYEN_KHOAN
              and t.trangThai = com.halu.perfume.model.enums.TrangThaiTT.CHUA_THANH_TOAN
              and d.trangThai = com.halu.perfume.model.enums.TrangThaiDon.CHO_XAC_NHAN""")
    List<Object[]> tongChuyenKhoanCho();

    /**
     * Lát 7 – COD chờ đối soát theo đơn vị vận chuyển (null = tiền mặt tại quầy): [donVi, số đơn, tổng tiền].
     * Gồm đơn đã thu (CHO_THU_HO) và (2026-11-20) đơn COD còn đang giao (tiền về thì đối soát luôn).
     */
    @Query("""
            select v.donVi, count(d), coalesce(sum(t.soTien), 0) from DonHang d join d.thanhToan t left join d.vanDon v
            where t.phuongThuc = com.halu.perfume.model.enums.PhuongThuc.COD
              and (t.trangThai = com.halu.perfume.model.enums.TrangThaiTT.CHO_THU_HO
                   or (t.trangThai = com.halu.perfume.model.enums.TrangThaiTT.CHUA_THANH_TOAN
                       and d.trangThai = com.halu.perfume.model.enums.TrangThaiDon.DANG_GIAO
                       and v.trangThai = com.halu.perfume.model.enums.TrangThaiVD.DANG_GIAO))
            group by v.donVi order by v.donVi""")
    List<Object[]> tongCodChoTheoDonVi();

    /**
     * Lát 9 – đơn đã giao trước mốc (hết hạn đổi trả) và không còn yêu cầu đổi trả đang xử lý:
     * tác vụ định kỳ chuyển sang HOAN_TAT.
     */
    @Query("""
            select distinct d.id from DonHang d join d.lichSu l
            where d.trangThai = com.halu.perfume.model.enums.TrangThaiDon.DA_GIAO
              and l.denTrangThai = com.halu.perfume.model.enums.TrangThaiDon.DA_GIAO
              and l.thoiGian < :moc
              and not exists (select y.id from YeuCauDoiTra y where y.donHang = d
                  and y.trangThai in (com.halu.perfume.model.enums.TrangThaiDT.CHO_DUYET,
                                      com.halu.perfume.model.enums.TrangThaiDT.DA_DUYET))
            order by d.id""")
    List<Long> timIdHetHanDoiTra(@Param("moc") LocalDateTime moc);

    /** Đơn đang giao (vận đơn chưa hoàn về), bàn giao shipper trước mốc mà khách chưa bấm "Đã nhận được hàng". */
    @Query("""
            select distinct d.id from DonHang d join d.lichSu l
            where d.trangThai = com.halu.perfume.model.enums.TrangThaiDon.DANG_GIAO
              and d.vanDon.trangThai = com.halu.perfume.model.enums.TrangThaiVD.DANG_GIAO
              and l.denTrangThai = com.halu.perfume.model.enums.TrangThaiDon.DANG_GIAO
              and l.thoiGian < :moc
            order by d.id""")
    List<Long> timIdChoTuXacNhanNhan(@Param("moc") LocalDateTime moc);

    // ----- Lát 11: người dùng, báo cáo -----

    /** Số đơn của từng tài khoản trong danh sách (trang Người dùng): mỗi dòng [nguoiDungId, Long]. */
    @Query("select d.nguoiDung.id, count(d) from DonHang d where d.nguoiDung.id in :ids group by d.nguoiDung.id")
    List<Object[]> demTheoNguoiDung(@Param("ids") Collection<Long> ids);

    /** Một dòng [tổng số đơn, số đơn hủy, số đơn đã nhận (DA_GIAO / HOAN_TAT), số đơn đang xử lý, lần đặt gần nhất]. */
    @Query("""
            select count(d),
                   coalesce(sum(case when d.trangThai = com.halu.perfume.model.enums.TrangThaiDon.DA_HUY then 1 else 0 end), 0),
                   coalesce(sum(case when d.trangThai in (com.halu.perfume.model.enums.TrangThaiDon.DA_GIAO,
                                                          com.halu.perfume.model.enums.TrangThaiDon.HOAN_TAT) then 1 else 0 end), 0),
                   coalesce(sum(case when d.trangThai in (com.halu.perfume.model.enums.TrangThaiDon.CHO_XAC_NHAN,
                                                          com.halu.perfume.model.enums.TrangThaiDon.DA_XAC_NHAN,
                                                          com.halu.perfume.model.enums.TrangThaiDon.DANG_DONG_GOI,
                                                          com.halu.perfume.model.enums.TrangThaiDon.DANG_GIAO) then 1 else 0 end), 0),
                   max(d.ngayDat)
            from DonHang d where d.nguoiDung.id = :nguoiDungId""")
    List<Object[]> thongKeCuaKhach(@Param("nguoiDungId") Long nguoiDungId);

    /** Tiền khách đã thật sự trả cho cửa hàng (đã nhận − đã hoàn), cùng cách tính với doanh thu. */
    @Query("""
            select coalesce(sum(t.soTien - t.soTienHoan), 0) from DonHang d join d.thanhToan t
            where d.nguoiDung.id = :nguoiDungId
              and t.trangThai in (com.halu.perfume.model.enums.TrangThaiTT.DA_THANH_TOAN,
                                  com.halu.perfume.model.enums.TrangThaiTT.DA_DOI_SOAT,
                                  com.halu.perfume.model.enums.TrangThaiTT.HOAN_TIEN)""")
    long tongDaTraCuaKhach(@Param("nguoiDungId") Long nguoiDungId);

    List<DonHang> findTop5ByNguoiDungIdOrderByNgayDatDescIdDesc(Long nguoiDungId);

    /** Báo cáo: đơn đặt trong kỳ [tu, den) theo trạng thái hiện tại: mỗi dòng [TrangThaiDon, Long]. */
    @Query("select d.trangThai, count(d) from DonHang d where d.ngayDat >= :tu and d.ngayDat < :den group by d.trangThai")
    List<Object[]> demTrongKy(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /** Báo cáo: đơn đặt trong kỳ, chưa hủy, theo kênh bán: mỗi dòng [KenhBan, Long]. */
    @Query("""
            select d.kenh, count(d) from DonHang d
            where d.ngayDat >= :tu and d.ngayDat < :den and d.trangThai <> com.halu.perfume.model.enums.TrangThaiDon.DA_HUY
            group by d.kenh""")
    List<Object[]> demTheoKenhTrongKy(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /** Báo cáo: số tài khoản khách khác nhau có đơn chưa hủy đặt trong kỳ (khách lẻ không tính). */
    @Query("""
            select count(distinct d.nguoiDung.id) from DonHang d
            where d.ngayDat >= :tu and d.ngayDat < :den and d.trangThai <> com.halu.perfume.model.enums.TrangThaiDon.DA_HUY""")
    long demKhachMuaTrongKy(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
