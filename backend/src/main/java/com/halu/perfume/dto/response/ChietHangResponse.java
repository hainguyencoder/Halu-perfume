package com.halu.perfume.dto.response;

import java.util.List;

/**
 * (Lát 13) Chai nguồn và các cỡ chiết gắn với nó, để lập phiếu chiết.
 * soOngMoiChai = (dung tích nguồn ÷ dung tích chiết) − 1, chừa hao hụt (100 ml → 9 ống 10 ml), tối thiểu 1.
 * Giao diện chỉ điền sẵn số gợi ý khi phiếu có đúng 1 cỡ chiết.
 */
public record ChietHangResponse(
        TonKhoResponse nguon,
        List<CoChiet> coChiet
) {
    public record CoChiet(TonKhoResponse bienThe, int soOngMoiChai) {
    }
}
