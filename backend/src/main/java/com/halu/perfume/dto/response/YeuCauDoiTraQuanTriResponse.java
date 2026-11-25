package com.halu.perfume.dto.response;

import java.util.List;

/**
 * Lát 9 – chi tiết yêu cầu đổi trả cho nhân viên: yêu cầu, đơn gốc (người nhận, tiền, thanh toán),
 * tài khoản khách, số tiền còn hoàn được, các thao tác người đang xem được bấm (DUYET, TU_CHOI, KIEM_TRA, HOAN_TAT)
 * và các lưu ý (ví dụ tiền COD chưa đối soát nên chưa hoàn được).
 */
public record YeuCauDoiTraQuanTriResponse(
        YeuCauDoiTraResponse yeuCau,
        DonHangResponse don,
        String taiKhoan,
        long conHoanDuoc,
        int soNgayDoiTra,
        List<String> thaoTac,
        List<String> luuY
) {
}
