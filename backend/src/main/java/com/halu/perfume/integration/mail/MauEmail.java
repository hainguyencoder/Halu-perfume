package com.halu.perfume.integration.mail;

/**
 * Khung HTML chung cho mọi email (style viết thẳng vào thẻ vì Gmail bỏ thẻ &lt;style&gt; ngoài).
 * Mọi chữ lấy từ dữ liệu (tên khách, địa chỉ, lý do…) phải qua e() để không chèn được HTML.
 */
public final class MauEmail {

    private static final String MAU_CHINH = "#7a4b8c";

    private MauEmail() {
    }

    /** Thoát ký tự HTML. */
    public static String e(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '&' -> b.append("&amp;");
                case '"' -> b.append("&quot;");
                case '\'' -> b.append("&#39;");
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    /** Bọc nội dung (đã là HTML) vào khung có tên cửa hàng ở đầu, chân thư ở cuối. */
    public static String khung(String tieuDe, String noiDungHtml) {
        return """
                <!doctype html><html><body style="margin:0;padding:0;background:#f4f1f6;font-family:Arial,Helvetica,sans-serif;color:#222">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background:#f4f1f6;padding:24px 0">
                <tr><td align="center">
                <table role="presentation" width="600" cellspacing="0" cellpadding="0" style="max-width:600px;width:100%%;background:#fff;border-radius:8px;overflow:hidden">
                <tr><td style="background:%s;color:#fff;padding:18px 24px;font-size:20px;font-weight:bold;letter-spacing:1px">HALU Perfume</td></tr>
                <tr><td style="padding:24px">
                <h1 style="font-size:20px;margin:0 0 16px">%s</h1>
                %s
                </td></tr>
                <tr><td style="padding:16px 24px;background:#faf8fb;color:#777;font-size:12px;line-height:1.5">
                Email tự động từ HALU Perfume, vui lòng không trả lời thư này.<br>
                Cần hỗ trợ? Liên hệ cửa hàng qua hotline hoặc fanpage.
                </td></tr>
                </table></td></tr></table></body></html>
                """.formatted(MAU_CHINH, e(tieuDe), noiDungHtml);
    }

    /** Đoạn văn; chữ đã được thoát HTML. */
    public static String doan(String chu) {
        return "<p style=\"margin:0 0 12px;line-height:1.6\">" + e(chu) + "</p>";
    }

    /** Đoạn văn chứa HTML có sẵn (người gọi tự thoát phần dữ liệu). */
    public static String doanHtml(String html) {
        return "<p style=\"margin:0 0 12px;line-height:1.6\">" + html + "</p>";
    }

    /** Hộp nổi bật (thông tin chuyển khoản, lý do hủy…), nội dung là HTML. */
    public static String hop(String html) {
        return "<div style=\"background:#faf6fc;border-left:4px solid " + MAU_CHINH
                + ";padding:12px 16px;margin:0 0 16px;line-height:1.7\">" + html + "</div>";
    }

    public static String nut(String link, String chu) {
        return "<p style=\"margin:20px 0\"><a href=\"" + e(link) + "\" style=\"background:" + MAU_CHINH
                + ";color:#fff;text-decoration:none;padding:12px 22px;border-radius:6px;display:inline-block;font-weight:bold\">"
                + e(chu) + "</a></p>";
    }

    public static String in(String s) {
        return "<strong>" + e(s) + "</strong>";
    }
}
