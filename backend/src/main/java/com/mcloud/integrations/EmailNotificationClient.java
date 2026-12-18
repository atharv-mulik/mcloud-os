package com.mcloud.integrations;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

public interface EmailNotificationClient {
    void sendEmail(String to, String subject, String body);
}

@Component
@ConditionalOnProperty(name = "mcloud.integrations.mode", havingValue = "mock", matchIfMissing = true)
class MockEmailNotificationAdapter implements EmailNotificationClient {
    private static final Logger log = LoggerFactory.getLogger(MockEmailNotificationAdapter.class);

    @Override
    public void sendEmail(String to, String subject, String body) {
        log.info("[MOCK_EMAIL] to={} subject={}", to, subject);
    }
}
