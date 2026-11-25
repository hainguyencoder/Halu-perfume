package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.LyDoAnDanhGia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Đánh giá sản phẩm (UC07, S11). R18: của 1 khách; R19: về 1 sản phẩm. Mỗi khách 1 đánh giá cho mỗi sản phẩm
 * (gửi lại = sửa). Chỉ khách đã mua và đã nhận hàng mới viết được (kiểm ở DanhGiaService).
 * <p>
 * Kiểm duyệt sau: đánh giá <b>hiện ngay</b> khi gửi. Chủ cửa hàng chỉ ẩn khi vi phạm quy định nội dung và phải chọn
 * {@link LyDoAnDanhGia}; khách thấy lý do. Khách sửa đánh giá đang bị ẩn thì đánh giá hiện lại (chủ cửa hàng có thể ẩn tiếp).
 * Cửa hàng trả lời công khai bằng traLoi (hiện dưới tên "HALU Perfume").
 * <p>
 * dangHien dùng lại cột da_duyet của bản lát 10 cũ (khi còn duyệt trước). Dòng cũ "chờ duyệt"
 * (da_duyet = false, ngayXuLy = null) được hiện lại một lần lúc khởi động (DanhGiaService.hienDanhGiaChoDuyetCu).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_danh_gia_nguoi_san_pham",
        columnNames = {"nguoi_dung_id", "san_pham_id"}))
public class DanhGia {

    public static final int DO_DAI_TOI_DA = 1000;

    public enum TinhTrang {
        DANG_HIEN,
        DA_AN
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private NguoiDung nguoiDung;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "san_pham_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SanPham sanPham;

    /** 1–5 sao. */
    @Column(nullable = false)
    private int soSao;

    @Column(nullable = false, length = DO_DAI_TOI_DA)
    private String noiDung;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    /** Lần khách sửa gần nhất (null = chưa sửa). */
    private LocalDateTime ngaySua;

    /** Đang hiện công khai (false = bị chủ cửa hàng ẩn). */
    @Column(name = "da_duyet", nullable = false)
    private boolean dangHien = true;

    /** Lý do ẩn (chỉ có khi đang ẩn; null ở dòng bị ẩn trước khi có quy định lý do). */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private LyDoAnDanhGia lyDoAn;

    /** Lần ẩn / hiện lại gần nhất của chủ cửa hàng (null = chưa xử lý lần nào). */
    private LocalDateTime ngayXuLy;

    /** "Họ tên (email)" người ẩn / hiện lại – chỉ hiện ở trang quản trị. */
    @Column(length = 200)
    private String nguoiXuLy;

    /** Cửa hàng trả lời công khai (null = chưa trả lời). */
    @Column(length = DO_DAI_TOI_DA)
    private String traLoi;

    private LocalDateTime ngayTraLoi;

    /** "Họ tên (email)" người trả lời – chỉ hiện ở trang quản trị, khách thấy "HALU Perfume". */
    @Column(length = 200)
    private String nguoiTraLoi;

    public DanhGia(NguoiDung nguoiDung, SanPham sanPham, int soSao, String noiDung) {
        this.nguoiDung = nguoiDung;
        this.sanPham = sanPham;
        this.soSao = soSao;
        this.noiDung = noiDung;
        this.ngayTao = LocalDateTime.now();
        this.dangHien = true;
    }

    /** Khách sửa: vẫn hiện; đang bị ẩn thì hiện lại (khách đã sửa phần vi phạm). */
    public void sua(int soSao, String noiDung) {
        this.soSao = soSao;
        this.noiDung = noiDung;
        this.ngaySua = LocalDateTime.now();
        this.dangHien = true;
        this.lyDoAn = null;
    }

    /** Ẩn khỏi trang sản phẩm vì vi phạm quy định nội dung – bắt buộc có lý do. */
    public void an(LyDoAnDanhGia lyDo, String nguoi) {
        this.dangHien = false;
        this.lyDoAn = lyDo;
        ghiXuLy(nguoi);
    }

    /** Chủ cửa hàng hiện lại đánh giá đã ẩn (ẩn nhầm). */
    public void hienLai(String nguoi) {
        this.dangHien = true;
        this.lyDoAn = null;
        ghiXuLy(nguoi);
    }

    /** Dòng "chờ duyệt" của bản cũ: hiện lên, không ghi người xử lý. */
    public void hienKhiChuyenDoi() {
        this.dangHien = true;
    }

    public void traLoi(String noiDung, String nguoi) {
        this.traLoi = noiDung;
        this.ngayTraLoi = LocalDateTime.now();
        this.nguoiTraLoi = nguoi;
    }

    public void xoaTraLoi() {
        this.traLoi = null;
        this.ngayTraLoi = null;
        this.nguoiTraLoi = null;
    }

    private void ghiXuLy(String nguoi) {
        this.ngayXuLy = LocalDateTime.now();
        this.nguoiXuLy = nguoi;
    }

    public TinhTrang tinhTrang() {
        return dangHien ? TinhTrang.DANG_HIEN : TinhTrang.DA_AN;
    }

    /** Có được tính vào điểm trung bình của sản phẩm: đang hiện và tài khoản còn hoạt động (R18). */
    public boolean duocTinhDiem() {
        return dangHien && nguoiDung.isDangHoatDong();
    }
}
