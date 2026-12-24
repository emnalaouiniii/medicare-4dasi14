package tn.esprit.medicare.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.notification.document.Notification;
import tn.esprit.medicare.notification.dto.NotificationRequest;
import tn.esprit.medicare.notification.service.NotificationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Service commun de notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envoyer une notification", description = "EMAIL est simulé dans les logs. 201, 400")
    public Notification send(@Valid @RequestBody NotificationRequest request) {
        return service.send(request);
    }

    @GetMapping
    @Operation(summary = "Lister les notifications", description = "?recipientId=2&onlyUnread=true (optionnels)")
    public List<Notification> getAll(@RequestParam(required = false) String recipientId,
                                     @RequestParam(defaultValue = "false") boolean onlyUnread) {
        return service.getAll(recipientId, onlyUnread);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'une notification", description = "200, 404")
    public Notification getById(@PathVariable String id) {
        return service.getById(id);
    }

    @GetMapping("/recipient/{recipientId}/unread-count")
    @Operation(summary = "Nombre de notifications non lues")
    public Map<String, Long> unreadCount(@PathVariable String recipientId) {
        return Map.of("unread", service.countUnread(recipientId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une notification", description = "200, 400, 404")
    public Notification update(@PathVariable String id, @Valid @RequestBody NotificationRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Marquer comme lue", description = "200, 404")
    public Notification markAsRead(@PathVariable String id) {
        return service.markAsRead(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une notification", description = "204, 404")
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
