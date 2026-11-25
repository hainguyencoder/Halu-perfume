package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** (UI-3 nâng cấp 2026-11-24) Một mùi hương chính (accord): tên + độ mạnh 1–100. */
public record MuiHuongChinhRequest(
        @NotBlank(message = "Nhập tên mùi hoặc xóa dòng này")
        @Size(max = 40, message = "Tên mùi tối đa 40 ký tự")
        String ten,

        @NotNull(message = "Nhập độ mạnh 1–100")
        @Min(value = 1, message = "Độ mạnh từ 1 đến 100")
        @Max(value = 100, message = "Độ mạnh từ 1 đến 100")
        Integer doManh
) {
}
