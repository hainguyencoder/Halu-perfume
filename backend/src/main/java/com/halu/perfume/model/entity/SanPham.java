package com.halu.perfume.model.entity;

import com.halu.perfume.model.enums.GioiTinh;
import com.halu.perfume.model.enums.NongDo;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Sản phẩm nước hoa. Có ít nhất 1 biến thể (R5) và 0..* ảnh (R6), thuộc 1 danh mục (R7) và 1 thương hiệu (R8).
 * Lát 10: tongSoSao / soDanhGia / diemDanhGia lưu sẵn điểm đánh giá (R19); @DynamicUpdate để form sửa sản phẩm
 * không ghi đè điểm vừa được cập nhật ở giao dịch khác.
 */
@Entity
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SanPham {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String ten;

    /** Đường dẫn thân thiện trên web, ví dụ chanel-no-5. */
    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String moTa;

    /** (UI-3 nâng cấp 2026-11-24) Slogan: một câu ngắn hiện dưới tên sản phẩm, nhập riêng (không cắt từ mô tả); có thể trống. */
    @Column(length = 200)
    private String khauHieu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NongDo nongDo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private GioiTinh gioiTinh;

    /** Ví dụ: Hoa cỏ, Gỗ, Cam chanh, Phương Đông. */
    @Column(length = 100)
    private String nhomHuong;

    /** (UI-3) Tháp hương: hương đầu / giữa / cuối, chữ tự do (ví dụ "Cam bergamot, Tiêu hồng"); có thể để trống. */
    @Column(length = 200)
    private String huongDau;

    @Column(length = 200)
    private String huongGiua;

    @Column(length = 200)
    private String huongCuoi;

    /** (UI-3 nâng cấp 2026-11-24) Hồ sơ mùi hương kiểu Fragrantica; null = chưa nhập. */
    @Embedded
    private HoSoMuiHuong hoSoMuiHuong;

    /** (UI-3 nâng cấp 2026-11-24) Mùi hương chính (accord), theo thứ tự quản trị nhập, tối đa 12. */
    @ElementCollection
    @CollectionTable(name = "san_pham_mui_huong_chinh", joinColumns = @JoinColumn(name = "san_pham_id"))
    @OrderColumn(name = "thu_tu")
    private List<MuiHuongChinh> muiHuongChinh = new ArrayList<>();

    @Column(nullable = false)
    private boolean dangBan = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    /** (Lát 10) Tổng số sao và số đánh giá đang được tính (đã duyệt, tài khoản còn hoạt động) – chỉ DanhGiaService đổi. */
    @ColumnDefault("0")
    @Column(nullable = false)
    private long tongSoSao;

    @ColumnDefault("0")
    @Column(nullable = false)
    private int soDanhGia;

    /** Điểm trung bình làm tròn 1 chữ số, lưu sẵn để sắp xếp / gợi ý theo đánh giá. */
    @ColumnDefault("0")
    @Column(nullable = false)
    private double diemDanhGia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    private DanhMuc danhMuc;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    private ThuongHieu thuongHieu;

    @OneToMany(mappedBy = "sanPham", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dungTichMl ASC, id ASC")
    private List<BienThe> danhSachBienThe = new ArrayList<>();

    @OneToMany(mappedBy = "sanPham", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTu ASC, id ASC")
    private List<HinhAnh> danhSachHinhAnh = new ArrayList<>();

    public SanPham(String ten, String slug, String moTa, NongDo nongDo, GioiTinh gioiTinh, String nhomHuong,
                   boolean dangBan, DanhMuc danhMuc, ThuongHieu thuongHieu) {
        capNhatThongTin(ten, slug, moTa, nongDo, gioiTinh, nhomHuong, dangBan, danhMuc, thuongHieu);
    }

    @PrePersist
    void truocKhiLuu() {
        if (ngayTao == null) {
            ngayTao = LocalDateTime.now();
        }
    }

    public void capNhatThongTin(String ten, String slug, String moTa, NongDo nongDo, GioiTinh gioiTinh,
                                String nhomHuong, boolean dangBan, DanhMuc danhMuc, ThuongHieu thuongHieu) {
        this.ten = ten;
        this.slug = slug;
        this.moTa = moTa;
        this.nongDo = nongDo;
        this.gioiTinh = gioiTinh;
        this.nhomHuong = nhomHuong;
        this.dangBan = dangBan;
        this.danhMuc = danhMuc;
        this.thuongHieu = thuongHieu;
    }

    /** (UI-3 nâng cấp) Ghi slogan; null = không có. */
    public void datKhauHieu(String khauHieu) {
        this.khauHieu = khauHieu;
    }

    /** (UI-3) Ghi tháp hương; null = chưa nhập tầng đó. */
    public void datThapHuong(String huongDau, String huongGiua, String huongCuoi) {
        this.huongDau = huongDau;
        this.huongGiua = huongGiua;
        this.huongCuoi = huongCuoi;
    }

    /** (UI-3 nâng cấp) Ghi hồ sơ mùi hương và danh sách mùi hương chính (thay toàn bộ danh sách cũ). */
    public void datHoSoMuiHuong(HoSoMuiHuong hoSo, List<MuiHuongChinh> dsMuiChinh) {
        this.hoSoMuiHuong = (hoSo == null || hoSo.laTrong()) ? null : hoSo;
        this.muiHuongChinh.clear();
        this.muiHuongChinh.addAll(dsMuiChinh);
    }

    /** Ẩn khỏi trang bán; dữ liệu vẫn giữ cho đơn cũ và báo cáo. */
    public void an() {
        this.dangBan = false;
    }

    public void hien() {
        this.dangBan = true;
    }

    /** Đổi danh mục (khi xóa danh mục cũ). */
    public void chuyenDanhMuc(DanhMuc danhMuc) {
        this.danhMuc = danhMuc;
    }

    // ----- Biến thể -----

    public void themBienThe(BienThe bienThe) {
        bienThe.ganSanPham(this);
        danhSachBienThe.add(bienThe);
    }

    public void xoaBienThe(BienThe bienThe) {
        danhSachBienThe.remove(bienThe);
    }

    /** Biến thể đang bán có giá hiện tại thấp nhất (để hiện "từ … đ" ở danh sách). */
    public Optional<BienThe> bienTheReNhat() {
        return danhSachBienThe.stream()
                .filter(BienThe::isDangBan)
                .min(Comparator.comparingLong(BienThe::giaHienTai));
    }

    /** Giá thấp nhất trong các biến thể đang bán; null nếu không còn biến thể nào đang bán. */
    public Long giaThapNhat() {
        return bienTheReNhat().map(BienThe::giaHienTai).orElse(null);
    }

    /** Còn ít nhất 1 biến thể đang bán và còn hàng. */
    public boolean conHang() {
        return danhSachBienThe.stream().anyMatch(BienThe::conHang);
    }

    public boolean coBienTheDangBan() {
        return danhSachBienThe.stream().anyMatch(BienThe::isDangBan);
    }

    /** Có biến thể còn tồn kho: không được xóa sản phẩm, chỉ được ẩn. */
    public boolean coTonKho() {
        return danhSachBienThe.stream().anyMatch(BienThe::coTonKho);
    }

    // ----- Đánh giá (lát 10) -----

    /** Điểm trung bình các đánh giá đang hiện; null = chưa có đánh giá. */
    public Double diemTrungBinh() {
        return soDanhGia == 0 ? null : diemDanhGia;
    }

    /** Một đánh giá bắt đầu được tính (vừa duyệt / tài khoản mở khóa). Gọi khi đã khóa dòng sản phẩm. */
    public void themDiem(int soSao) {
        tongSoSao += soSao;
        soDanhGia++;
        tinhDiem();
    }

    /** Một đánh giá thôi được tính (bị ẩn, khách sửa / xóa, tài khoản bị khóa). */
    public void boDiem(int soSao) {
        tongSoSao = Math.max(0, tongSoSao - soSao);
        soDanhGia = Math.max(0, soDanhGia - 1);
        tinhDiem();
    }

    private void tinhDiem() {
        diemDanhGia = soDanhGia == 0 ? 0 : Math.round(tongSoSao * 10.0 / soDanhGia) / 10.0;
    }

    // ----- Ảnh -----

    /**
     * Thay toàn bộ ảnh theo danh sách link (giữ đúng thứ tự, ảnh đầu tiên là ảnh chính).
     * Ảnh có link trùng ảnh cũ được giữ nguyên; ảnh cũ không còn trong danh sách bị xóa (R6).
     * Trả về link các ảnh bị bỏ (để xóa file nếu là ảnh kiểu cũ trong /uploads).
     */
    public List<String> datDanhSachAnh(List<String> links) {
        Map<String, HinhAnh> cu = new HashMap<>();
        danhSachHinhAnh.forEach(a -> cu.putIfAbsent(a.getUrl(), a));
        List<HinhAnh> moi = new ArrayList<>();
        for (int i = 0; i < links.size(); i++) {
            HinhAnh a = cu.remove(links.get(i));
            if (a == null) {
                a = new HinhAnh(links.get(i), i + 1);
                a.ganSanPham(this);
            }
            a.datThuTu(i + 1);
            a.datLaAnhChinh(i == 0);
            moi.add(a);
        }
        List<String> boDi = danhSachHinhAnh.stream().filter(a -> !moi.contains(a)).map(HinhAnh::getUrl).toList();
        danhSachHinhAnh.clear();
        danhSachHinhAnh.addAll(moi);
        return boDi;
    }

    public Optional<HinhAnh> anhChinh() {
        return danhSachHinhAnh.stream().filter(HinhAnh::isLaAnhChinh).findFirst()
                .or(() -> danhSachHinhAnh.stream().findFirst());
    }
}
