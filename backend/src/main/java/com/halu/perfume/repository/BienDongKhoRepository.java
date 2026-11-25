package com.halu.perfume.repository;

import com.halu.perfume.model.entity.BienDongKho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

/** Lịch sử kho (R9); lọc bằng BienDongKhoDieuKien. */
public interface BienDongKhoRepository extends JpaRepository<BienDongKho, Long>, JpaSpecificationExecutor<BienDongKho> {

    /** Biến thể đã có lịch sử kho thì không được xóa (lịch sử giữ lại để tra soát). */
    boolean existsByBienTheId(Long bienTheId);

    /** (Lát 13) Mã phiếu chiết đã dùng chưa. */
    boolean existsByMaPhieu(String maPhieu);

    /** Các dòng của một phiếu nhập (R27), theo thứ tự đã nhập. */
    List<BienDongKho> findByPhieuNhapIdOrderByIdAsc(Long phieuNhapId);
}
