package com.halu.perfume.dto.response;

import com.halu.perfume.model.enums.PhuongThuc;

import java.util.List;

/**
 * Lát 7 – kết quả một lượt đối soát (S17): các đơn khớp (đã ghi nhận tiền) và các đơn lệch / không làm được (giữ nguyên).
 * tongDaKhop = tổng tiền các đơn khớp.
 */
public record KetQuaDoiSoatResponse(List<Dong> khop, List<Dong> lech, long tongDaKhop) {

    /** chenhLech = soTienNhan − soTienCan (âm = thiếu). lyDo: vì sao lệch / không làm được, null khi khớp. */
    public record Dong(Long donHangId, String maDon, PhuongThuc phuongThuc, long soTienCan, long soTienNhan,
                       long chenhLech, boolean khop, String lyDo) {
    }
}
