package com.halu.perfume.repository;

import com.halu.perfume.model.entity.PhieuNhap;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Phiếu nhập kho (S19c); lọc danh sách bằng PhieuNhapDieuKien. */
public interface PhieuNhapRepository extends JpaRepository<PhieuNhap, Long>, JpaSpecificationExecutor<PhieuNhap> {

    boolean existsByMaPhieu(String maPhieu);

    Optional<PhieuNhap> findByMaPhieu(String maPhieu);

    /** Chứng từ này của NCC đã nhập chưa (so sánh theo collation của MySQL: không phân biệt hoa thường). */
    Optional<PhieuNhap> findFirstByNhaCungCapAndSoChungTu(String nhaCungCap, String soChungTu);

    /** Tên NCC đã dùng, gần đây nhất trước, để gợi ý khi gõ. */
    @Query("select p.nhaCungCap from PhieuNhap p group by p.nhaCungCap order by max(p.thoiGian) desc")
    List<String> tenNhaCungCap(Pageable pageable);
}
