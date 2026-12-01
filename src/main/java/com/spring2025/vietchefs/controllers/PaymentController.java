package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.services.impl.PaypalService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/payment")
public class PaymentController {

    private static final String WALLET_APP_URL = "vietchef:///screen/wallet?fromPayPal=1";
    private static final String APP_CALLBACK_QUERY = "?returnToApp=true";
    private final PaypalService paypalService;
    private final String returnUrl;
    private final String cancelUrl;

    public PaymentController(PaypalService paypalService, @Value("${paypal.callback-origin}") String callbackOrigin) {
        this.paypalService = paypalService;
        String callbackBase = callbackOrigin.strip().replaceAll("/+$", "") + "/api/v1/payment";
        this.returnUrl = callbackBase + "/success";
        this.cancelUrl = callbackBase + "/cancel";
    }

    // Tạo thanh toán
    @PostMapping("/create")
    public Mono<ResponseEntity<String>> createPayment(
            @RequestParam BigDecimal amount,
            @RequestParam String currency,
            @RequestParam Long bookingId) {

        return paypalService.createPayment(amount, currency, bookingId, returnUrl, cancelUrl)
                .map(ResponseEntity::ok)
                .onErrorResume(e -> Mono.just(ResponseEntity.status(500).body("Error: " + e.getMessage())));
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PostMapping("/deposit")
    public Mono<String> depositToWallet(@RequestParam Long walletId,
                                        @RequestParam BigDecimal amount,
                                        @RequestParam(defaultValue = "false") boolean returnToApp) {
        String query = returnToApp ? APP_CALLBACK_QUERY : "";
        String currency = "USD";
        return paypalService.depositToWallet(walletId, amount, currency, returnUrl + query, cancelUrl + query);
    }
    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CHEF', 'ADMIN')")
    @PostMapping("/withdrawal")
    public Mono<String> withdrawalWallet(@RequestParam Long walletId,
                                        @RequestParam BigDecimal amount) {
        String currency = "USD";
        String note ="From VietChef with love.";
        return paypalService.createPayout(walletId, amount, currency,note);
    }

    // Hoàn tất thanh toán
    @GetMapping("/success")
    public Mono<ResponseEntity<String>> capturePayment(@RequestParam("token") String orderId,
                                                        @RequestParam(defaultValue = "false") boolean returnToApp) {
        return paypalService.completeDeposit(orderId)
                .then(Mono.fromSupplier(() -> returnToApp
                        ? walletReturnPage(HttpStatus.OK, "Nạp tiền thành công")
                        : ResponseEntity.ok("Thanh toán thành công")))
                .onErrorResume(e -> Mono.just(returnToApp
                        ? walletReturnPage(HttpStatus.INTERNAL_SERVER_ERROR, "Chưa xác nhận được giao dịch. Vui lòng kiểm tra lịch sử trong Ví.")
                        : ResponseEntity.status(500).body("Error: " + e.getMessage())));
    }

    @GetMapping("/cancel")
    public Mono<ResponseEntity<String>> cancelPayment(@RequestParam("token") String orderId,
                                                        @RequestParam(defaultValue = "false") boolean returnToApp) {
        return paypalService.cancelPayment(orderId)
                .map(message -> returnToApp
                        ? walletReturnPage(HttpStatus.OK, "Đã hủy thanh toán")
                        : ResponseEntity.ok(message))
                .onErrorResume(e -> Mono.just(returnToApp
                        ? walletReturnPage(HttpStatus.BAD_REQUEST, "Chưa xác nhận được trạng thái hủy. Vui lòng kiểm tra lịch sử trong Ví.")
                        : ResponseEntity.badRequest().body(e.getMessage())));
    }

    private ResponseEntity<String> walletReturnPage(HttpStatus status, String message) {
        String redirect = status.is2xxSuccessful()
                ? "<meta http-equiv=\"refresh\" content=\"0;url=" + WALLET_APP_URL + "\">"
                : "";
        String page = """
                <!doctype html>
                <html lang="vi"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width,initial-scale=1">
                <title>VietChef</title>%s</head>
                <body><main><h1>%s</h1><p><a href="%s">Mở Ví VietChef</a></p></main></body></html>
                """.formatted(redirect, message, WALLET_APP_URL);
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .header("Referrer-Policy", "no-referrer")
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(page);
    }

    // Hoàn tiền

    @PostMapping("/refund")
    public Mono<ResponseEntity<String>> refundPayment(
            @RequestParam String transactionId,
            @RequestParam BigDecimal amount,
            @RequestParam String currency) {
        return paypalService.refundPayment(transactionId, amount, currency)
                .then(Mono.just(ResponseEntity.ok("Hoàn tiền thành công")))
                .onErrorResume(e -> Mono.just(ResponseEntity.status(500).body("Error: " + e.getMessage())));
    }

    // Chi trả
//    @PostMapping("/payout")
//    public Mono<ResponseEntity<String>> createPayout(
//            @RequestParam String receiverEmail,
//            @RequestParam BigDecimal amount,
//            @RequestParam String currency,
//            @RequestParam String note) {
//        return paypalService.createPayout(receiverEmail, amount, currency, note)
//                .then(Mono.just(ResponseEntity.ok("Chi trả thành công")))
//                .onErrorResume(e -> Mono.just(ResponseEntity.status(500).body("Error: " + e.getMessage())));
//    }
}
