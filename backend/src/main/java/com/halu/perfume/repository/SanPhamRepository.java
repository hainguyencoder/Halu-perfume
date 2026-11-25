package com.halu.perfume.repository;

import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.enums.GioiTinh;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Tìm kiếm, lọc sản phẩm dùng JpaSpecificationExecutor + SanPhamDieuKien. */
public interface SanPhamRepository extends JpaRepository<SanPham, Long>, JpaSpecificationExecutor<SanPham> {

    Optional<SanPham> findBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    long countByDanhMucId(Long danhMucId);

    long countByThuongHieuId(Long thuongHieuId);

    /** [danhMucId, số sản phẩm] */
    @Query("select s.danhMuc.id, count(s) from SanPham s group by s.danhMuc.id")
    List<Object[]> demTheoDanhMuc();

    /** [thuongHieuId, số sản phẩm] */
    @Query("select s.thuongHieu.id, count(s) from SanPham s group by s.thuongHieu.id")
    List<Object[]> demTheoThuongHieu();

    /** Các nhóm hương đang có trên trang bán (cho bộ lọc). */
    @Query("select distinct s.nhomHuong from SanPham s where s.dangBan = true and s.nhomHuong is not null order by s.nhomHuong")
    List<String> nhomHuongDangBan();

    /**
     * (UI-3 nâng cấp 2026-11-25) Danh mục mùi hương tự gom: mỗi tên mùi hương chính đã nhập + số sản phẩm dùng nó,
     * hay dùng nhất lên đầu. Gộp theo collation của MySQL (không phân biệt hoa thường) nên "Cam chanh" và "cam chanh" là một.
     */
    @Query("select m.ten, count(distinct s.id) from SanPham s join s.muiHuongChinh m group by m.ten order by count(distinct s.id) desc, m.ten")
    List<Object[]> demMuiHuongChinh();

    /** (Lát 10) Khóa dòng sản phẩm để cộng / trừ điểm đánh giá (dùng cùng EntityManager.refresh để đọc số mới nhất). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SanPham s where s.id = :id")
    Optional<SanPham> khoaTheoId(@Param("id") Long id);

    /** (Lát 10) Ứng viên cho gợi ý mùi hương: đang bán, đúng giới tính (S4). */
    @Query("select s from SanPham s join fetch s.thuongHieu join fetch s.danhMuc where s.dangBan = true and s.gioiTinh in :gioiTinh")
    List<SanPham> dangBanTheoGioiTinh(@Param("gioiTinh") Collection<GioiTinh> gioiTinh);
}
