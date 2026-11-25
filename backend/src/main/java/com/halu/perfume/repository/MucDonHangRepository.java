package com.halu.perfume.repository;

import com.halu.perfume.model.entity.MucDonHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MucDonHangRepository extends JpaRepository<MucDonHang, Long> {

    /** Biến thể đã nằm trong đơn nào chưa (R12: có đơn thì chỉ được ẩn, không được xóa). */
    boolean existsByBienTheId(Long bienTheId);

    /**
     * (Lát 10, S11) Khách đã mua và đã nhận sản phẩm này chưa: có đơn của khách chứa một biến thể của sản phẩm,
     * đơn đã giao (DA_GIAO) hoặc đã hoàn tất (HOAN_TAT).
     */
    @Query("""
            select count(m) > 0 from MucDonHang m
            where m.donHang.nguoiDung.id = :nguoiDungId and m.bienThe.sanPham.id = :sanPhamId
              and m.donHang.trangThai in (com.halu.perfume.model.enums.TrangThaiDon.DA_GIAO,
                                          com.halu.perfume.model.enums.TrangThaiDon.HOAN_TAT)""")
    boolean daNhanSanPham(@Param("nguoiDungId") Long nguoiDungId, @Param("sanPhamId") Long sanPhamId);

    /**
     * Lát 11 – báo cáo sản phẩm bán chạy: hàng của đơn đặt trong kỳ [tu, den) đã tới tay khách (DA_GIAO / HOAN_TAT),
     * mỗi dòng đơn một dòng [sanPhamId, số chai, đơn giá, tạm tính của đơn, tiền mã giảm giá của đơn].
     * Tiền giảm chỉ lấy khi đơn có mã giảm giá (đơn đổi hàng cũng ghi giamGia nhưng đó là giá trị hàng trả được trừ,
     * không phải khuyến mãi). Service chia tiền giảm cho từng dòng theo tỉ lệ giá trị để ra doanh số thực tế.
     */
    @Query("""
            select m.bienThe.sanPham.id, m.soLuong, m.donGia, m.donHang.tamTinh,
                   case when m.donHang.maGiamGia is null then 0L else m.donHang.giamGia end
            from MucDonHang m
            where m.donHang.ngayDat >= :tu and m.donHang.ngayDat < :den
              and m.donHang.trangThai in (com.halu.perfume.model.enums.TrangThaiDon.DA_GIAO,
                                          com.halu.perfume.model.enums.TrangThaiDon.HOAN_TAT)""")
    List<Object[]> banTheoSanPham(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);

    /** Lát 11 – chai khách đã trả lại (yêu cầu đổi trả HOAN_TAT) của cùng các đơn trên, cùng dạng dòng như {@link #banTheoSanPham}. */
    @Query("""
            select m.bienThe.sanPham.id, mt.soLuong, m.donGia, m.donHang.tamTinh,
                   case when m.donHang.maGiamGia is null then 0L else m.donHang.giamGia end
            from MucDoiTra mt join mt.mucDonHang m
            where mt.yeuCau.trangThai = com.halu.perfume.model.enums.TrangThaiDT.HOAN_TAT
              and m.donHang.ngayDat >= :tu and m.donHang.ngayDat < :den
              and m.donHang.trangThai in (com.halu.perfume.model.enums.TrangThaiDon.DA_GIAO,
                                          com.halu.perfume.model.enums.TrangThaiDon.HOAN_TAT)""")
    List<Object[]> traTheoSanPham(@Param("tu") LocalDateTime tu, @Param("den") LocalDateTime den);
}
