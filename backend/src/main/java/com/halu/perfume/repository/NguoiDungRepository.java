package com.halu.perfume.repository;

import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.enums.VaiTro;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Lát 11: danh sách ở trang quản trị dùng JpaSpecificationExecutor + NguoiDungDieuKien. */
public interface NguoiDungRepository extends JpaRepository<NguoiDung, Long>, JpaSpecificationExecutor<NguoiDung> {

    Optional<NguoiDung> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByVaiTro(VaiTro vaiTro);

    /**
     * Nhân viên tìm tài khoản khách khi tạo đơn tại quầy: theo email, số điện thoại hoặc họ tên.
     * mau đã thêm % và thoát ký tự đặc biệt bằng '!' (xem XuLyDonService.timKhach).
     */
    @Query("""
            select n from NguoiDung n
            where n.dangHoatDong = true
              and (n.email like :mau escape '!' or n.soDienThoai like :mau escape '!' or n.hoTen like :mau escape '!')
            order by n.hoTen, n.id""")
    List<NguoiDung> timKhach(@Param("mau") String mau, Pageable trang);

    /** Lát 11 – khóa tài khoản tới hết giao dịch khi chủ cửa hàng khóa / mở khóa, đổi vai trò. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NguoiDung n where n.id = :id")
    Optional<NguoiDung> khoaTheoId(@Param("id") Long id);

    /** Lát 11 – số tài khoản theo vai trò: mỗi dòng [VaiTro, Long]. */
    @Query("select n.vaiTro, count(n) from NguoiDung n group by n.vaiTro")
    List<Object[]> demTheoVaiTro();

    long countByDangHoatDongFalse();

    /** Lát 11 – báo cáo: khách đăng ký mới trong kỳ [tu, den). */
    @Query("""
            select count(n) from NguoiDung n
            where n.vaiTro = com.halu.perfume.model.enums.VaiTro.KHACH_HANG and n.ngayTao >= :tu and n.ngayTao < :den""")
    long demKhachMoi(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
