package com.halu.perfume.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Một trang kết quả. trang đếm từ 0. */
public record TrangResponse<T>(List<T> noiDung, int trang, int kichThuoc, long tongSo, int tongTrang) {

    public static <E, T> TrangResponse<T> tu(Page<E> page, Function<E, T> chuyen) {
        return new TrangResponse<>(page.getContent().stream().map(chuyen).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
