package com.halu.perfume.repository;

import com.halu.perfume.model.entity.DanhMuc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DanhMucRepository extends JpaRepository<DanhMuc, Long> {

    List<DanhMuc> findAllByOrderByThuTuAscTenAsc();

    boolean existsBySlugAndIdNot(String slug, Long id);

    boolean existsByTenAndIdNot(String ten, Long id);
}
