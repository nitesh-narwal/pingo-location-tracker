package me.niteshh.locationtracker.reminder.interfaces;

import jakarta.validation.Valid;
import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.reminder.application.AddItemUseCase;
import me.niteshh.locationtracker.reminder.application.CreateReminderCommand;
import me.niteshh.locationtracker.reminder.application.CreateReminderUseCase;
import me.niteshh.locationtracker.reminder.application.DeleteReminderUseCase;
import me.niteshh.locationtracker.reminder.application.RemoveItemUseCase;
import me.niteshh.locationtracker.reminder.application.ReminderQueryService;
import me.niteshh.locationtracker.reminder.application.ToggleReminderUseCase;
import me.niteshh.locationtracker.reminder.application.UpdateItemUseCase;
import me.niteshh.locationtracker.reminder.application.UpdateReminderCommand;
import me.niteshh.locationtracker.reminder.application.UpdateReminderUseCase;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.interfaces.dto.CreateReminderRequest;
import me.niteshh.locationtracker.reminder.interfaces.dto.ReminderItemRequest;
import me.niteshh.locationtracker.reminder.interfaces.dto.ReminderItemResponse;
import me.niteshh.locationtracker.reminder.interfaces.dto.ReminderItemUpdateRequest;
import me.niteshh.locationtracker.reminder.interfaces.dto.ReminderResponse;
import me.niteshh.locationtracker.reminder.interfaces.dto.UpdateReminderRequest;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import me.niteshh.locationtracker.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10 (API Design) -- reminder CRUD + checklist sub-resource. */
@RestController
@RequestMapping("/api/v1/reminders")
public class ReminderController {

    private final ReminderQueryService reminderQueryService;
    private final CreateReminderUseCase createReminderUseCase;
    private final UpdateReminderUseCase updateReminderUseCase;
    private final ToggleReminderUseCase toggleReminderUseCase;
    private final DeleteReminderUseCase deleteReminderUseCase;
    private final AddItemUseCase addItemUseCase;
    private final UpdateItemUseCase updateItemUseCase;
    private final RemoveItemUseCase removeItemUseCase;

    public ReminderController(ReminderQueryService reminderQueryService, CreateReminderUseCase createReminderUseCase,
            UpdateReminderUseCase updateReminderUseCase, ToggleReminderUseCase toggleReminderUseCase,
            DeleteReminderUseCase deleteReminderUseCase, AddItemUseCase addItemUseCase,
            UpdateItemUseCase updateItemUseCase, RemoveItemUseCase removeItemUseCase) {
        this.reminderQueryService = reminderQueryService;
        this.createReminderUseCase = createReminderUseCase;
        this.updateReminderUseCase = updateReminderUseCase;
        this.toggleReminderUseCase = toggleReminderUseCase;
        this.deleteReminderUseCase = deleteReminderUseCase;
        this.addItemUseCase = addItemUseCase;
        this.updateItemUseCase = updateItemUseCase;
        this.removeItemUseCase = removeItemUseCase;
    }

    @GetMapping
    public PageResponse<ReminderResponse> list(@RequestParam Optional<Boolean> enabled, Pageable pageable) {
        return PageResponse.of(reminderQueryService.list(CurrentUser.id(), enabled, pageable), ReminderResponse::from);
    }

    @PostMapping
    public ResponseEntity<ReminderResponse> create(@Valid @RequestBody CreateReminderRequest request) {
        Reminder reminder = createReminderUseCase.create(CurrentUser.id(), new CreateReminderCommand(
                request.title(), request.notes(), request.latitude(), request.longitude(),
                request.radiusMeters(), request.addressLabel(), request.items(), request.alertRule(),
                Boolean.TRUE.equals(request.alarm()), Boolean.TRUE.equals(request.quiet())));
        return ResponseEntity.status(HttpStatus.CREATED).body(ReminderResponse.from(reminder));
    }

    @GetMapping("/{id}")
    public ReminderResponse get(@PathVariable UUID id) {
        return ReminderResponse.from(reminderQueryService.get(CurrentUser.id(), id));
    }

    @PutMapping("/{id}")
    public ReminderResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateReminderRequest request) {
        Reminder reminder = updateReminderUseCase.update(CurrentUser.id(), id, new UpdateReminderCommand(
                request.title(), request.notes(), request.latitude(), request.longitude(),
                request.radiusMeters(), request.addressLabel(), request.alertRule(),
                Boolean.TRUE.equals(request.alarm()), Boolean.TRUE.equals(request.quiet())));
        return ReminderResponse.from(reminder);
    }

    @PatchMapping("/{id}/toggle")
    public ReminderResponse toggle(@PathVariable UUID id) {
        return ReminderResponse.from(toggleReminderUseCase.toggle(CurrentUser.id(), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        deleteReminderUseCase.delete(CurrentUser.id(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<ReminderItemResponse> addItem(@PathVariable UUID id, @Valid @RequestBody ReminderItemRequest request) {
        var item = addItemUseCase.addItem(CurrentUser.id(), id, request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(ReminderItemResponse.from(item));
    }

    @PutMapping("/{id}/items/{itemId}")
    public ReminderItemResponse updateItem(@PathVariable UUID id, @PathVariable UUID itemId,
            @Valid @RequestBody ReminderItemUpdateRequest request) {
        var item = updateItemUseCase.update(CurrentUser.id(), id, itemId, request.content(), request.done());
        return ReminderItemResponse.from(item);
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public ResponseEntity<Void> removeItem(@PathVariable UUID id, @PathVariable UUID itemId) {
        removeItemUseCase.remove(CurrentUser.id(), id, itemId);
        return ResponseEntity.noContent().build();
    }
}
