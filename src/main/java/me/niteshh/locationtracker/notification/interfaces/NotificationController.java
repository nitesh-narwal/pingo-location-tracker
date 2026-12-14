package me.niteshh.locationtracker.notification.interfaces;

import me.niteshh.locationtracker.notification.application.NotificationHistoryQueryService;
import me.niteshh.locationtracker.notification.interfaces.dto.NotificationDeliveryResponse;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import me.niteshh.locationtracker.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10 -- GET /notifications, delivery/trigger history. */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationHistoryQueryService historyQueryService;

    public NotificationController(NotificationHistoryQueryService historyQueryService) {
        this.historyQueryService = historyQueryService;
    }

    @GetMapping
    public PageResponse<NotificationDeliveryResponse> history(Pageable pageable) {
        return PageResponse.of(historyQueryService.history(CurrentUser.id(), pageable), NotificationDeliveryResponse::from);
    }
}
