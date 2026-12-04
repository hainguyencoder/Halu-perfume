package com.halu.perfume.exception;

import com.halu.perfume.dto.response.LoiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mọi lỗi ném ra từ controller / service đều trả về dạng LoiResponse.
 * Lỗi 401/403 xảy ra trước khi vào controller (ở bộ lọc bảo mật) do security.JsonLoiBaoMat xử lý.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NghiepVuException.class)
    public ResponseEntity<LoiResponse> nghiepVu(NghiepVuException e) {
        return ResponseEntity.status(e.getTrangThai()).body(new LoiResponse(e.getMessage(), e.getChiTiet()));
    }

    /** Lát 1 nâng cấp bảo mật: thử quá nhiều lần → 429, kèm Retry-After (giây). */
    @ExceptionHandler(QuaNhieuYeuCauException.class)
    public ResponseEntity<LoiResponse> quaNhieuYeuCau(QuaNhieuYeuCauException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.getSoGiayCho()))
                .body(new LoiResponse(e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<LoiResponse> duLieuKhongHopLe(MethodArgumentNotValidException e) {
        Map<String, String> chiTiet = new LinkedHashMap<>();
        for (FieldError loi : e.getBindingResult().getFieldErrors()) {
            chiTiet.putIfAbsent(loi.getField(), loi.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(new LoiResponse("Dữ liệu nhập chưa hợp lệ", chiTiet));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<LoiResponse> saiDinhDang(Exception e) {
        return ResponseEntity.badRequest().body(new LoiResponse("Dữ liệu gửi lên không đúng định dạng"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<LoiResponse> anhQuaLon(MaxUploadSizeExceededException e) {
        return ResponseEntity.badRequest().body(new LoiResponse("Ảnh quá lớn: mỗi ảnh tối đa 5MB, mỗi lần tải tối đa 20MB",
                Map.of("tep", "Ảnh quá lớn (tối đa 5MB mỗi ảnh)")));
    }

    @ExceptionHandler({MultipartException.class, MissingServletRequestPartException.class})
    public ResponseEntity<LoiResponse> thieuTep(Exception e) {
        return ResponseEntity.badRequest().body(new LoiResponse("Chưa chọn ảnh hoặc dữ liệu tải lên bị lỗi",
                Map.of("tep", "Chưa chọn ảnh")));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<LoiResponse> thieuThamSo(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest().body(new LoiResponse("Thiếu thông tin " + e.getParameterName()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<LoiResponse> trungDuLieu(DataIntegrityViolationException e) {
        log.warn("Vi phạm ràng buộc CSDL: {}", e.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new LoiResponse("Dữ liệu bị trùng hoặc đang được sử dụng"));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<LoiResponse> chuaDangNhap(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new LoiResponse("Bạn cần đăng nhập"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<LoiResponse> khongCoQuyen(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new LoiResponse("Bạn không có quyền thực hiện thao tác này"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<LoiResponse> khongTimThayDuongDan(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new LoiResponse("Không tìm thấy đường dẫn"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<LoiResponse> saiPhuongThuc(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(new LoiResponse("Phương thức không được hỗ trợ"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<LoiResponse> loiHeThong(Exception e) {
        log.error("Lỗi không mong muốn", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new LoiResponse("Lỗi hệ thống, vui lòng thử lại sau"));
    }
}
