package com.halu.perfume.integration.storage;

import com.halu.perfume.exception.NghiepVuException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Lưu ảnh tải lên vào thư mục app.upload.dir (mặc định backend/uploads), trả về đường dẫn /uploads/...
 * Chỉ nhận JPEG, PNG, WEBP (kiểm tra nội dung file, không tin phần đuôi tên).
 * Nếu giao dịch CSDL bị hủy thì tự xóa file vừa lưu; xóa ảnh thì xóa file sau khi CSDL lưu xong.
 */
@Slf4j
@Component
public class LuuTruAnh {

    public static final String TIEN_TO_URL = "/uploads/";

    private final Path thuMucGoc;

    public LuuTruAnh(@Value("${app.upload.dir:uploads}") String thuMuc) {
        this.thuMucGoc = Path.of(thuMuc).toAbsolutePath().normalize();
        try {
            Files.createDirectories(thuMucGoc);
        } catch (IOException e) {
            throw new IllegalStateException("Không tạo được thư mục ảnh " + thuMucGoc, e);
        }
    }

    public Path getThuMucGoc() {
        return thuMucGoc;
    }

    /**
     * @param nhom thư mục con, ví dụ "san-pham", "thuong-hieu"
     * @param truong tên ô để gắn lỗi (ví dụ "tep")
     */
    public String luu(MultipartFile tep, String nhom, String truong) {
        if (tep == null || tep.isEmpty()) {
            throw NghiepVuException.khongHopLe(truong, "Chưa chọn ảnh");
        }
        String duoi = doanDuoi(tep, truong);
        String ten = UUID.randomUUID().toString().replace("-", "") + "." + duoi;
        Path thuMuc = thuMucGoc.resolve(nhom).normalize();
        Path dich = thuMuc.resolve(ten);
        try {
            Files.createDirectories(thuMuc);
            try (InputStream in = tep.getInputStream()) {
                Files.copy(in, dich);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Không lưu được ảnh vào " + dich, e);
        }
        String url = TIEN_TO_URL + nhom + "/" + ten;
        xoaKhiHuyGiaoDich(url);
        return url;
    }

    /** Xóa các file ảnh sau khi giao dịch CSDL lưu thành công (gọi trong @Transactional). */
    public void xoaSauKhiLuu(Collection<String> urls) {
        List<String> danhSach = urls.stream().filter(u -> u != null && u.startsWith(TIEN_TO_URL)).toList();
        if (danhSach.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            danhSach.forEach(this::xoaFile);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                danhSach.forEach(LuuTruAnh.this::xoaFile);
            }
        });
    }

    private void xoaKhiHuyGiaoDich(String url) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    xoaFile(url);
                }
            }
        });
    }

    private void xoaFile(String url) {
        Path file = thuMucGoc.resolve(url.substring(TIEN_TO_URL.length())).normalize();
        if (!file.startsWith(thuMucGoc)) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Không xóa được file ảnh {}: {}", file, e.getMessage());
        }
    }

    /** Nhận dạng ảnh qua vài byte đầu file. */
    private static String doanDuoi(MultipartFile tep, String truong) {
        byte[] dau = new byte[12];
        int doc;
        try (InputStream in = tep.getInputStream()) {
            doc = in.readNBytes(dau, 0, dau.length);
        } catch (IOException e) {
            throw NghiepVuException.khongHopLe(truong, "Không đọc được file ảnh");
        }
        if (doc >= 3 && (dau[0] & 0xFF) == 0xFF && (dau[1] & 0xFF) == 0xD8 && (dau[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (doc >= 8 && (dau[0] & 0xFF) == 0x89 && dau[1] == 'P' && dau[2] == 'N' && dau[3] == 'G') {
            return "png";
        }
        if (doc >= 12 && dau[0] == 'R' && dau[1] == 'I' && dau[2] == 'F' && dau[3] == 'F'
                && dau[8] == 'W' && dau[9] == 'E' && dau[10] == 'B' && dau[11] == 'P') {
            return "webp";
        }
        throw NghiepVuException.khongHopLe(truong, "Chỉ nhận ảnh JPG, PNG hoặc WEBP");
    }
}
