package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DatHangRequest;
import com.halu.perfume.dto.request.HuyDonRequest;
import com.halu.perfume.dto.request.XemTruocDonRequest;
import com.halu.perfume.dto.response.DonHangCuaToiResponse;
import com.halu.perfume.dto.response.DonHangResponse;
import com.halu.perfume.dto.response.ThanhToanOnlineResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.XemTruocDonResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DatHangService;
import com.halu.perfume.service.DonHangService;
import com.halu.perfume.service.ThanhToanOnlineService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Khách đặt hàng từ giỏ (UC10, sơ đồ S7), xem đơn; lát 7: "Đơn hàng của tôi" và tự hủy đơn (UC05, S9).
 * Lát 12: thanh toán online VNPay / MoMo (UC11, S8) – xin link thanh toán, kiểm tra lại kết quả khi quay về từ cổng.
 */
@RestController
@RequestMapping("/api/don-hang")
@RequiredArgsConstructor
public class DonHangController {

    private final DatHangService datHangService;
    private final DonHangService donHangService;
    private final ThanhToanOnlineService thanhToanOnline;

    /** Tính trước tiền hàng, phí giao, tiền giảm của giỏ hiện tại (có thể kèm mã giảm giá muốn thử). */
    @PostMapping("/xem-truoc")
    public XemTruocDonResponse xemTruoc(Authentication auth, @Valid @RequestBody XemTruocDonRequest req) {
        return datHangService.xemTruoc(NguoiDungHienTai.id(auth), req.maGiamGia());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonHangResponse datHang(Authentication auth, @Valid @RequestBody DatHangRequest req) {
        return datHangService.datHang(NguoiDungHienTai.id(auth), req);
    }

    /** "Đơn hàng của tôi", mới đặt trước; nhom bỏ trống = tất cả. */
    @GetMapping
    public TrangResponse<DonHangCuaToiResponse> danhSach(Authentication auth,
                                                         @RequestParam(required = false) DonHangService.NhomDonKhach nhom,
                                                         @RequestParam(defaultValue = "0") int trang,
                                                         @RequestParam(defaultValue = "10") int kichThuoc) {
        return donHangService.danhSachCuaKhach(NguoiDungHienTai.id(auth), nhom, trang, kichThuoc);
    }

    /** Số đơn theo từng nhóm trạng thái (các thẻ đầu trang). */
    @GetMapping("/dem")
    public Map<DonHangService.NhomDonKhach, Long> dem(Authentication auth) {
        return donHangService.demCuaKhach(NguoiDungHienTai.id(auth));
    }

    /** Khách tự hủy đơn còn chờ xác nhận; đã xác nhận → 409. */
    @PostMapping("/{maDon}/huy")
    public DonHangResponse huy(Authentication auth, @PathVariable String maDon, @Valid @RequestBody HuyDonRequest req) {
        return donHangService.khachHuy(NguoiDungHienTai.id(auth), maDon, req.lyDo());
    }

    /** Khách xác nhận đã nhận hàng (đơn đang giao) → đơn DA_GIAO như kho chọn "Đã giao"; chưa đang giao / đã giao → 409. */
    @PostMapping("/{maDon}/da-nhan-hang")
    public DonHangResponse daNhanHang(Authentication auth, @PathVariable String maDon) {
        return donHangService.khachXacNhanNhan(NguoiDungHienTai.id(auth), maDon);
    }

    /** Lát 12: link trang thanh toán VNPay / MoMo cho đơn đang chờ thanh toán (lần đầu hoặc thanh toán lại). */
    @PostMapping("/{maDon}/thanh-toan-online")
    public ThanhToanOnlineResponse thanhToanOnline(Authentication auth, @PathVariable String maDon,
                                                   HttpServletRequest request) {
        return thanhToanOnline.taoLink(NguoiDungHienTai.id(auth), maDon, request.getRemoteAddr());
    }

    /** Lát 12: khách quay về từ cổng / bấm kiểm tra lại – hỏi cổng nếu chưa nhận được IPN, trả đơn mới nhất. */
    @PostMapping("/{maDon}/kiem-tra-thanh-toan")
    public DonHangResponse kiemTraThanhToan(Authentication auth, @PathVariable String maDon) {
        return thanhToanOnline.kiemTraLai(NguoiDungHienTai.id(auth), maDon);
    }

    @GetMapping("/{maDon}")
    public DonHangResponse chiTiet(Authentication auth, @PathVariable String maDon) {
        return donHangService.cuaKhach(NguoiDungHienTai.id(auth), maDon);
    }
}
