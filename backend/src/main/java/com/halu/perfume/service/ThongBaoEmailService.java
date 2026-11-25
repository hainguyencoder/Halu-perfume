package com.halu.perfume.service;

import com.halu.perfume.dto.response.ChuyenKhoanResponse;
import com.halu.perfume.dto.response.NoiNhanHangTraResponse;
import com.halu.perfume.integration.mail.GuiEmail;
import com.halu.perfume.integration.mail.ThuEmail;
import com.halu.perfume.integration.payment.VietQR;
import com.halu.perfume.model.entity.DonHang;
import com.halu.perfume.model.entity.MucDoiTra;
import com.halu.perfume.model.entity.MucDonHang;
import com.halu.perfume.model.entity.NguoiDung;
import com.halu.perfume.model.entity.ThanhToan;
import com.halu.perfume.model.entity.VanDon;
import com.halu.perfume.model.entity.YeuCauDoiTra;
import com.halu.perfume.model.enums.HinhThucDT;
import com.halu.perfume.model.enums.KenhBan;
import com.halu.perfume.model.enums.PhuongThuc;
import com.halu.perfume.model.enums.TrangThaiTT;
import com.halu.perfume.model.enums.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static com.halu.perfume.integration.mail.MauEmail.doan;
import static com.halu.perfume.integration.mail.MauEmail.doanHtml;
import static com.halu.perfume.integration.mail.MauEmail.e;
import static com.halu.perfume.integration.mail.MauEmail.hop;
import static com.halu.perfume.integration.mail.MauEmail.in;
import static com.halu.perfume.integration.mail.MauEmail.khung;
import static com.halu.perfume.integration.mail.MauEmail.nut;

/**
 * Soạn và gửi email cho khách (lát 8):
 * <ul>
 *   <li>Quên mật khẩu (S1): link đặt lại; báo mật khẩu vừa được đổi.</li>
 *   <li>Đơn hàng (S7, S16): xác nhận đặt hàng (chuyển khoản kèm QR + hạn), đơn được xác nhận, đang giao (mã vận đơn),
 *       đã giao, đã hủy (kèm lý do, hoàn tiền nếu đã trả).</li>
 *   <li>Lát 9 – đổi trả (S10, S18, hoạt động 2.3): (nâng cấp 2026-11-20, người dùng chốt) chỉ 2 thư – yêu cầu được duyệt
 *       kèm hướng dẫn đóng gói, gửi hàng về; cửa hàng đã hoàn tiền. Gửi yêu cầu, bị từ chối, đổi hàng xong: khách xem trên web.
 *       Ngoài ra: đã hoàn tiền cho đơn bị hủy.</li>
 * </ul>
 * Gọi trong giao dịch, ngay sau khi đổi trạng thái: nội dung soạn ngay (đọc được dữ liệu đơn), thư chỉ gửi đi
 * khi giao dịch lưu thành công. Đơn không gắn tài khoản (khách lẻ tại quầy) không có email nên bỏ qua.
 */
@Service
@RequiredArgsConstructor
public class ThongBaoEmailService {

    private static final DateTimeFormatter GIO_NGAY = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy");

