package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.PaymentController;
import com.spring2025.vietchefs.services.impl.PaypalService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentControllerTest {
    @Test
    void usesConfiguredOriginForBookingAndWalletCallbacks() {
        BigDecimal amount = new BigDecimal("5.00");
        String success = "https://payments.example.test/api/v1/payment/success";
        String cancel = "https://payments.example.test/api/v1/payment/cancel";

        PaypalService paypal = mock(PaypalService.class);
        when(paypal.createPayment(amount, "USD", 12L, success, cancel)).thenReturn(Mono.just("booking checkout"));
        when(paypal.depositToWallet(34L, amount, "USD", success, cancel)).thenReturn(Mono.just("wallet checkout"));
        when(paypal.depositToWallet(35L, amount, "USD", success + "?returnToApp=true", cancel + "?returnToApp=true"))
                .thenReturn(Mono.just("wallet checkout"));

        PaymentController controller = new PaymentController(paypal, "https://payments.example.test/");
        assertEquals("booking checkout", controller.createPayment(amount, "USD", 12L).block().getBody());
        assertEquals("wallet checkout", controller.depositToWallet(34L, amount, false).block());
        assertEquals("wallet checkout", controller.depositToWallet(35L, amount, true).block());
    }

    @Test
    void offersTheAppWalletLinkAfterCheckoutAndDoesNotAutoOpenOnCaptureFailure() {
        PaypalService paypal = mock(PaypalService.class);
        when(paypal.completeDeposit("paid")).thenReturn(Mono.empty());
        when(paypal.completeDeposit("pending")).thenReturn(Mono.error(new IllegalStateException("not captured")));
        when(paypal.cancelPayment("canceled")).thenReturn(Mono.just("Thanh toán đã bị hủy"));
        PaymentController controller = new PaymentController(paypal, "https://payments.example.test");
        String walletLink = "vietchef:///screen/wallet?fromPayPal=1";

        var paid = controller.capturePayment("paid", true).block();
        assertEquals(HttpStatus.OK, paid.getStatusCode());
        assertTrue(paid.getBody().contains("http-equiv=\"refresh\""));
        assertTrue(paid.getBody().contains("href=\"" + walletLink + "\""));
        assertEquals("Thanh toán thành công", controller.capturePayment("paid", false).block().getBody());

        var canceled = controller.cancelPayment("canceled", true).block();
        assertTrue(canceled.getBody().contains("Đã hủy thanh toán"));
        assertTrue(canceled.getBody().contains(walletLink));

        var failed = controller.capturePayment("pending", true).block();
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, failed.getStatusCode());
        assertFalse(failed.getBody().contains("http-equiv=\"refresh\""));
        assertTrue(failed.getBody().contains("href=\"" + walletLink + "\""));
    }
}
