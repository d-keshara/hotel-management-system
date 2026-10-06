package com.Reservation.Hotel.payment;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Demo gateway - no real money moves. It behaves like a real test environment:
 * <ul>
 *   <li>4000 0000 0000 0002 - declined by the issuer</li>
 *   <li>4000 0000 0000 9995 - declined, insufficient funds</li>
 *   <li>any other valid card (e.g. 4242 4242 4242 4242) - approved</li>
 * </ul>
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    @Override
    public ChargeResult charge(CardDetails card, double amount, String currency, String description) {
        String txn = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        if (amount <= 0) return new ChargeResult(false, txn, "Nothing to pay.");
        return switch (card.getNumber()) {
            case "4000000000000002" -> new ChargeResult(false, txn, "Your card was declined by the bank.");
            case "4000000000009995" -> new ChargeResult(false, txn, "Insufficient funds on this card.");
            default -> new ChargeResult(true, txn, null);
        };
    }
}
