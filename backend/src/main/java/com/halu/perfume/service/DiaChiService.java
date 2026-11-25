package com.halu.perfume.service;

import com.halu.perfume.dto.request.DiaChiRequest;
import com.halu.perfume.dto.response.DiaChiResponse;
import com.halu.perfume.exception.NghiepVuException;
import com.halu.perfume.model.entity.DiaChi;
import com.halu.perfume.repository.DiaChiRepository;
import com.halu.perfume.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Sổ địa chỉ của khách (UC08, sơ đồ S2; R1).
 * Quy tắc: có địa chỉ thì có đúng 1 địa chỉ mặc định. Địa chỉ đầu tiên tự thành mặc định; xóa địa chỉ mặc định
 * thì địa chỉ thêm sớm nhất còn lại thành mặc định. Muốn đổi mặc định thì chọn địa chỉ khác làm mặc định
 * (bỏ tick ở địa chỉ đang mặc định không có tác dụng). Mỗi khách tối đa SO_DIA_CHI_TOI_DA địa chỉ.
 */
@Service
@RequiredArgsConstructor
public class DiaChiService {

    public static final int SO_DIA_CHI_TOI_DA = 10;

    private final DiaChiRepository diaChiRepository;
    private final NguoiDungRepository nguoiDungRepository;

    @Transactional(readOnly = true)
    public List<DiaChiResponse> danhSach(Long nguoiDungId) {
        return diaChiRepository.findByNguoiDungIdOrderByMacDinhDescIdAsc(nguoiDungId).stream()
                .map(DiaChiResponse::tu).toList();
    }

    @Transactional
    public DiaChiResponse tao(Long nguoiDungId, DiaChiRequest req) {
        List<DiaChi> daCo = diaChiRepository.findByNguoiDungIdOrderByMacDinhDescIdAsc(nguoiDungId);
        if (daCo.size() >= SO_DIA_CHI_TOI_DA) {
            throw NghiepVuException.khongHopLe("diaChi",
                    "Sổ địa chỉ tối đa " + SO_DIA_CHI_TOI_DA + " địa chỉ, hãy xóa bớt địa chỉ không dùng");
        }
        DiaChi dc = new DiaChi(nguoiDungRepository.getReferenceById(nguoiDungId), gon(req.nguoiNhan()),
                gon(req.soDienThoai()), gon(req.tinhThanh()), gon(req.phuongXa()), gon(req.diaChiChiTiet()));
        diaChiRepository.save(dc);
        if (daCo.isEmpty() || Boolean.TRUE.equals(req.macDinh())) {
            lamMacDinh(daCo, dc);
        }
        return DiaChiResponse.tu(dc);
    }

    @Transactional
    public DiaChiResponse sua(Long nguoiDungId, Long id, DiaChiRequest req) {
        DiaChi dc = tim(nguoiDungId, id);
        dc.capNhat(gon(req.nguoiNhan()), gon(req.soDienThoai()), gon(req.tinhThanh()), gon(req.phuongXa()),
                gon(req.diaChiChiTiet()));
        if (Boolean.TRUE.equals(req.macDinh())) {
            lamMacDinh(diaChiRepository.findByNguoiDungIdOrderByMacDinhDescIdAsc(nguoiDungId), dc);
        }
        return DiaChiResponse.tu(dc);
    }

    @Transactional
    public List<DiaChiResponse> datMacDinh(Long nguoiDungId, Long id) {
        DiaChi dc = tim(nguoiDungId, id);
        lamMacDinh(diaChiRepository.findByNguoiDungIdOrderByMacDinhDescIdAsc(nguoiDungId), dc);
        diaChiRepository.flush();
        return danhSach(nguoiDungId);
    }

    /** Đơn đã đặt giữ bản chép địa chỉ, nên xóa địa chỉ không ảnh hưởng đơn cũ. */
    @Transactional
    public void xoa(Long nguoiDungId, Long id) {
        DiaChi dc = tim(nguoiDungId, id);
        diaChiRepository.delete(dc);
        if (dc.isMacDinh()) {
            diaChiRepository.findByNguoiDungIdOrderByMacDinhDescIdAsc(nguoiDungId).stream()
                    .filter(d -> !d.getId().equals(id))
                    .min((a, b) -> Long.compare(a.getId(), b.getId()))
                    .ifPresent(DiaChi::datMacDinh);
        }
    }

    private DiaChi tim(Long nguoiDungId, Long id) {
        return diaChiRepository.findByIdAndNguoiDungId(id, nguoiDungId)
                .orElseThrow(() -> NghiepVuException.khongTimThay("Không tìm thấy địa chỉ"));
    }

    private static void lamMacDinh(List<DiaChi> tatCa, DiaChi chon) {
        tatCa.stream().filter(d -> !d.getId().equals(chon.getId())).forEach(DiaChi::boMacDinh);
        chon.datMacDinh();
    }

    /** Bỏ khoảng trắng thừa hai đầu và giữa các từ. */
    private static String gon(String s) {
        return s == null ? null : s.trim().replaceAll("\\s+", " ");
    }
}
