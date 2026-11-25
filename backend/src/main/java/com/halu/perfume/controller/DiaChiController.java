package com.halu.perfume.controller;

import com.halu.perfume.dto.request.DiaChiRequest;
import com.halu.perfume.dto.response.DiaChiResponse;
import com.halu.perfume.dto.response.ThongBaoResponse;
import com.halu.perfume.security.NguoiDungHienTai;
import com.halu.perfume.service.DiaChiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Sổ địa chỉ của người đang đăng nhập (UC08, sơ đồ S2). */
@RestController
@RequestMapping("/api/dia-chi")
@RequiredArgsConstructor
public class DiaChiController {

    private final DiaChiService diaChiService;

    @GetMapping
    public List<DiaChiResponse> danhSach(Authentication auth) {
        return diaChiService.danhSach(NguoiDungHienTai.id(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiaChiResponse tao(Authentication auth, @Valid @RequestBody DiaChiRequest req) {
        return diaChiService.tao(NguoiDungHienTai.id(auth), req);
    }

    @PutMapping("/{id}")
    public DiaChiResponse sua(Authentication auth, @PathVariable Long id, @Valid @RequestBody DiaChiRequest req) {
        return diaChiService.sua(NguoiDungHienTai.id(auth), id, req);
    }

    /** Đặt làm mặc định, trả lại cả sổ địa chỉ. */
    @PutMapping("/{id}/mac-dinh")
    public List<DiaChiResponse> datMacDinh(Authentication auth, @PathVariable Long id) {
        return diaChiService.datMacDinh(NguoiDungHienTai.id(auth), id);
    }

    @DeleteMapping("/{id}")
    public ThongBaoResponse xoa(Authentication auth, @PathVariable Long id) {
        diaChiService.xoa(NguoiDungHienTai.id(auth), id);
        return new ThongBaoResponse("Đã xóa địa chỉ");
    }
}
