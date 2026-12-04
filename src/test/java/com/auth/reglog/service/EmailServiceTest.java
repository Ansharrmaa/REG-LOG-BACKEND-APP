package com.auth.reglog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private HttpClient httpClient;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, new ObjectMapper(), httpClient);
        ReflectionTestUtils.setField(emailService, "fromAddress", "noreply@siyavastra.com");
        ReflectionTestUtils.setField(emailService, "senderName", "Siya Vastra Couture");
    }

    @Test
    @SuppressWarnings("unchecked")
    void dispatchesViaHttpsWebhookWhenConfigured() throws Exception {
        ReflectionTestUtils.setField(emailService, "webhookUrl", "https://script.google.com/macros/s/test/exec");
        ReflectionTestUtils.setField(emailService, "webhookSecret", "top-secret");

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"ok\":true}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        emailService.dispatchHtmlEmail("patron@example.com", "Order Confirmed", "<p>Thanks</p>");

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        assertThat(captor.getValue().uri().toString()).isEqualTo("https://script.google.com/macros/s/test/exec");
        verifyNoInteractions(mailSender);
    }

    @Test
    @SuppressWarnings("unchecked")
    void dispatchesViaBrevoRestApiWhenConfigured() throws Exception {
        ReflectionTestUtils.setField(emailService, "brevoApiKey", "xkeysib-test");

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(201);
        when(response.body()).thenReturn("{\"messageId\":\"123\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        emailService.dispatchHtmlEmail("patron@example.com", "Order Confirmed", "<p>Thanks</p>");

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        assertThat(captor.getValue().uri().toString()).isEqualTo("https://api.brevo.com/v3/smtp/email");
        assertThat(captor.getValue().headers().firstValue("api-key")).contains("xkeysib-test");
        verifyNoInteractions(mailSender);
    }

    @Test
    @SuppressWarnings("unchecked")
    void rejectsWebhookErrorJsonPayload() throws Exception {
        ReflectionTestUtils.setField(emailService, "webhookUrl", "https://script.google.com/macros/s/test/exec");

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"ok\":false,\"error\":\"Invalid secret\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        assertThatThrownBy(() -> emailService.dispatchHtmlEmail("patron@example.com", "OTP", "<p>123456</p>"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid secret");
    }

    @Test
    void fallsBackToSmtpWhenValidCredentialsPresentAndNoHttpsApiSet() throws Exception {
        ReflectionTestUtils.setField(emailService, "smtpUsername", "atelier@gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpPassword", "app-pass-1234");
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        emailService.dispatchHtmlEmail("patron@example.com", "Order Confirmed", "<p>Thanks</p>");

        verify(mailSender).send(any(MimeMessage.class));
        verifyNoInteractions(httpClient);
    }

    @Test
    void failsFastWhenNeitherHttpsApiNorValidSmtpConfigured() {
        ReflectionTestUtils.setField(emailService, "smtpUsername", "your-email@gmail.com");
        ReflectionTestUtils.setField(emailService, "smtpPassword", "CHANGE_ME_gmail_app_password");

        assertThatThrownBy(() -> emailService.dispatchHtmlEmail("patron@example.com", "Order", "<p>Hi</p>"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_WEBHOOK_URL");
        verifyNoInteractions(mailSender);
    }
}
