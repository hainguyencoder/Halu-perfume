package com.halu.perfume.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Lát 7 – một lượt đối soát nhiều đơn (S17). Mỗi dòng xử lý riêng: dòng lệch không làm hỏng dòng khớp. */
public record DoiSoatRequest(
        @NotEmpty(message = "Chưa nhập số tiền cho đơn nào")
        @Size(max = 100, message = "Mỗi lượt tối đa 100 đơn")
        List<@Valid DongDoiSoatRequest> dong
) {
}
