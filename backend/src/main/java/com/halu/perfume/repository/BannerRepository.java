package com.halu.perfume.repository;

import com.halu.perfume.model.entity.Banner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Lát 10 – banner trang chủ. */
public interface BannerRepository extends JpaRepository<Banner, Long> {

    List<Banner> findAllByOrderByThuTuAscIdAsc();

    List<Banner> findByHienThiTrueOrderByThuTuAscIdAsc();

    /** (Lát 10 nâng cấp) Banner đang quảng cáo một mã – bỏ gắn khi mã bị xóa. */
    List<Banner> findByMaGiamGiaId(Long maGiamGiaId);
}