    private final GuiEmail guiEmail;
    private final VietQR vietQR;
    private final NoiNhanHangTra noiNhanHangTra;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.doi-tra.so-ngay:7}")
    private int soNgayDoiTra;

    // ----- Tài khoản -----

    public void datLaiMatKhau(NguoiDung nd, String link, int soPhut) {
        String html = doan("Chào " + nd.getHoTen() + ",")
                + doan("Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản " + nd.getEmail()
                + " tại HALU Perfume. Bấm nút dưới đây để đặt mật khẩu mới:")
                + nut(link, "Đặt lại mật khẩu")
                + doan("Link chỉ dùng được một lần và hết hạn sau " + soPhut + " phút.")
                + doan("Nếu bạn không yêu cầu, hãy bỏ qua email này – mật khẩu hiện tại vẫn giữ nguyên.")
                + doanHtml("<span style=\"color:#777;font-size:12px\">Nút không bấm được? Chép link sau vào trình duyệt: "
                + e(link) + "</span>");
        guiEmail.guiSauKhiLuu(new ThuEmail(nd.getEmail(), "Đặt lại mật khẩu HALU Perfume",
                khung("Đặt lại mật khẩu", html)));
    }

    public void matKhauDaDoi(NguoiDung nd, boolean quaEmail) {
        String html = doan("Chào " + nd.getHoTen() + ",")
                + doan("Mật khẩu tài khoản " + nd.getEmail() + " vừa được "
                + (quaEmail ? "đặt lại qua link gửi tới email" : "đổi trong trang Tài khoản")
                + " lúc " + LocalDateTime.now().format(GIO_NGAY) + ". Các thiết bị đang đăng nhập bằng mật khẩu cũ"
                + " sẽ phải đăng nhập lại.")
                + doan("Nếu không phải bạn thực hiện, hãy dùng chức năng Quên mật khẩu để đặt lại ngay và liên hệ cửa hàng.");
        guiEmail.guiSauKhiLuu(new ThuEmail(nd.getEmail(), "Mật khẩu HALU Perfume đã được thay đổi",
                khung("Mật khẩu đã được thay đổi", html)));
    }

    /** Thư thử cấu hình Gmail (chủ cửa hàng bấm), gửi và chờ kết quả. */
    public void guiThu(NguoiDung nd) {
        String html = doan("Chào " + nd.getHoTen() + ",")
                + doan("Đây là email thử: website HALU Perfume đã gửi được email qua Gmail lúc "
                + LocalDateTime.now().format(GIO_NGAY) + ".")
                + doan("Khách hàng sẽ nhận email đặt lại mật khẩu và thông báo đơn hàng từ địa chỉ này.");
        guiEmail.guiNgay(new ThuEmail(nd.getEmail(), "Email thử từ HALU Perfume", khung("Gửi email thành công", html)));
    }

    // ----- Lát 11: tài khoản nhân viên (S13) -----

    /**
     * Chủ cửa hàng vừa tạo tài khoản nhân viên. Thư không chứa mật khẩu: chủ cửa hàng đưa mật khẩu ban đầu trực tiếp,
     * nhân viên nên đổi sau lần đăng nhập đầu (hoặc dùng Quên mật khẩu).
     */
    public void taiKhoanNhanVienMoi(NguoiDung nd, String nguoiTao) {
        String html = doan("Chào " + nd.getHoTen() + ",")
                + doan(nguoiTao + " đã tạo cho bạn tài khoản " + nd.getVaiTro().ten() + " tại HALU Perfume.")
                + hop("Email đăng nhập: " + in(nd.getEmail()) + "<br>Vai trò: " + in(nd.getVaiTro().ten())
                + "<br>Mật khẩu ban đầu: chủ cửa hàng sẽ đưa trực tiếp cho bạn")
                + nut(frontendUrl + "/dang-nhap", "Đăng nhập")
                + doan("Sau lần đăng nhập đầu, hãy vào trang Tài khoản để đổi mật khẩu của riêng bạn. Nếu chưa nhận được mật khẩu,"
                + " bạn có thể dùng chức năng Quên mật khẩu ở trang đăng nhập.");
        guiEmail.guiSauKhiLuu(new ThuEmail(nd.getEmail(), "Tài khoản nhân viên HALU Perfume",
                khung("Chào mừng bạn đến với HALU Perfume", html)));
    }

    /** Vai trò tài khoản vừa được chủ cửa hàng đổi (có hiệu lực ngay, không cần đăng nhập lại). */
    public void vaiTroDaDoi(NguoiDung nd, VaiTro cu) {
        String html = doan("Chào " + nd.getHoTen() + ",")
                + doan("Vai trò tài khoản " + nd.getEmail() + " tại HALU Perfume vừa được đổi từ " + cu.ten()
                + " sang " + nd.getVaiTro().ten() + " lúc " + LocalDateTime.now().format(GIO_NGAY) + ".")
                + (nd.getVaiTro().laNhanVien()
                ? nut(frontendUrl + "/quan-tri", "Vào trang quản trị")
                : doan("Tài khoản không còn vào được trang quản trị; bạn vẫn mua hàng bình thường bằng tài khoản này."));
        guiEmail.guiSauKhiLuu(new ThuEmail(nd.getEmail(), "Vai trò tài khoản HALU Perfume đã thay đổi",
                khung("Vai trò tài khoản đã thay đổi", html)));
    }

    // ----- Đơn hàng -----

    /**
     * Báo cho khách trạng thái hiện tại của đơn (gọi sau khi đổi trạng thái).
     * lyDo: lý do hủy cho khách đọc (chỉ dùng khi đơn DA_HUY), có thể null.
     */
    public void baoDon(DonHang d, String lyDo) {
        NguoiDung khach = d.getNguoiDung();
        if (khach == null) {
            return;
        }
        ThanhToan tt = d.getThanhToan();
        String ma = d.getMaDon();
        String tieuDe;
        String dau;
        StringBuilder than = new StringBuilder(doan("Chào " + d.getNguoiNhan() + ","));
        switch (d.getTrangThai()) {
            case CHO_XAC_NHAN -> {
                tieuDe = "Đặt hàng thành công – đơn " + ma;
                dau = "Cảm ơn bạn đã đặt hàng!";
                if (tt.getPhuongThuc() == PhuongThuc.CHUYEN_KHOAN && tt.getTrangThai() == TrangThaiTT.CHUA_THANH_TOAN) {
                    than.append(doan("HALU Perfume đã nhận đơn " + ma + " và đang giữ hàng cho bạn. Vui lòng chuyển khoản"
                            + " để hoàn tất; cửa hàng xác nhận đơn ngay khi nhận được tiền."));
                    than.append(chuyenKhoan(tt));
                } else if (tt.getPhuongThuc().online() && tt.getTrangThai() == TrangThaiTT.CHUA_THANH_TOAN) {
                    // Lát 12: thường khách trả ngay sau khi đặt; email nhắc phòng khi khách bỏ dở trang thanh toán
                    than.append(doan("HALU Perfume đã nhận đơn " + ma + " và đang giữ hàng cho bạn. Đơn được xác nhận ngay khi"
                            + " bạn thanh toán xong qua " + tt.getPhuongThuc().ten() + "."));
                    than.append(hop("Số tiền: " + in(DinhDangTien.tu(tt.getSoTien()))
                            + (tt.getHanThanhToan() == null ? "" : "<br>Hạn thanh toán: "
                            + in(tt.getHanThanhToan().format(GIO_NGAY)) + " – quá hạn chưa thanh toán thì đơn tự hủy.")
                            + "<br>Chưa thanh toán xong? Mở đơn hàng và bấm \"Thanh toán\" để thử lại."));
                } else {
                    than.append(doan("HALU Perfume đã nhận đơn " + ma + ". Nhân viên sẽ xác nhận đơn sớm"
                            + " (có thể gọi điện tới số " + d.getSdtNhan() + "). Bạn thanh toán khi nhận hàng."));
                }
            }
            case DA_XAC_NHAN, DANG_DONG_GOI -> {
                tieuDe = "Đơn " + ma + " đã được xác nhận";
                dau = "Đơn hàng đã được xác nhận";
                if (tt.getPhuongThuc() != PhuongThuc.COD && tt.getTrangThai().daNhanTien()) {
                    than.append(doan("Cửa hàng đã nhận được thanh toán " + DinhDangTien.tu(tt.getSoTien())
                            + " cho đơn " + ma + "."));
                }
                than.append(doan(d.getKenh() == KenhBan.WEBSITE
                        ? "Đơn " + ma + " đã được xác nhận, kho đang chuẩn bị và đóng gói hàng cho bạn."
                        : "Đơn " + ma + " đã được nhân viên tạo và xác nhận, kho đang chuẩn bị hàng cho bạn."));
            }
            case DANG_GIAO -> {
                tieuDe = "Đơn " + ma + " đang được giao";
                dau = "Đơn hàng đang trên đường tới bạn";
                VanDon vd = d.getVanDon();
                StringBuilder h = new StringBuilder();
                if (vd != null) {
                    h.append("Đơn vị vận chuyển: ").append(in(vd.getDonVi())).append("<br>")
                            .append("Mã vận đơn: ").append(in(vd.getMaVanDon()));
                    if (vd.getTienThuHo() > 0) {
                        h.append("<br>Tiền cần trả khi nhận hàng: ").append(in(DinhDangTien.tu(vd.getTienThuHo())));
                    }
                }
                than.append(doan("Đơn " + ma + " đã được bàn giao cho đơn vị vận chuyển. Bạn để ý điện thoại "
                        + d.getSdtNhan() + " để nhận hàng nhé."));
                if (!h.isEmpty()) {
                    than.append(hop(h.toString()));
                }
            }
            case DA_GIAO, HOAN_TAT -> {
                boolean taiQuay = DatHangService.NHAN_TAI_QUAY.equals(d.getDiaChiGiao());
                tieuDe = taiQuay ? "Hóa đơn mua hàng tại HALU Perfume – " + ma : "Đơn " + ma + " đã giao thành công";
                dau = taiQuay ? "Cảm ơn bạn đã mua hàng tại cửa hàng" : "Giao hàng thành công";
                than.append(doan(taiQuay
                        ? "Đây là thông tin đơn " + ma + " bạn vừa mua tại cửa hàng."
                        : "Đơn " + ma + " đã được giao tới bạn. Cảm ơn bạn đã tin chọn HALU Perfume!"));
                than.append(doan("Sản phẩm có vấn đề (vỡ, sai mùi, giao nhầm)? Bạn gửi yêu cầu đổi trả ngay trên trang đơn hàng"
                        + " trong " + soNgayDoiTra + " ngày kể từ khi nhận hàng."));
            }
            case DA_HUY -> {
                tieuDe = "Đơn " + ma + " đã bị hủy";
                dau = "Đơn hàng đã bị hủy";
                than.append(doan("Đơn " + ma + " đã bị hủy và không được giao."));
                StringBuilder h = new StringBuilder("Lý do: ").append(e(lyDo == null || lyDo.isBlank()
                        ? "Cửa hàng hủy đơn" : lyDo));
                if (tt.getTrangThai().daNhanTien()) {
                    h.append("<br>Bạn đã thanh toán ").append(in(DinhDangTien.tu(tt.getSoTien())))
                            .append(": cửa hàng sẽ liên hệ để hoàn tiền cho bạn.");
                }
                than.append(hop(h.toString()));
            }
            default -> {
                return;
            }
        }
        than.append(tomTatDon(d));
        than.append(nut(frontendUrl + "/don-hang/" + ma, "Xem đơn hàng"));
        guiEmail.guiSauKhiLuu(new ThuEmail(khach.getEmail(), tieuDe, khung(dau, than.toString())));
    }

    /** Lát 12: tiền VNPay / MoMo về sau khi đơn đã bị hủy (quá hạn / khách hủy) – cửa hàng sẽ hoàn lại. */
    public void thanhToanSauKhiHuy(DonHang d) {
        NguoiDung khach = d.getNguoiDung();
        if (khach == null) {
            return;
        }
        ThanhToan tt = d.getThanhToan();
        String html = doan("Chào " + d.getNguoiNhan() + ",")
                + doan("HALU Perfume vừa nhận được thanh toán " + tt.getPhuongThuc().ten() + " cho đơn " + d.getMaDon()
                + ", nhưng đơn này đã bị hủy trước đó nên sẽ không được giao.")
                + hop("Số tiền đã nhận: " + in(DinhDangTien.tu(tt.getSoTien()))
                + (tt.getMaGiaoDich() == null ? "" : "<br>Mã giao dịch: " + in(tt.getMaGiaoDich()))
                + "<br>Cửa hàng sẽ hoàn lại toàn bộ số tiền qua " + e(tt.getPhuongThuc().ten()) + " sớm nhất.")
                + nut(frontendUrl + "/don-hang/" + d.getMaDon(), "Xem đơn hàng");
        guiEmail.guiSauKhiLuu(new ThuEmail(khach.getEmail(), "Đơn " + d.getMaDon() + " đã hủy – cửa hàng sẽ hoàn tiền",
                khung("Cửa hàng sẽ hoàn tiền cho bạn", html)));
    }

    /** Lát 9: cửa hàng đã chuyển trả tiền cho đơn bị hủy mà khách đã thanh toán. */
    public void daHoanTienDonHuy(DonHang d, long soTien, String ghiChu) {
        NguoiDung khach = d.getNguoiDung();
        if (khach == null) {
            return;
        }
        StringBuilder h = new StringBuilder("Số tiền hoàn: ").append(in(DinhDangTien.tu(soTien)));
        if (ghiChu != null && !ghiChu.isBlank()) {
            h.append("<br>Ghi chú / mã giao dịch: ").append(e(ghiChu.trim()));
        }
        String html = doan("Chào " + d.getNguoiNhan() + ",")
                + doan("Đơn " + d.getMaDon() + " đã bị hủy. HALU Perfume đã " + (d.getThanhToan().getPhuongThuc().online()
                ? "hoàn tiền qua " + d.getThanhToan().getPhuongThuc().ten() + " (tiền về thẻ / ví tùy ngân hàng, thường vài ngày làm việc)."
                : "chuyển trả lại tiền bạn đã thanh toán (thường về tài khoản trong 1–3 ngày làm việc, tùy ngân hàng)."))
                + hop(h.toString())
                + nut(frontendUrl + "/don-hang/" + d.getMaDon(), "Xem đơn hàng");
        guiEmail.guiSauKhiLuu(new ThuEmail(khach.getEmail(), "Đã hoàn tiền đơn " + d.getMaDon(),
                khung("Đã hoàn tiền cho bạn", html)));
    }

    // ----- Lát 9: đổi trả -----

    /**
     * Thư 1 – NV duyệt (DA_DUYET): báo yêu cầu được chấp nhận, hướng dẫn đóng gói và gửi hàng về
     * (hướng dẫn chung + lời nhắn riêng của nhân viên, nếu có).
     */
    public void doiTraDuocDuyet(YeuCauDoiTra y) {
        String ma = "#" + y.getId();
        String huongDan = "1. Để chai trong hộp gốc (nếu còn), giữ nguyên tem, seal và phụ kiện đi kèm.<br>"
                + "2. Quấn chai bằng màng xốp / giấy chống sốc, đặt trong thùng cứng, chèn kín để chai không xê dịch.<br>"
                + "3. Ghi mã yêu cầu " + in(ma) + " và mã đơn " + in(y.getDonHang().getMaDon()) + " lên ngoài kiện"
                + " (hoặc tờ giấy bỏ trong kiện).<br>"
                + "4. Gửi qua bưu cục / đơn vị vận chuyển bất kỳ tới địa chỉ bên dưới, chọn "
                + in("người nhận trả cước") + " – cửa hàng trả phí gửi hàng khi nhận kiện. Giữ lại biên nhận gửi hàng.";
        StringBuilder h = new StringBuilder(doan("Yêu cầu " + tenHinhThuc(y) + " " + ma + " cho đơn "
                + y.getDonHang().getMaDon() + " đã được cửa hàng duyệt. Vui lòng đóng gói và gửi các sản phẩm dưới đây về cửa hàng."));
        h.append(hop("Hướng dẫn đóng gói, gửi hàng:<br>" + huongDan));
        NoiNhanHangTraResponse noi = noiNhanHangTra.thongTin();
        h.append(hop(noi.daCauHinh()
                ? "Gửi về:<br>Người nhận: " + in(noi.nguoiNhan()) + "<br>Số điện thoại: " + in(noi.soDienThoai())
                + "<br>Địa chỉ: " + in(noi.diaChi())
                : "Vui lòng liên hệ cửa hàng (hotline / fanpage) để nhận địa chỉ gửi hàng về."));
        if (y.getPhanHoi() != null) {
            h.append(hop("Lời nhắn từ cửa hàng:<br>" + xuongDong(y.getPhanHoi())));
        }
        h.append(doan(y.getHinhThuc() == HinhThucDT.HOAN_TIEN
                ? "Khi nhận được hàng, kho kiểm tra rồi cửa hàng chuyển tiền hoàn vào tài khoản bạn đã cung cấp;"
                + " bạn sẽ nhận email khi tiền đã được chuyển."
                : "Khi nhận được hàng, kho kiểm tra rồi cửa hàng gửi hàng đổi cho bạn; theo dõi trên trang yêu cầu đổi trả."));
        guiDoiTra(y, "Yêu cầu đổi trả " + ma + " đã được duyệt – hướng dẫn gửi hàng", "Yêu cầu đổi trả đã được duyệt",
                h.toString());
    }

    /** Thư 2 – cửa hàng đã hoàn tiền (HOAN_TAT, hình thức HOAN_TIEN). */
    public void doiTraDaHoanTien(YeuCauDoiTra y) {
        StringBuilder hop = new StringBuilder("Số tiền hoàn: ").append(in(DinhDangTien.tu(y.getSoTienHoan())));
        if (y.getSoTaiKhoanNhan() != null) {
            hop.append("<br>Chuyển vào: ").append(e(y.getNganHangNhan())).append(" – tài khoản ")
                    .append(e(cheSoTaiKhoan(y.getSoTaiKhoanNhan()))).append(" (").append(e(y.getChuTaiKhoanNhan())).append(")");
        } else if (y.getAnhQrNhan() != null) {
            hop.append("<br>Chuyển vào: tài khoản trong mã QR bạn đã gửi");
        }
        if (y.getGhiChuHoanTat() != null) {
            hop.append("<br>Ghi chú / mã giao dịch: ").append(e(y.getGhiChuHoanTat()));
        }
        String h = doan("Cửa hàng đã nhận và kiểm tra hàng bạn gửi về, và đã hoàn tiền cho bạn"
                + " (thường về tài khoản trong 1–3 ngày làm việc, tùy ngân hàng).") + hop(hop.toString());
        guiDoiTra(y, "Đã hoàn tiền – yêu cầu đổi trả #" + y.getId(), "Cửa hàng đã hoàn tiền cho bạn", h);
    }

    /** Chỉ hiện 4 số cuối của số tài khoản trong thư. */
    private static String cheSoTaiKhoan(String soTk) {
        return soTk.length() <= 4 ? soTk : "****" + soTk.substring(soTk.length() - 4);
    }

    private void guiDoiTra(YeuCauDoiTra y, String tieuDe, String dau, String noiDung) {
        DonHang d = y.getDonHang();
        NguoiDung khach = d.getNguoiDung();
        if (khach == null) {
            return;
        }
        String html = doan("Chào " + d.getNguoiNhan() + ",") + noiDung + tomTatDoiTra(y)
                + nut(frontendUrl + "/doi-tra/" + y.getId(), "Xem yêu cầu đổi trả");
        guiEmail.guiSauKhiLuu(new ThuEmail(khach.getEmail(), tieuDe, khung(dau, html)));
    }

    /** Thoát HTML rồi giữ xuống dòng của lời nhắn nhân viên. */
    private static String xuongDong(String s) {
        return e(s).replace("\n", "<br>");
    }

    private static String tenHinhThuc(YeuCauDoiTra y) {
        return y.getHinhThuc() == HinhThucDT.HOAN_TIEN ? "trả hàng hoàn tiền" : "đổi hàng";
    }

    private static String tomTatDoiTra(YeuCauDoiTra y) {
        StringBuilder b = new StringBuilder("Sản phẩm:<br>");
        for (MucDoiTra m : y.getDanhSachMuc()) {
            MucDonHang md = m.getMucDonHang();
            b.append("• ").append(e(md.getTenSanPham())).append(" ").append(md.getDungTichMl()).append("ml × ")
                    .append(m.getSoLuong()).append("<br>");
        }
        b.append("Lý do: ").append(e(y.getLyDo()));
        return hop(b.toString());
    }

    private String chuyenKhoan(ThanhToan tt) {
        ChuyenKhoanResponse ck = vietQR.taoThongTin(tt);
        StringBuilder h = new StringBuilder();
        h.append("Số tiền: ").append(in(DinhDangTien.tu(ck.soTien()))).append("<br>")
                .append("Nội dung chuyển khoản: ").append(in(ck.noiDung())).append(" (ghi đúng để cửa hàng nhận ra đơn)<br>");
        if (ck.daCauHinh()) {
            h.append("Ngân hàng: ").append(e(ck.nganHang())).append("<br>")
                    .append("Số tài khoản: ").append(in(ck.soTaiKhoan())).append("<br>")
                    .append("Chủ tài khoản: ").append(e(ck.chuTaiKhoan())).append("<br>");
        } else {
            h.append("Vui lòng liên hệ cửa hàng để nhận số tài khoản.<br>");
        }
        if (ck.hanThanhToan() != null) {
            h.append("Hạn chuyển khoản: ").append(in(ck.hanThanhToan().format(GIO_NGAY)))
                    .append(" – quá hạn chưa nhận được tiền thì đơn tự hủy.");
        }
        if (ck.daCauHinh() && ck.qrUrl() != null) {
            h.append("<br><img src=\"").append(e(ck.qrUrl()))
                    .append("\" alt=\"Mã QR chuyển khoản\" width=\"240\" style=\"margin-top:8px;max-width:100%\">");
        }
        return hop(h.toString());
    }

    /** Bảng sản phẩm + tiền + người nhận. */
    private static String tomTatDon(DonHang d) {
        StringBuilder b = new StringBuilder();
        String o = "padding:8px;border-bottom:1px solid #eee;";
        b.append("<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"border-collapse:collapse;margin:8px 0 16px;font-size:14px\">")
                .append("<tr style=\"background:#faf8fb\"><th align=\"left\" style=\"").append(o).append("\">Sản phẩm</th>")
                .append("<th align=\"center\" style=\"").append(o).append("\">SL</th>")
                .append("<th align=\"right\" style=\"").append(o).append("\">Thành tiền</th></tr>");
        for (MucDonHang m : d.getDanhSachMuc()) {
            b.append("<tr><td style=\"").append(o).append("\">").append(e(m.getTenSanPham())).append(" ")
                    .append(m.getDungTichMl()).append("ml<br><span style=\"color:#777;font-size:12px\">")
                    .append(e(DinhDangTien.tu(m.getDonGia()))).append("</span></td>")
                    .append("<td align=\"center\" style=\"").append(o).append("\">").append(m.getSoLuong()).append("</td>")
                    .append("<td align=\"right\" style=\"").append(o).append("\">").append(e(DinhDangTien.tu(m.thanhTien())))
                    .append("</td></tr>");
        }
        dongTien(b, "Tạm tính", DinhDangTien.tu(d.getTamTinh()), false);
        dongTien(b, "Phí giao hàng", d.getPhiShip() == 0 ? "Miễn phí" : DinhDangTien.tu(d.getPhiShip()), false);
        if (d.getGiamGia() > 0) {
            dongTien(b, "Giảm giá" + (d.getMaGiamGia() == null ? "" : " (" + d.getMaGiamGia().getMa() + ")"),
                    "−" + DinhDangTien.tu(d.getGiamGia()), false);
        }
        dongTien(b, "Tổng cộng", DinhDangTien.tu(d.getTongTien()), true);
        b.append("</table>");
        String phuongThuc = switch (d.getThanhToan().getPhuongThuc()) {
            case COD -> DatHangService.NHAN_TAI_QUAY.equals(d.getDiaChiGiao()) ? "Tiền mặt" : "Thanh toán khi nhận hàng (COD)";
            case CHUYEN_KHOAN -> "Chuyển khoản";
            case VNPAY -> "VNPay";
            case MOMO -> "MoMo";
        };
        b.append(hop("Người nhận: " + in(d.getNguoiNhan()) + " · " + e(d.getSdtNhan()) + "<br>"
                + "Địa chỉ: " + e(d.getDiaChiGiao()) + "<br>"
                + "Thanh toán: " + e(phuongThuc) + "<br>"
                + "Ngày đặt: " + e(d.getNgayDat().format(GIO_NGAY))));
        return b.toString();
    }

    private static void dongTien(StringBuilder b, String nhan, String giaTri, boolean dam) {
        String w = dam ? "font-weight:bold;font-size:15px;" : "";
        b.append("<tr><td colspan=\"2\" align=\"right\" style=\"padding:6px 8px;").append(w).append("\">").append(e(nhan))
                .append("</td><td align=\"right\" style=\"padding:6px 8px;").append(w).append("\">").append(e(giaTri))
                .append("</td></tr>");
    }
}
