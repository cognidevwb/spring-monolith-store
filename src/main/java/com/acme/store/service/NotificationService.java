package com.acme.store.service;

import com.acme.store.model.Order;
import com.acme.store.model.Shipment;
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

    /** Called directly by the shipping context on dispatch. */
    public void sendShipmentUpdate(Shipment shipment, String email) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(email);
        msg.setSubject("Order " + shipment.getOrder().getId() + " shipped");
        msg.setText("Your order is on its way with " + shipment.getCarrier()
            + ". Tracking number: " + shipment.getTrackingNumber());
        mail.send(msg);
        log.info("sent shipment update for shipment {} to {}", shipment.getId(), email);
    }

    /** Called by batch jobs (e.g. the nightly low-stock sweep) to reach ops. */
    public void sendOpsAlert(String toAddress, String subject, String body) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(toAddress);
        msg.setSubject(subject);
        msg.setText(body);
        mail.send(msg);
        log.info("sent ops alert '{}' to {}", subject, toAddress);
    }
}
