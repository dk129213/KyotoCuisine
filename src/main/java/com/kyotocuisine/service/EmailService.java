package com.kyotocuisine.service;

import jakarta.annotation.PostConstruct;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class EmailService {
    private final JavaMailSender mailSender;
    private final String fromAddress;

    // Background email sender.
    private final ExecutorService emailExecutor = Executors.newFixedThreadPool(2);

    public EmailService(JavaMailSender mailSender,
                        org.springframework.core.env.Environment env) {
        this.mailSender = mailSender;
        this.fromAddress = env.getProperty("spring.mail.username", "");
    }

    @PostConstruct
    public void logStartup() {
        if (fromAddress == null || fromAddress.isEmpty()) {
            System.out.println("[EmailService] Gmail credentials NOT configured - emails will be skipped");
        } else {
            System.out.println("[EmailService] Ready - sending emails from " + fromAddress);
        }
    }

    public void sendOrderConfirmation(String toEmail, int orderId, String totalAmount) {
        if (skip(toEmail)) return;
        emailExecutor.submit(() -> {
            try {
                String body =
                    "<div style='font-family:Georgia,serif;font-size:11px;letter-spacing:0.28em;text-transform:uppercase;color:#5a544a;margin-bottom:14px;'>Order confirmation</div>" +
                    "<h1 style='font-family:Georgia,serif;font-size:36px;font-weight:300;line-height:1.1;margin:0 0 18px;color:#0f0e0c;'>Thank you for your <em style='font-style:italic;'>order</em>.</h1>" +
                    "<p style='font-family:Georgia,serif;font-style:italic;font-size:16px;line-height:1.6;color:#221f1a;margin:0 0 28px;'>Your order is in our kitchen now. The chef will move it through preparation and notify you as it advances.</p>" +
                    detailRow("Order", "#" + orderId) +
                    detailRow("Total", "&euro;" + totalAmount + " <span style='font-family:Courier New,monospace;font-size:10px;letter-spacing:0.18em;color:#8a8274;text-transform:uppercase;'>tax included</span>") +
                    "<p style='font-family:Georgia,serif;font-style:italic;font-size:15px;line-height:1.6;color:#5a544a;margin:32px 0 0;'>Chef Tanaka thanks you for choosing Kyoto Cuisine.</p>";
                send(toEmail, "Kyoto Cuisine - Order #" + orderId + " Confirmed", wrap(body));
                System.out.println("[EmailService] Order email sent to " + toEmail);
            } catch (Exception e) {
                System.err.println("[EmailService] FAILED to send order email to " + toEmail + ": " + e.getMessage());
            }
        });
    }

    public void sendReservationConfirmation(String toEmail, int reservationId, String date, String time, int guests, String tableLabel) {
        if (skip(toEmail)) return;
        emailExecutor.submit(() -> {
            try {
                String body =
                    "<div style='font-family:Georgia,serif;font-size:11px;letter-spacing:0.28em;text-transform:uppercase;color:#5a544a;margin-bottom:14px;'>Reservation confirmed</div>" +
                    "<h1 style='font-family:Georgia,serif;font-size:36px;font-weight:300;line-height:1.1;margin:0 0 18px;color:#0f0e0c;'>Your seat is <em style='font-style:italic;'>held</em>.</h1>" +
                    "<p style='font-family:Georgia,serif;font-style:italic;font-size:16px;line-height:1.6;color:#221f1a;margin:0 0 28px;'>We look forward to welcoming you. Below are the details on file. If you need to cancel or modify, please contact us.</p>" +
                    detailRow("Reservation", "#" + reservationId) +
                    detailRow("Date", date) +
                    detailRow("Time", time) +
                    detailRow("Guests", String.valueOf(guests)) +
                    detailRow("Table", tableLabel) +
                    "<p style='font-family:Georgia,serif;font-style:italic;font-size:15px;line-height:1.6;color:#5a544a;margin:32px 0 0;'>Chef Tanaka looks forward to greeting you.</p>";
                send(toEmail, "Kyoto Cuisine - Reservation #" + reservationId + " Confirmed", wrap(body));
                System.out.println("[EmailService] Reservation email sent to " + toEmail);
            } catch (Exception e) {
                System.err.println("[EmailService] FAILED to send reservation email to " + toEmail + ": " + e.getMessage());
            }
        });
    }

    public void sendReservationCancellation(String toEmail, int reservationId) {
        if (skip(toEmail)) return;
        emailExecutor.submit(() -> {
            try {
                String body =
                    "<div style='font-family:Georgia,serif;font-size:11px;letter-spacing:0.28em;text-transform:uppercase;color:#b23a2d;margin-bottom:14px;'>Reservation cancelled</div>" +
                    "<h1 style='font-family:Georgia,serif;font-size:36px;font-weight:300;line-height:1.1;margin:0 0 18px;color:#0f0e0c;'>Until <em style='font-style:italic;'>next time</em>.</h1>" +
                    "<p style='font-family:Georgia,serif;font-style:italic;font-size:16px;line-height:1.6;color:#221f1a;margin:0 0 28px;'>Your reservation has been cancelled. We are sorry to see you go and hope to welcome you again soon.</p>" +
                    detailRow("Reservation", "#" + reservationId) +
                    detailRow("Status", "<span style='color:#b23a2d;'>Cancelled</span>") +
                    "<p style='font-family:Georgia,serif;font-style:italic;font-size:15px;line-height:1.6;color:#5a544a;margin:32px 0 0;'>You can book a new seat at any time on our website.</p>";
                send(toEmail, "Kyoto Cuisine - Reservation #" + reservationId + " Cancelled", wrap(body));
                System.out.println("[EmailService] Cancellation email sent to " + toEmail);
            } catch (Exception e) {
                System.err.println("[EmailService] FAILED to send cancellation email to " + toEmail + ": " + e.getMessage());
            }
        });
    }

    // Common HTML email shell (paper background, branded header, footer).
    private String wrap(String innerBodyHtml) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>" +
            "<body style='margin:0;padding:0;background:#f1ebe0;'>" +
            "<table role='presentation' width='100%' cellpadding='0' cellspacing='0' border='0' style='background:#f1ebe0;padding:40px 16px;'>" +
              "<tr><td align='center'>" +
                "<table role='presentation' width='560' cellpadding='0' cellspacing='0' border='0' style='max-width:560px;background:#fbfaf8;border:1px solid #d8cfbd;'>" +
                  // Header.
                  "<tr><td align='center' style='padding:36px 40px 24px;border-bottom:1px solid #d8cfbd;'>" +
                    "<img src='cid:kyoto-logo' alt='Kyoto Cuisine' width='72' height='72' style='display:block;margin:0 auto 14px;' />" +
                    "<div style='font-family:Georgia,serif;font-size:22px;letter-spacing:0.04em;color:#0f0e0c;'>Kyoto<em style='color:#5a544a;font-style:italic;font-weight:300;'>Cuisine</em></div>" +
                    "<div style='font-family:Courier New,monospace;font-size:10px;letter-spacing:0.3em;text-transform:uppercase;color:#8a8274;margin-top:6px;'>Dubrovnik &middot; Old Town</div>" +
                  "</td></tr>" +
                  // Body.
                  "<tr><td style='padding:40px;'>" + innerBodyHtml + "</td></tr>" +
                  // Footer.
                  "<tr><td style='padding:22px 40px;border-top:1px solid #d8cfbd;background:#e8e1d3;font-family:Courier New,monospace;font-size:10px;letter-spacing:0.22em;text-transform:uppercase;color:#5a544a;text-align:center;line-height:1.7;'>" +
                    "Ulica od Pu&#269;a 123 &middot; 20000 Dubrovnik<br/>" +
                    "+385 20 123 4567 &middot; hello@kyotocuisine.hr" +
                  "</td></tr>" +
                "</table>" +
                "<div style='font-family:Courier New,monospace;font-size:9px;letter-spacing:0.22em;text-transform:uppercase;color:#8a8274;margin-top:18px;'>&copy; Kyoto Cuisine</div>" +
              "</td></tr>" +
            "</table></body></html>";
    }

    // Single label/value row used inside email bodies.
    private String detailRow(String label, String value) {
        return "<table role='presentation' width='100%' cellpadding='0' cellspacing='0' border='0' style='border-bottom:1px dotted #d8cfbd;padding:0;margin-bottom:8px;'>" +
            "<tr>" +
              "<td style='padding:10px 0;font-family:Courier New,monospace;font-size:10px;letter-spacing:0.22em;text-transform:uppercase;color:#8a8274;width:40%;'>" + label + "</td>" +
              "<td style='padding:10px 0;font-family:Georgia,serif;font-size:17px;color:#0f0e0c;text-align:right;'>" + value + "</td>" +
            "</tr></table>";
    }

    // Send the actual MimeMessage with the inline logo attached.
    private void send(String toEmail, String subject, String html) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(fromAddress, "Kyoto Cuisine");
        helper.setTo(toEmail);
        helper.setSubject(subject);
        helper.setText(html, true);
        helper.addInline("kyoto-logo", new ClassPathResource("static/assets/logo.png"));
        mailSender.send(message);
    }

    private boolean skip(String toEmail) {
        if (fromAddress == null || fromAddress.isEmpty()) {
            System.out.println("[EmailService] Skipping email to " + toEmail + " (no Gmail config)");
            return true;
        }
        return false;
    }
}
