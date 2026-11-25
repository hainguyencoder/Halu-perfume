package com.halu.perfume.controller;

import com.halu.perfume.dto.request.PhieuChietRequest;
import com.halu.perfume.dto.request.PhieuKhoRequest;
import com.halu.perfume.dto.request.PhieuNhapRequest;
import com.halu.perfume.dto.response.BienDongKhoResponse;
import com.halu.perfume.dto.response.ChietHangResponse;
import com.halu.perfume.dto.response.PhieuChietResponse;
import com.halu.perfume.dto.response.PhieuKhoResponse;
import com.halu.perfume.dto.response.PhieuNhapResponse;
import com.halu.perfume.dto.response.PhieuNhapTomTatResponse;
import com.halu.perfume.dto.response.TonKhoResponse;
import com.halu.perfume.dto.response.TongQuanKhoResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.model.enums.LoaiBienDong;
import com.halu.perfume.repository.BienTheDieuKien;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.KhoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** NV kho (và chủ cửa hàng) quản lý tồn kho (UC21, sơ đồ S19, hoạt động 2.5). */
@RestController
@RequestMapping("/api/quan-tri/kho")
@PreAuthorize("hasRole('NV_KHO')")
@RequiredArgsConstructor
public class QuanTriKhoController {

    private final KhoService khoService;

    /** Danh sách tồn theo biến thể; tinhTrang = DANG_BAN / SAP_HET / HET_HANG / NGUNG_BAN. */
    @GetMapping
    public TrangResponse<TonKhoResponse> danhSach(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) BienTheDieuKien.TinhTrang tinhTrang,
            @RequestParam(required = false) BienTheDieuKien.SapXep sapXep,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return khoService.danhSach(tuKhoa, tinhTrang, sapXep, trang, kichThuoc);
    }

    @GetMapping("/bien-the/{bienTheId}")
    public TonKhoResponse mot(@PathVariable Long bienTheId) {
        return khoService.mot(bienTheId);
    }

    /** Số biến thể sắp hết / hết hàng để cảnh báo ở trang tổng quan. */
    @GetMapping("/tong-quan")
    public TongQuanKhoResponse tongQuan() {
        return khoService.tongQuan();
    }

    @GetMapping("/lich-su")
    public TrangResponse<BienDongKhoResponse> lichSu(
            @RequestParam(required = false) Long bienTheId,
            @RequestParam(required = false) LoaiBienDong loai,
            @RequestParam(required = false) String maPhieu,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return khoService.lichSu(bienTheId, loai, maPhieu, tuNgay, denNgay, trang, kichThuoc);
    }

    /** (S19c) Danh sách phiếu nhập; tuKhoa tìm theo mã phiếu, nhà cung cấp, số chứng từ. */
    @GetMapping("/phieu-nhap")
    public TrangResponse<PhieuNhapTomTatResponse> danhSachPhieuNhap(
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return khoService.danhSachPhieuNhap(tuKhoa, tuNgay, denNgay, trang, kichThuoc);
    }

    /** (S19c) Chi tiết một phiếu nhập (xem, in). */
    @GetMapping("/phieu-nhap/{maPhieu}")
    public PhieuNhapResponse phieuNhap(@PathVariable String maPhieu) {
        return khoService.phieuNhap(maPhieu);
    }

    /** (S19c) Lập phiếu nhập nhiều dòng theo chứng từ nhà cung cấp. */
    @PostMapping("/phieu-nhap")
    @ResponseStatus(HttpStatus.CREATED)
    public PhieuNhapResponse lapPhieuNhap(Authentication auth, @Valid @RequestBody PhieuNhapRequest req) {
        return khoService.lapPhieuNhap(req, NguoiDungHienTai.id(auth));
    }

    /** (S19c) Tên nhà cung cấp đã dùng, để gợi ý khi gõ. */
    @GetMapping("/nha-cung-cap")
    public List<String> tenNhaCungCap() {
        return khoService.tenNhaCungCap();
    }

    /** (Lát 13) Các chai nguồn đang có hàng chiết gắn vào. */
    @GetMapping("/chai-nguon")
    public List<TonKhoResponse> chaiNguon() {
        return khoService.chaiNguon();
    }

    /** (Lát 13) Chai nguồn + các cỡ chiết + số ống gợi ý. */
    @GetMapping("/chiet/{bienTheNguonId}")
    public ChietHangResponse chiet(@PathVariable Long bienTheNguonId) {
        return khoService.chiet(bienTheNguonId);
    }

    /** (Lát 13, S19b) Lập phiếu chiết hàng. */
    @PostMapping("/phieu-chiet")
    @ResponseStatus(HttpStatus.CREATED)
    public PhieuChietResponse lapPhieuChiet(Authentication auth, @Valid @RequestBody PhieuChietRequest req) {
        return khoService.lapPhieuChiet(req, NguoiDungHienTai.id(auth));
    }

    /** Lập phiếu kho bằng JSON (không kèm ảnh). */
    @PostMapping(value = "/phieu", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhieuKhoResponse lapPhieu(Authentication auth, @Valid @RequestBody PhieuKhoRequest req) {
        return khoService.lapPhieu(req, null, NguoiDungHienTai.id(auth));
    }

    /** Lập phiếu hàng hỏng kèm ảnh chai hỏng: multipart, ô "phieu" (JSON) + ô "anh" (tùy chọn). */
    @PostMapping(value = "/phieu", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhieuKhoResponse lapPhieuKemAnh(Authentication auth,
                                           @Valid @RequestPart("phieu") PhieuKhoRequest req,
                                           @RequestPart(value = "anh", required = false) MultipartFile anh) {
        return khoService.lapPhieu(req, anh, NguoiDungHienTai.id(auth));
    }
}
