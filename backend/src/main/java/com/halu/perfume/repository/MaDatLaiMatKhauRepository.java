package com.halu.perfume.repository;

import com.halu.perfume.model.entity.MaDatLaiMatKhau;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface MaDatLaiMatKhauRepository extends JpaRepository<MaDatLaiMatKhau, Long> {

    Optional<MaDatLaiMatKhau> findByMaBam(String maBam);

    /** Khóa mã khi đặt mật khẩu: hai lần bấm cùng lúc không dùng được một mã hai lần. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MaDatLaiMatKhau m where m.maBam = :maBam")
    Optional<MaDatLaiMatKhau> khoaTheoMaBam(@Param("maBam") String maBam);

    /** Có mã nào tạo sau mốc này không (chống gửi email liên tục). */
    boolean existsByNguoiDungIdAndNgayTaoAfter(Long nguoiDungId, LocalDateTime moc);

    /** Bỏ mọi mã chưa dùng của một người (khi tạo mã mới / đã đặt lại xong). */
    @Modifying
    @Query("delete from MaDatLaiMatKhau m where m.nguoiDung.id = :nguoiDungId and m.daDungLuc is null")
    int xoaMaChuaDung(@Param("nguoiDungId") Long nguoiDungId);

    /** Dọn mã đã hết hạn hoặc đã dùng từ trước mốc. */
    @Modifying
    @Query("delete from MaDatLaiMatKhau m where m.hetHan < :moc")
    int xoaHetHanTruoc(@Param("moc") LocalDateTime moc);
}
