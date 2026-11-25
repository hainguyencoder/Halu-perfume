package com.halu.perfume.controller;

import com.halu.perfume.dto.request.YeuCauDoiTraRequest;
import com.halu.perfume.dto.response.DieuKienDoiTraResponse;
import com.halu.perfume.dto.response.NoiNhanHangTraResponse;
import com.halu.perfume.dto.response.TrangResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraResponse;
import com.halu.perfume.dto.response.YeuCauDoiTraTomTatResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DoiTraService;
import com.halu.perfume.service.NoiNhanHangTra;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Lát 9 – khách gửi và theo dõi yêu cầu đổi trả (UC06, S10). Cần đăng nhập; chỉ thấy đơn / yêu cầu của mình. */
@RestController
@RequiredArgsConstructor
public class DoiTraController {

    private final DoiTraService doiTraService;
    private final NoiNhanHangTra noiNhanHangTra;

    /** Đơn có đổi trả được không, hạn, mỗi dòng còn trả được mấy chai, các yêu cầu đã gửi. */
    @GetMapping("/api/don-hang/{maDon}/doi-tra")
    public DieuKienDoiTraResponse dieuKien(Authentication auth, @PathVariable String maDon) {
        return doiTraService.dieuKien(NguoiDungHienTai.id(auth), maDon);
    }

    /** Gửi yêu cầu bằng JSON (không kèm ảnh). */
    @PostMapping(value = "/api/doi-tra", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public YeuCauDoiTraResponse tao(Authentication auth, @Valid @RequestBody YeuCauDoiTraRequest req) {
        return doiTraService.taoYeuCau(NguoiDungHienTai.id(auth), req, null, null);
    }

    /**
     * Gửi yêu cầu kèm ảnh: multipart, ô "yeuCau" (JSON) + ô "anh" (ảnh chai, tùy chọn)
     * + ô "qr" (nâng cấp 2026-11-20: ảnh mã QR tài khoản nhận tiền hoàn, tùy chọn).
     */
    @PostMapping(value = "/api/doi-tra", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public YeuCauDoiTraResponse taoKemAnh(Authentication auth, @Valid @RequestPart("yeuCau") YeuCauDoiTraRequest req,
                                          @RequestPart(value = "anh", required = false) MultipartFile anh,
                                          @RequestPart(value = "qr", required = false) MultipartFile qr) {
        return doiTraService.taoYeuCau(NguoiDungHienTai.id(auth), req, anh, qr);
    }

    @GetMapping("/api/doi-tra")
    public TrangResponse<YeuCauDoiTraTomTatResponse> danhSach(Authentication auth,
                                                              @RequestParam(defaultValue = "0") int trang,
                                                              @RequestParam(defaultValue = "10") int kichThuoc) {
        return doiTraService.cuaKhach(NguoiDungHienTai.id(auth), trang, kichThuoc);
    }

    /** (Nâng cấp 2026-11-20) Nơi gửi hàng trả về: người nhận, SĐT, địa chỉ cửa hàng. */
    @GetMapping("/api/doi-tra/noi-gui-ve")
    public NoiNhanHangTraResponse noiGuiVe() {
        return noiNhanHangTra.thongTin();
    }

    @GetMapping("/api/doi-tra/{id}")
    public YeuCauDoiTraResponse chiTiet(Authentication auth, @PathVariable Long id) {
        return doiTraService.chiTietCuaKhach(NguoiDungHienTai.id(auth), id);
    }
}
