package com.halu.perfume.controller;

import com.halu.perfume.dto.request.GhiChuRequest;
import com.halu.perfume.dto.request.HuyDonRequest;
import com.halu.perfume.dto.request.KetQuaGiaoRequest;
import com.halu.perfume.dto.request.NhanTienRequest;
import com.halu.perfume.dto.request.TaoDonTaiQuayRequest;
import com.halu.perfume.dto.request.VanDonRequest;
import com.halu.perfume.dto.request.XemTruocTaiQuayRequest;
import com.halu.perfume.dto.response.BienTheBanResponse;
import com.halu.perfume.dto.response.DonHangQuanTriResponse;
import com.halu.perfume.dto.response.DonHangTomTatResponse;
import com.halu.perfume.dto.response.KhachHangResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.XemTruocTaiQuayResponse;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiDon;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DatHangService;
import com.halu.perfume.service.XuLyDonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Nhân viên xử lý đơn (UC17, S16), tạo đơn tại quầy / Zalo / Facebook (UC18), đóng gói và giao vận (UC22, S20).
 * Xem: NV bán hàng và NV kho. Thao tác: kiểm thêm vai trò theo trạng thái ở XuLyDonService
 * (chủ cửa hàng làm được tất cả qua RoleHierarchy).
 */
@RestController
@RequestMapping("/api/quan-tri/don-hang")
@PreAuthorize("hasAnyRole('NV_BAN_HANG', 'NV_KHO')")
@RequiredArgsConstructor
public class QuanTriDonHangController {

    private final XuLyDonService xuLyDonService;
    private final DatHangService datHangService;

    @GetMapping
    public TrangResponse<DonHangTomTatResponse> danhSach(
            @RequestParam(required = false) TrangThaiDon trangThai,
            @RequestParam(required = false) KenhBan kenh,
            @RequestParam(required = false) PhuongThuc phuongThuc,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(required = false) XuLyDonService.SapXep sapXep,
            @RequestParam(defaultValue = "0") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return xuLyDonService.danhSach(trangThai, kenh, phuongThuc, tuKhoa, tuNgay, denNgay, sapXep, trang, kichThuoc);
    }

    /** Số đơn theo từng trạng thái (các thẻ đầu trang). */
    @GetMapping("/dem")
    public Map<TrangThaiDon, Long> dem() {
        return xuLyDonService.demTheoTrangThai();
    }

    @GetMapping("/{id}")
    public DonHangQuanTriResponse chiTiet(Authentication auth, @PathVariable Long id) {
        return xuLyDonService.chiTiet(id, NguoiDungHienTai.id(auth));
    }

    // ----- UC17 -----

    @PostMapping("/{id}/xac-nhan")
    public DonHangQuanTriResponse xacNhan(Authentication auth, @PathVariable Long id) {
        return xuLyDonService.xacNhan(id, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/huy")
    public DonHangQuanTriResponse huy(Authentication auth, @PathVariable Long id, @Valid @RequestBody HuyDonRequest req) {
        return xuLyDonService.huy(id, req.lyDo(), NguoiDungHienTai.id(auth));
    }

    // ----- UC19 (lát 7): đối soát một đơn ngay trên trang chi tiết -----

    @PostMapping("/{id}/doi-soat")
    @PreAuthorize("hasRole('NV_BAN_HANG')")
    public DonHangQuanTriResponse doiSoat(Authentication auth, @PathVariable Long id,
                                          @Valid @RequestBody NhanTienRequest req) {
        return xuLyDonService.doiSoat(id, req, NguoiDungHienTai.id(auth));
    }

    // ----- Lát 9: hoàn tiền đơn đã hủy mà cửa hàng đã nhận tiền -----

    @PostMapping("/{id}/hoan-tien")
    @PreAuthorize("hasRole('NV_BAN_HANG')")
    public DonHangQuanTriResponse hoanTien(Authentication auth, @PathVariable Long id,
                                           @Valid @RequestBody(required = false) GhiChuRequest req) {
        return xuLyDonService.hoanTienDonHuy(id, req == null ? null : req.ghiChu(), NguoiDungHienTai.id(auth));
    }

    // ----- UC22 -----

    @PostMapping("/{id}/dong-goi")
    public DonHangQuanTriResponse dongGoi(Authentication auth, @PathVariable Long id) {
        return xuLyDonService.dongGoi(id, NguoiDungHienTai.id(auth));
    }

    @PutMapping("/{id}/van-don")
    public DonHangQuanTriResponse luuVanDon(Authentication auth, @PathVariable Long id,
                                            @Valid @RequestBody VanDonRequest req) {
        return xuLyDonService.luuVanDon(id, req, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/ban-giao")
    public DonHangQuanTriResponse banGiao(Authentication auth, @PathVariable Long id) {
        return xuLyDonService.banGiao(id, NguoiDungHienTai.id(auth));
    }

    /** (2026-11-20) NV bán hàng ghi thay khách lẻ (đơn không tài khoản) rằng khách đã nhận hàng → DA_GIAO. */
    @PostMapping("/{id}/khach-da-nhan")
    public DonHangQuanTriResponse khachDaNhan(Authentication auth, @PathVariable Long id,
                                              @Valid @RequestBody com.halu.perfume.dto.request.KhachDaNhanRequest req) {
        return xuLyDonService.khachDaNhan(id, req, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/ket-qua-giao")
    public DonHangQuanTriResponse ketQuaGiao(Authentication auth, @PathVariable Long id,
                                             @Valid @RequestBody KetQuaGiaoRequest req) {
        return xuLyDonService.ketQuaGiao(id, req, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/{id}/nhan-hang-hoan")
    public DonHangQuanTriResponse nhanHangHoan(Authentication auth, @PathVariable Long id,
                                               @Valid @RequestBody(required = false) GhiChuRequest req) {
        return xuLyDonService.nhanHangHoan(id, req == null ? null : req.ghiChu(), NguoiDungHienTai.id(auth));
    }

    // ----- UC18 -----

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('NV_BAN_HANG')")
    public DonHangQuanTriResponse taoDonTaiQuay(Authentication auth, @Valid @RequestBody TaoDonTaiQuayRequest req) {
        return xuLyDonService.taoDonTaiQuay(req, NguoiDungHienTai.id(auth));
    }

    @PostMapping("/xem-truoc")
    @PreAuthorize("hasRole('NV_BAN_HANG')")
    public XemTruocTaiQuayResponse xemTruoc(@RequestBody XemTruocTaiQuayRequest req) {
        return datHangService.xemTruocTaiQuay(req);
    }

    @GetMapping("/khach-hang")
    @PreAuthorize("hasRole('NV_BAN_HANG')")
    public List<KhachHangResponse> timKhach(@RequestParam(required = false) String tuKhoa) {
        return xuLyDonService.timKhach(tuKhoa);
    }

    @GetMapping("/bien-the")
    @PreAuthorize("hasRole('NV_BAN_HANG')")
    public List<BienTheBanResponse> timBienThe(@RequestParam(required = false) String tuKhoa) {
        return xuLyDonService.timBienThe(tuKhoa);
    }
}
