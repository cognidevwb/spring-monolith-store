package com.acme.store.service;

import com.acme.store.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Stateless: owns no tables. Sends an order-confirmation email. In the
 * monolith this is called inline at the end of checkout; after split it
 * is the obvious leaf to extract first — an async consumer of an
 * "order placed" event, never on the checkout critical path.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mail;

    public NotificationService(JavaMailSender mail) {
        this.mail = mail;
    }

    public void sendOrderConfirmation(Order order, String email) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(email);
        msg.setSubject("Order " + order.getId() + " confirmed");
        msg.setText("Thanks! Your order of " + order.getTotalAmount() + " is confirmed.");
        mail.send(msg);
        log.info("sent confirmation for order {} to {}", order.getId(), email);
    }
}
