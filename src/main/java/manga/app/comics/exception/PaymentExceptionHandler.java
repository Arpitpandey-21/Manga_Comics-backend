package manga.app.comics.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PaymentExceptionHandler {

    @ExceptionHandler(LoginRequiredException.class)
    public ResponseEntity<Map<String, Object>> handleLoginRequired(LoginRequiredException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", "LOGIN_REQUIRED");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(PaymentRequiredException.class)
    public ResponseEntity<Map<String, Object>> handlePaymentRequired(PaymentRequiredException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", "PAYMENT_REQUIRED");
        body.put("mangaId", ex.getMangaId());
        body.put("freeChapterLimit", ex.getFreeChapterLimit());
        body.put("unlockPriceInr", ex.getUnlockPriceInr());
        body.put("upiId", ex.getUpiId());
        body.put("payeeName", ex.getPayeeName());
        body.put("pending", ex.isPending());
        body.put("pendingUtr", ex.getPendingUtr());
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(body);
    }

    @ExceptionHandler(PaymentApiException.class)
    public ResponseEntity<Map<String, Object>> handlePaymentApiException(PaymentApiException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", ex.getCode());
        body.put("message", ex.getMessage());
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", "BAD_REQUEST");
        body.put("message", "Invalid or malformed JSON request body");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
