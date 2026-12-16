package com.akash.splitify.notification_service.service;

// import com.akash.splitify.notification_service.entity.Notification;
import com.akash.splitify.notification_service.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Autowired
    private NotificationRepository notificationRepository;

    @Value("${splitify.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${splitify.mail.from:no-reply@splitify.app}")
    private String fromAddress;

    // Serialize SMTP calls so Gmail doesn't throttle simultaneous connections for multi-recipient expenses.
    private final Object mailLock = new Object();

    @Async
    public void sendEmailAsync(Long notificationId, String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return;
        }
        if (!mailEnabled || mailSender == null) {
            log.info("[Splitify Email Preview - SMTP disabled] To: {} | Subject: {}\n{}", to, subject, body);
            return;
        }

        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(fromAddress);
                msg.setTo(to);
                msg.setSubject(subject);
                msg.setText(body);
                synchronized (mailLock) {
                    mailSender.send(msg);
                }

                updateDeliveryStatus(notificationId, true, null);
                log.info("Email sent to {} (notification #{})", to, notificationId);
                return;
            } catch (Exception ex) {
                log.warn("Email attempt {}/{} failed for {}: {}", attempt, maxAttempts, to, ex.getMessage());
                if (attempt == maxAttempts) {
                    updateDeliveryStatus(notificationId, false, ex.getMessage());
                } else {
                    try {
                        Thread.sleep(1000L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
    }

    private void updateDeliveryStatus(Long notificationId, boolean sent, String error) {
        if (notificationId == null) return;
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setEmailSent(sent);
            n.setEmailError(error != null && error.length() > 500 ? error.substring(0, 500) : error);
            notificationRepository.save(n);
        });
    }
}
