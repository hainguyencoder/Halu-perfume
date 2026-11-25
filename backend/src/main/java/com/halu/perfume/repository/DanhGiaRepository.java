package com.halu.perfume.repository;

import com.halu.perfume.model.entity.DanhGia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Lát 10 – đánh giá sản phẩm. Danh sách quản trị dùng JpaSpecificationExecutor + DanhGiaDieuKien. */
public interface DanhGiaRepository extends JpaRepository<DanhGia, Long>, JpaSpecificationExecutor<DanhGia> {

    /** Đánh giá ≤ số sao này mà cửa hàng chưa trả lời thì tính là "cần trả lời". */
    int SAO_CAN_TRA_LOI = 3;

    Optional<DanhGia> findByNguoiDungIdAndSanPhamId(Long nguoiDungId, Long sanPhamId);

    /** Đánh giá đang hiện của một sản phẩm (không bị ẩn, tài khoản còn hoạt động); soSao null = mọi mức sao. */
    @EntityGraph(attributePaths = "nguoiDung")
    @Query("""
            select d from DanhGia d
            where d.sanPham.id = :sanPhamId and d.dangHien = true and d.nguoiDung.dangHoatDong = true
              and (:soSao is null or d.soSao = :soSao)""")
    Page<DanhGia> dangHien(@Param("sanPhamId") Long sanPhamId, @Param("soSao") Integer soSao, Pageable pageable);

    /** Số đánh giá đang hiện theo từng mức sao: mỗi dòng [soSao, số lượng]. */
    @Query("""
            select d.soSao, count(d) from DanhGia d
            where d.sanPham.id = :sanPhamId and d.dangHien = true and d.nguoiDung.dangHoatDong = true
            group by d.soSao""")
    List<Object[]> demTheoSao(@Param("sanPhamId") Long sanPhamId);

    /** Số đánh giá của sản phẩm bị cửa hàng ẩn do vi phạm (tài khoản còn hoạt động) – báo công khai cho minh bạch. */
    @Query("""
            select count(d) from DanhGia d
            where d.sanPham.id = :sanPhamId and d.dangHien = false and d.nguoiDung.dangHoatDong = true""")
    long demDaAn(@Param("sanPhamId") Long sanPhamId);

    /** Đếm cho thẻ ở trang quản trị. */
    long countByDangHienTrue();

    long countByDangHienFalse();

    long countByDangHienTrueAndTraLoiIsNullAndSoSaoLessThanEqual(int soSao);

    /** Đánh giá đang hiện của một người (lát 11: khóa / mở khóa tài khoản thì trừ / cộng lại điểm sản phẩm). */
    List<DanhGia> findByNguoiDungIdAndDangHienTrue(Long nguoiDungId);

    /** Dòng "chờ duyệt" còn sót từ bản kiểm duyệt trước (chưa từng được xử lý). */
    List<DanhGia> findByDangHienFalseAndNgayXuLyIsNull();

    /** Lát 11: số đánh giá một khách đã viết (trang chi tiết người dùng). */
    long countByNguoiDungId(Long nguoiDungId);
}
