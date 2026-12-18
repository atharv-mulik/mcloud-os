package com.mcloud.integrations;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

public interface CarrierTrackingClient {
    TrackingStatus fetchTracking(String carrier, String trackingNumber);
    record TrackingStatus(String carrier, String trackingNumber, String status, String location, String mode) {}
}

@Component
@ConditionalOnProperty(name = "mcloud.integrations.mode", havingValue = "mock", matchIfMissing = true)
class MockCarrierTrackingAdapter implements CarrierTrackingClient {
    @Override
    public TrackingStatus fetchTracking(String carrier, String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) {
            return new TrackingStatus(carrier, "", "Not shipped", "Origin Facility", "MOCK");
        }
        return new TrackingStatus(carrier, trackingNumber, "In transit", "Atlanta Hub, GA", "MOCK");
    }
}
