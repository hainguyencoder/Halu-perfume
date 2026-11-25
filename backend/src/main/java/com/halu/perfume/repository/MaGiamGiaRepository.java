package com.halu.perfume.repository;

import com.halu.perfume.model.entity.MaGiamGia;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MaGiamGiaRepository extends JpaRepository<MaGiamGia, Long> {

    Optional<MaGiamGia> findByMa(String ma);

    boolean existsByMaAndIdNot(String ma, Long id);

    Page<MaGiamGia> findByMaContaining(String tuKhoa, Pageable pageable);

    /** (Lát 5 nâng cấp) Mã công khai đang trong hạn và còn lượt – để gợi ý lúc mua. */
    @Query("""
            select m from MaGiamGia m
            where m.congKhai = true and m.ngayBatDau <= :homNay and m.ngayHetHan >= :homNay and m.daDung < m.soLuot""")
    List<MaGiamGia> congKhaiDangApDung(@Param("homNay") LocalDate homNay);

    /** Mã công khai còn dùng được về sau (chưa hết hạn, còn lượt) – để chọn gắn lên banner. */
    @Query("""
            select m from MaGiamGia m
            where m.congKhai = true and m.ngayHetHan >= :homNay and m.daDung < m.soLuot order by m.ma""")
    List<MaGiamGia> congKhaiConDung(@Param("homNay") LocalDate homNay);

    /** Khóa dòng mã tới hết giao dịch: hai khách cùng dùng lượt cuối thì chỉ một người được. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MaGiamGia m where m.ma = :ma")
    Optional<MaGiamGia> khoaTheoMa(@Param("ma") String ma);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MaGiamGia m where m.id = :id")
    Optional<MaGiamGia> khoaTheoId(@Param("id") Long id);
}
