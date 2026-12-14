package me.niteshh.locationtracker.notification.infrastructure;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Security;
import me.niteshh.locationtracker.notification.domain.NotificationDeliveryException;
import me.niteshh.locationtracker.notification.domain.NotificationPort;
import me.niteshh.locationtracker.notification.domain.PushMessage;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * VAPID-signed Web Push (Section 9). The device's push_token column holds
 * the JSON-serialized browser PushSubscription ({@code {endpoint, keys:
 * {p256dh, auth}}}) exactly as returned by {@code PushManager.subscribe()}
 * on the frontend.
 */
@Component
public class WebPushAdapter implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(WebPushAdapter.class);
    // Browsers add fields such as "expirationTime" to PushSubscription; skip what the library does not model.
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final PingoProperties properties;

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public WebPushAdapter(PingoProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean supports(String pushProvider) {
        return "WEB_PUSH".equalsIgnoreCase(pushProvider);
    }

    @Override
    public void send(String pushToken, PushMessage message) {
        String publicKey = properties.getWebpush().getPublicKey();
        String privateKey = properties.getWebpush().getPrivateKey();
        if (publicKey.isBlank() || privateKey.isBlank()) {
            throw new NotificationDeliveryException("VAPID_PUBLIC_KEY/VAPID_PRIVATE_KEY not configured", null);
        }

        try {
            Subscription subscription = MAPPER.readValue(pushToken, Subscription.class);
            String payload = MAPPER.writeValueAsString(
                    new WebPushPayload(message.title(), message.items(), message.reminderId().toString()));

            PushService pushService = PushService.builder()
                    .withVapidPublicKey(publicKey)
                    .withVapidPrivateKey(privateKey)
                    .withVapidSubject(properties.getWebpush().getSubject())
                    .build();

            Notification notification = Notification.builder()
                    .subscription(subscription)
                    .payload(payload)
                    .build();

            int status = pushService.send(notification).statusCode();
            if (status >= 300) {
                throw new IllegalStateException("push service answered HTTP " + status);
            }
        } catch (Exception e) {
            log.error("Web Push delivery failed", e);
            throw new NotificationDeliveryException("Web Push delivery failed: " + e.getMessage(), e);
        }
    }

    /** {title, body, icon, data:{reminderId}} shape expected by the SW's Notification API call (Section 9). */
    private record WebPushPayload(String title, java.util.List<String> body, String reminderId) {
    }
}
