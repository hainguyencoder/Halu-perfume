package com.halu.perfume.repository;

import com.halu.perfume.model.entity.BaiViet;
import com.halu.perfume.model.enums.LoaiBaiViet;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Lát 10 – bài viết, trang chính sách, hỏi đáp. Danh sách công khai (lọc, tìm) dùng Specification ở NoiDungService. */
public interface BaiVietRepository extends JpaRepository<BaiViet, Long>, JpaSpecificationExecutor<BaiViet> {

    Optional<BaiViet> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    /** Bài cùng loại đang hiện, đăng trước bài (ngayDang, id): phần tử đầu = bài ngay trước (UI-4). */
    @Query("""
            select b from BaiViet b
            where b.hienThi = true and b.loai = :loai
              and (b.ngayDang < :ngayDang or (b.ngayDang = :ngayDang and b.id < :id))
            order by b.ngayDang desc, b.id desc""")
    List<BaiViet> dangTruoc(@Param("loai") LoaiBaiViet loai, @Param("ngayDang") LocalDateTime ngayDang,
                            @Param("id") Long id, Pageable pageable);

    /** Bài cùng loại đang hiện, đăng sau bài (ngayDang, id): phần tử đầu = bài ngay sau (UI-4). */
    @Query("""
            select b from BaiViet b
            where b.hienThi = true and b.loai = :loai
              and (b.ngayDang > :ngayDang or (b.ngayDang = :ngayDang and b.id > :id))
            order by b.ngayDang asc, b.id asc""")
    List<BaiViet> dangSau(@Param("loai") LoaiBaiViet loai, @Param("ngayDang") LocalDateTime ngayDang,
                          @Param("id") Long id, Pageable pageable);

    List<BaiViet> findByHienThiTrueAndLoaiInOrderByLoaiAscTieuDeAsc(Collection<LoaiBaiViet> loai);

    List<BaiViet> findByHienThiTrueAndLoaiOrderByNgayDangAscIdAsc(LoaiBaiViet loai);
}
