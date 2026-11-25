package com.halu.perfume.dto.response;

import java.util.List;

/**
 * Chi tiết đơn cho nhân viên: đơn (có người đổi trạng thái, phí ship thật), tài khoản khách (nếu có),
 * các thao tác người đang xem được làm ở trạng thái hiện tại (XAC_NHAN, HUY, DONG_GOI, LUU_VAN_DON, BAN_GIAO,
 * HOAN_VE, NHAN_HANG_HOAN, DOI_SOAT, HOAN_TIEN) và các lưu ý (ví dụ chờ khách chuyển khoản, cần hoàn tiền).
 * Lát 9: doiTra = các yêu cầu đổi trả của đơn (mới nhất trước).
 */
public record DonHangQuanTriResponse(
        DonHangResponse don,
        String taiKhoan,
        List<String> thaoTac,
        List<String> luuY,
        List<YeuCauDoiTraTomTatResponse> doiTra
) {
}
