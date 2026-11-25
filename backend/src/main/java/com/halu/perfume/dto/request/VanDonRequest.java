package com.halu.perfume.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** NV kho nhập vận đơn khi đóng gói (nhập tay, lát 6). */
public record VanDonRequest(
        @NotBlank(message = "Vui lòng nhập đơn vị vận chuyển")
        @Size(max = 50, message = "Tên đơn vị tối đa 50 ký tự")
        String donVi,

        @NotBlank(message = "Vui lòng nhập mã vận đơn")
        @Size(max = 50, message = "Mã vận đơn tối đa 50 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Mã vận đơn chỉ gồm chữ, số, dấu chấm, gạch ngang, gạch dưới")
        String maVanDon,

        @NotNull(message = "Vui lòng nhập phí ship (0 nếu không mất phí)")
        @Min(value = 0, message = "Phí ship không được âm")
        Long phiShip
) {
}
