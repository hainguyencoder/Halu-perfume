package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.halu.perfume.model.entity.VanDon;
import com.halu.perfume.model.enums.TrangThaiVD;

import java.time.LocalDateTime;

/** Vận đơn của đơn. phiShip (tiền cửa hàng trả đơn vị vận chuyển) chỉ trả cho nhân viên. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VanDonResponse(
        String maVanDon,
        String donVi,
        TrangThaiVD trangThai,
        Long phiShip,
        long tienThuHo,
        LocalDateTime ngayTao,
        LocalDateTime ngayGiao,
        String ghiChu
) {
    public static VanDonResponse tu(VanDon vd, boolean noiBo) {
        if (vd == null) {
            return null;
        }
        return new VanDonResponse(vd.getMaVanDon(), vd.getDonVi(), vd.getTrangThai(), noiBo ? vd.getPhiShip() : null,
                vd.getTienThuHo(), vd.getNgayTao(), vd.getNgayGiao(), vd.getGhiChu());
    }
}
