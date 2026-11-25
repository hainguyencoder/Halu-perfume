package com.halu.perfume.repository;

import com.halu.perfume.model.entity.BienThe;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Danh sách tồn kho dùng JpaSpecificationExecutor + BienTheDieuKien. */
public interface BienTheRepository extends JpaRepository<BienThe, Long>, JpaSpecificationExecutor<BienThe> {

    Optional<BienThe> findBySku(String sku);

    /** (Lát 13) Các cỡ chiết gắn với một chai nguồn (R26), cỡ nhỏ trước. */
    List<BienThe> findByBienTheNguonIdOrderByDungTichMlAscIdAsc(Long bienTheNguonId);

    /** (Lát 13) Biến thể chiết trỏ tới các chai sắp bị xóa: bỏ liên kết trước khi xóa. */
    List<BienThe> findByBienTheNguonIdIn(Collection<Long> bienTheNguonIds);

    /** (Lát 13) Biến thể đang là chai nguồn của hàng chiết thuộc sản phẩm khác. */
    boolean existsByBienTheNguonIdAndSanPhamIdNot(Long bienTheNguonId, Long sanPhamId);

    /** (Lát 13) Mọi chai nguồn đang có hàng chiết gắn vào, để chọn khi lập phiếu chiết. */
    @Query("select distinct n from BienThe b join b.bienTheNguon n join fetch n.sanPham order by n.id")
    List<BienThe> chaiNguon();

    /**
     * Đọc biến thể và khóa dòng tới hết giao dịch (SELECT … FOR UPDATE): hai người cùng nhập kho / giữ hàng
     * cho một biến thể thì người sau phải chờ, không ai ghi đè số tồn của ai.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BienThe b where b.id = :id")
    Optional<BienThe> khoaDeCapNhatKho(@Param("id") Long id);

    /** Lát 11 – báo cáo tồn kho: một dòng [tổng chai trong kho, chai đang giữ cho đơn, giá trị tồn theo giá niêm yết]. */
    @Query("select coalesce(sum(b.tonThuc), 0), coalesce(sum(b.dangGiu), 0), coalesce(sum(b.tonThuc * b.gia), 0) from BienThe b")
    List<Object[]> tongTonKho();
}
