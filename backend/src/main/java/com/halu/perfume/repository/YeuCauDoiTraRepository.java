package com.halu.perfume.repository;

import com.halu.perfume.model.entity.YeuCauDoiTra;
import com.halu.perfume.model.enums.TrangThaiDT;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Lát 9 – yêu cầu đổi trả. Danh sách quản trị dùng JpaSpecificationExecutor + YeuCauDoiTraDieuKien. */
public interface YeuCauDoiTraRepository extends JpaRepository<YeuCauDoiTra, Long>, JpaSpecificationExecutor<YeuCauDoiTra> {

    /** Khóa yêu cầu tới hết giao dịch: hai nhân viên không duyệt / hoàn tất chồng lên nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select y from YeuCauDoiTra y where y.id = :id")
    Optional<YeuCauDoiTra> khoaTheoId(@Param("id") Long id);

    /** Yêu cầu của chính khách (của người khác coi như không có). */
    @Query("select y from YeuCauDoiTra y where y.id = :id and y.donHang.nguoiDung.id = :nguoiDungId")
    Optional<YeuCauDoiTra> cuaKhach(@Param("id") Long id, @Param("nguoiDungId") Long nguoiDungId);

    @EntityGraph(attributePaths = "donHang")
    @Query("select y from YeuCauDoiTra y where y.donHang.nguoiDung.id = :nguoiDungId")
    Page<YeuCauDoiTra> cuaKhach(@Param("nguoiDungId") Long nguoiDungId, Pageable pageable);

    List<YeuCauDoiTra> findByDonHangIdOrderByIdDesc(Long donHangId);

    boolean existsByDonHangIdAndTrangThaiIn(Long donHangId, Collection<TrangThaiDT> trangThai);

    /** Số chai đã yêu cầu trả (yêu cầu chưa bị từ chối) theo từng dòng đơn: mỗi dòng [mucDonHangId, tổng]. */
    @Query("""
            select m.mucDonHang.id, sum(m.soLuong) from MucDoiTra m
            where m.yeuCau.donHang.id = :donHangId
              and m.yeuCau.trangThai <> com.halu.perfume.model.enums.TrangThaiDT.TU_CHOI
            group by m.mucDonHang.id""")
    List<Object[]> daYeuCauTheoMuc(@Param("donHangId") Long donHangId);

    long countByTrangThai(TrangThaiDT trangThai);

    long countByTrangThaiAndNgayKiemTraIsNull(TrangThaiDT trangThai);

    long countByTrangThaiAndNgayKiemTraIsNotNull(TrangThaiDT trangThai);

    /**
     * (Lát 11 nâng cấp 2026-11-26) Chi phí cửa hàng tự chịu – chai hỏng trong hàng khách trả, theo ngày kho kiểm tra trong kỳ [tu, den):
     * một dòng [số chai hỏng, giá trị theo giá bán trên đơn]. Bỏ yêu cầu bị từ chối (hàng trả lại khách).
     */
    @Query("""
            select coalesce(sum(mt.soHong), 0), coalesce(sum(mt.soHong * m.donGia), 0)
            from MucDoiTra mt join mt.mucDonHang m join mt.yeuCau y
            where mt.soHong > 0 and y.trangThai <> com.halu.perfume.model.enums.TrangThaiDT.TU_CHOI
              and y.ngayKiemTra >= :tu and y.ngayKiemTra < :den""")
    List<Object[]> chiPhiHangHong(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /**
     * (Lát 11 nâng cấp 2026-11-26) Phí ship hàng khách trả về cửa hàng (người nhận trả cước), theo ngày kho kiểm tra trong kỳ:
     * một dòng [số kiện có phí, tổng phí, số yêu cầu đã kiểm tra nhưng chưa nhập phí].
     */
    @Query("""
            select coalesce(sum(case when y.phiShipHoanVe > 0 then 1 else 0 end), 0), coalesce(sum(y.phiShipHoanVe), 0),
                   coalesce(sum(case when y.phiShipHoanVe is null then 1 else 0 end), 0)
            from YeuCauDoiTra y
            where y.ngayKiemTra >= :tu and y.ngayKiemTra < :den""")
    List<Object[]> chiPhiShipHoanVe(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
