package com.halu.perfume.exception;

import lombok.Getter;

/**
 * Lát 1 nâng cấp bảo mật: bị chặn vì thử quá nhiều lần (sai mật khẩu liên tục, gửi yêu cầu quá nhanh).
 * GlobalExceptionHandler trả 429 { thongBao } kèm header Retry-After (số giây nên chờ).
 */
@Getter
public class QuaNhieuYeuCauException extends RuntimeException {

    private final long soGiayCho;

    public QuaNhieuYeuCauException(String thongBao, long soGiayCho) {
        super(thongBao);
        this.soGiayCho = soGiayCho;
    }
}
