package com.ecommerce.emailservice.service;

import com.ecommerce.emailservice.dto.EmailRequest;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailSenderService {

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;

    @Value("${app.mail.from-name:E-Commerce Platform}")
    private String fromName;

    @Value("${app.mail.from-address}")
    private String fromAddress;

    /**
     * Sends a templated HTML email asynchronously.
     * Resilience4j @Retry will retry on transient SMTP failures.
     */
    @Async("emailTaskExecutor")
    @Retry(name = "emailRetry", fallbackMethod = "logEmailFailure")
    public void sendEmail(EmailRequest request) {
        log.info("Sending email to={}, template={}, correlationId={}",
                request.getTo(), request.getTemplateName(), request.getCorrelationId());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromAddress, fromName);
            helper.setTo(request.getTo());
            helper.setSubject(request.getSubject());

            if (request.getCc() != null && !request.getCc().isBlank()) {
                helper.setCc(request.getCc());
            }

            // Render Thymeleaf template
            String htmlBody = renderTemplate(request.getTemplateName(), request.getVariables());
            helper.setText(htmlBody, true);

            mailSender.send(message);
            log.info("Email sent successfully to={}, template={}", request.getTo(), request.getTemplateName());

        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            log.error("Failed to send email to={}, error={}", request.getTo(), e.getMessage(), e);
            throw new RuntimeException("Email send failed: " + e.getMessage(), e);
        }
    }

    /**
     * Fallback: called by Resilience4j when all retries are exhausted.
     */
    public void logEmailFailure(EmailRequest request, Exception e) {
        log.error("ALL EMAIL RETRIES EXHAUSTED: to={}, template={}, correlationId={}, error={}",
                request.getTo(), request.getTemplateName(), request.getCorrelationId(), e.getMessage());
        // In production: persist to failed_emails table or push to DLQ
    }

    private String renderTemplate(String templateName, Map<String, Object> variables) {
        Context ctx = new Context();
        if (variables != null) {
            ctx.setVariables(variables);
        }
        return templateEngine.process(templateName, ctx);
    }
}