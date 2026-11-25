package com.halu.perfume.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Định dạng lỗi thống nhất: { "thongBao": "...", "chiTiet": { "tenTruong": "lỗi" } }.
 * chiTiet chỉ có khi lỗi gắn với từng ô nhập.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LoiResponse(String thongBao, Map<String, String> chiTiet) {

    public LoiResponse(String thongBao) {
        this(thongBao, null);
    }
}
