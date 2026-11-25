package com.halu.perfume.model.enums;

/** Kết quả kho kiểm tra hàng khách gửi về (tóm tắt cả yêu cầu; chi tiết số chai hỏng ở từng MucDoiTra). */
public enum KetQuaKT {
    /** Mọi chai còn nguyên vẹn: nhập lại kho, bán tiếp được. */
    NGUYEN_VEN,
    /** Có ít nhất một chai hỏng: chai hỏng ghi HONG, không tính vào tồn bán được. */
    HONG
}
