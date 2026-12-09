package com.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class ErrorTestController {

    private static final Logger log = LoggerFactory.getLogger(ErrorTestController.class);

    @GetMapping("/error")
    public String triggerError() {
        try {
            String value = null;
            return String.valueOf(value.length());
        } catch (Exception ex) {
            log.error("Loi xay ra khi xu ly endpoint /api/test/error", ex);
            throw new IllegalStateException("Khong the xu ly du lieu null", ex);
        }
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity> handleIllegalState(IllegalStateException ex) {
        log.error("Bat duoc IllegalStateException trong controller", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "status", "500",
                        "error", ex.getMessage()
                ));
    }
}
