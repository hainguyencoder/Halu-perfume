package com.halu.perfume.controller;

import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.dto.response.TrangThaiEmailResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.integration.mail.GuiEmail;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.ThongBaoEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Chủ cửa hàng xem cấu hình Gmail và gửi email thử tới chính mình (lát 8). */
@RestController
@RequestMapping("/api/quan-tri/email")
@PreAuthorize("hasRole('CHU_CUA_HANG')")
@RequiredArgsConstructor
public class QuanTriEmailController {

    private final GuiEmail guiEmail;
    private final ThongBaoEmailService thongBaoEmail;
    private final NguoiDungRepository nguoiDungRepository;

    @GetMapping
    public TrangThaiEmailResponse trangThai() {
        return new TrangThaiEmailResponse(guiEmail.daCauHinh(), guiEmail.diaChiGui());
    }

    /** Gửi và chờ Gmail trả lời: lỗi cấu hình (sai mật khẩu ứng dụng…) trả 409 kèm lý do. */
    @PostMapping("/thu")
    public ThongBaoResponse guiThu(Authentication auth) {
        NguoiDung nd = nguoiDungRepository.findById(NguoiDungHienTai.id(auth))
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy tài khoản"));
        try {
            thongBaoEmail.guiThu(nd);
        } catch (IllegalStateException e) {
            throw NghiepVuException.xungDot(e.getMessage());
        }
        return new ThongBaoResponse("Đã gửi email thử tới " + nd.getEmail() + ". Kiểm tra hộp thư (cả mục Spam).");
    }
}
