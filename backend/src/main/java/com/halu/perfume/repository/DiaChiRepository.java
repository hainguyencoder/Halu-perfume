package com.halu.perfume.repository;

import com.halu.perfume.model.entity.DiaChi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiaChiRepository extends JpaRepository<DiaChi, Long> {

    /** Sổ địa chỉ: mặc định đứng đầu, còn lại theo thứ tự thêm. */
    List<DiaChi> findByNguoiDungIdOrderByMacDinhDescIdAsc(Long nguoiDungId);

    Optional<DiaChi> findByIdAndNguoiDungId(Long id, Long nguoiDungId);

    long countByNguoiDungId(Long nguoiDungId);
}
