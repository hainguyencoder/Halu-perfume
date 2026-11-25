package com.halu.perfume.repository;

import com.halu.perfume.model.entity.YeuThich;
import com.halu.perfume.model.entity.YeuThichId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface YeuThichRepository extends JpaRepository<YeuThich, YeuThichId> {

    /** Danh sách yêu thích, mới thích trước; nạp sẵn sản phẩm, thương hiệu, danh mục. */
    @EntityGraph(attributePaths = {"sanPham", "sanPham.thuongHieu", "sanPham.danhMuc"})
    List<YeuThich> findByNguoiDungIdOrderByNgayThemDesc(Long nguoiDungId);

    /** Id các sản phẩm khách đã thích (để tô trái tim ở danh sách sản phẩm). */
    @Query("select y.sanPham.id from YeuThich y where y.nguoiDung.id = :nguoiDungId")
    List<Long> idSanPhamDaThich(@Param("nguoiDungId") Long nguoiDungId);
}
