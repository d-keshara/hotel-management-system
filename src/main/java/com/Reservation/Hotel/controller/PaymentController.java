package com.Reservation.Hotel.controller;

import com.Reservation.Hotel.model.Booking;
import com.Reservation.Hotel.model.Payment;
import com.Reservation.Hotel.payment.CardDetails;
import com.Reservation.Hotel.payment.PaymentService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

/** Checkout page for paying bookings online by card (Phase 13.1). */
@Controller
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/checkout")
    public String checkout(@RequestParam(value = "bookingIds", required = false) List<Long> bookingIds,
                           Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
        List<Booking> bookings = paymentService.payableBookings(bookingIds, authentication.getName());
        if (bookings.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "There is nothing to pay for those bookings.");
            return "redirect:/bookings";
        }
        model.addAttribute("bookings", bookings);
        model.addAttribute("total", PaymentService.total(bookings));
        model.addAttribute("attemptsLeft", paymentService.attemptsLeft(authentication.getName()));
        return "payments/checkout";
    }

    @PostMapping("/checkout")
    public String pay(@RequestParam("bookingIds") List<Long> bookingIds,
                      @RequestParam("cardHolder") String cardHolder,
                      @RequestParam("cardNumber") String cardNumber,
                      @RequestParam("expiry") String expiry,
                      @RequestParam("cvv") String cvv,
                      Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
        List<Booking> bookings = paymentService.payableBookings(bookingIds, authentication.getName());
        if (bookings.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Those bookings no longer need payment.");
            return "redirect:/bookings";
        }
        CardDetails card = new CardDetails(cardHolder, cardNumber, expiry, cvv);
        PaymentService.PaymentOutcome outcome = paymentService.pay(bookings, card, authentication.getName());
        if (!outcome.success()) {
            // Show the form again; the card number and CVV are deliberately not sent back to the page
            model.addAttribute("bookings", bookings);
            model.addAttribute("total", PaymentService.total(bookings));
            model.addAttribute("errorMessage", outcome.message());
            model.addAttribute("cardHolder", cardHolder);
            model.addAttribute("attemptsLeft", paymentService.attemptsLeft(authentication.getName()));
            // Highlight the field the problem belongs to (card number and CVV are never sent back)
            CardDetails.Problem problem = card.problem(YearMonth.now());
            if (problem != null) model.addAttribute("errorField", problem.field());
            return "payments/checkout";
        }
        return "redirect:/payments/" + outcome.payment().getTransactionId();
    }

    /** Payment receipt (only for the guest who paid). */
    @GetMapping("/{transactionId:TXN-[A-Z0-9]+}")
    public String receipt(@PathVariable String transactionId, Authentication authentication, Model model,
                          RedirectAttributes redirectAttributes) {
        Payment payment = paymentService.findByTransactionId(transactionId);
        if (payment == null || !payment.getUsername().equals(authentication.getName()) || !Payment.SUCCEEDED.equals(payment.getStatus())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Receipt not found.");
            return "redirect:/bookings";
        }
        model.addAttribute("payment", payment);
        model.addAttribute("references", List.of(payment.getBookingReferences().split(",")).stream()
                .map(String::trim).collect(Collectors.toList()));
        return "payments/receipt";
    }
}
