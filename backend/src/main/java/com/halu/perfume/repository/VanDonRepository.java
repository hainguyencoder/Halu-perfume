package com.halu.perfume.repository;

import com.halu.perfume.model.entity.VanDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VanDonRepository extends JpaRepository<VanDon, Long> {

    Optional<VanDon> findByMaVanDon(String maVanDon);

    /**
     * (Lát 11 nâng cấp 2026-11-26) Phí ship cửa hàng tự chịu vì đơn được miễn phí giao hàng (khách trả 0 ₫ ship, ví dụ đơn từ 1 triệu):
     * vận đơn tạo trong kỳ [tu, den) của đơn có DonHang.phiShip = 0; bỏ đơn đổi hàng (không phải chính sách miễn phí ship).
     * Tính cả đơn giao thất bại / hủy sau khi giao cho shipper (cửa hàng vẫn trả tiền vận chuyển). Một dòng [số đơn, tổng phí].
     */
    @Query("""
            select count(v), coalesce(sum(v.phiShip), 0) from VanDon v join v.donHang d
            where d.phiShip = 0 and v.ngayTao >= :tu and v.ngayTao < :den
              and not exists (select 1 from YeuCauDoiTra y where y.donDoi = d)""")
    List<Object[]> chiPhiShipMienPhi(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
