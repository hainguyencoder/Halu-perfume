package com.halu.perfume.repository;

import com.halu.perfume.model.entity.ThuongHieu;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ThuongHieuRepository extends JpaRepository<ThuongHieu, Long> {

    List<ThuongHieu> findAllByOrderByTenAsc();

    /** Trang quản trị lọc theo quốc gia (không phân biệt hoa thường, dấu nhờ collation của MySQL). */
    Page<ThuongHieu> findByQuocGia(String quocGia, Pageable pageable);

    /** Các quốc gia đã nhập, cho bộ lọc. */
    @Query("select distinct t.quocGia from ThuongHieu t where t.quocGia is not null order by t.quocGia")
    List<String> danhSachQuocGia();

    boolean existsByTenAndIdNot(String ten, Long id);
}
