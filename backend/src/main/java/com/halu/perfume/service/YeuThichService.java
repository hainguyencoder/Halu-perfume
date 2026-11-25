package com.halu.perfume.service;

import com.halu.perfume.dto.response.TrangThaiYeuThichResponse;
import com.halu.perfume.dto.response.YeuThichResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.SanPham;
import com.halu.perfume.model.entity.YeuThich;
import com.halu.perfume.model.entity.YeuThichId;
import com.halu.perfume.repository.NguoiDungRepository;
import com.halu.perfume.repository.SanPhamRepository;
import com.halu.perfume.repository.YeuThichRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Yêu thích sản phẩm (UC03, sơ đồ S5). Bấm trái tim: chưa có thì thêm YeuThich, đã có thì xóa.
 * API tách thành "thích" (PUT) và "bỏ thích" (DELETE), mỗi lệnh gọi lại nhiều lần vẫn cho cùng kết quả.
 * Sản phẩm bị ẩn: dòng thích vẫn giữ nhưng không hiện trong danh sách, bán lại thì hiện lại.
 */
@Service
@RequiredArgsConstructor
public class YeuThichService {

    private final YeuThichRepository yeuThichRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;

    @Transactional(readOnly = true)
    public List<YeuThichResponse> danhSach(Long nguoiDungId) {
        return yeuThichRepository.findByNguoiDungIdOrderByNgayThemDesc(nguoiDungId).stream()
                .filter(yt -> khachXemDuoc(yt.getSanPham()))
                .map(YeuThichResponse::tu)
                .toList();
    }

    /** Id các sản phẩm đã thích, để tô trái tim ở danh sách / chi tiết sản phẩm. */
    @Transactional(readOnly = true)
    public List<Long> danhSachId(Long nguoiDungId) {
        return yeuThichRepository.idSanPhamDaThich(nguoiDungId);
    }

    @Transactional
    public TrangThaiYeuThichResponse thich(Long nguoiDungId, Long sanPhamId) {
        SanPham sp = sanPhamRepository.findById(sanPhamId)
                .filter(YeuThichService::khachXemDuoc)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy sản phẩm hoặc sản phẩm đã ngừng bán"));
        if (!yeuThichRepository.existsById(new YeuThichId(nguoiDungId, sanPhamId))) {
            yeuThichRepository.save(new YeuThich(nguoiDungRepository.getReferenceById(nguoiDungId), sp));
        }
        return new TrangThaiYeuThichResponse(sanPhamId, true);
    }

    @Transactional
    public TrangThaiYeuThichResponse boThich(Long nguoiDungId, Long sanPhamId) {
        yeuThichRepository.findById(new YeuThichId(nguoiDungId, sanPhamId)).ifPresent(yeuThichRepository::delete);
        return new TrangThaiYeuThichResponse(sanPhamId, false);
    }

    /** Cùng điều kiện với trang chi tiết: sản phẩm đang bán và còn ít nhất 1 biến thể đang bán. */
    private static boolean khachXemDuoc(SanPham sp) {
        return sp.isDangBan() && sp.coBienTheDangBan();
    }
}
