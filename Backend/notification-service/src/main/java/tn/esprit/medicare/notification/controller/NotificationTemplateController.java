package tn.esprit.medicare.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.notification.document.Notification;
import tn.esprit.medicare.notification.document.NotificationTemplate;
import tn.esprit.medicare.notification.dto.SendFromTemplateRequest;
import tn.esprit.medicare.notification.dto.TemplateRequest;
import tn.esprit.medicare.notification.service.NotificationTemplateService;

import java.util.List;

@RestController
@RequestMapping("/api/notification-templates")
@Tag(name = "Modèles de notification", description = "Modèles réutilisables avec variables {nom}, {date}...")
public class NotificationTemplateController {

    private final NotificationTemplateService service;

    public NotificationTemplateController(NotificationTemplateService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un modèle", description = "201, 400, 409 code déjà utilisé")
    public NotificationTemplate create(@Valid @RequestBody TemplateRequest request) {
        return service.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les modèles")
    public List<NotificationTemplate> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détails d'un modèle", description = "200, 404")
    public NotificationTemplate getById(@PathVariable String id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un modèle", description = "200, 400, 404, 409")
    public NotificationTemplate update(@PathVariable String id, @Valid @RequestBody TemplateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un modèle", description = "204, 404")
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    @PostMapping("/{code}/send")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envoyer une notification à partir d'un modèle",
            description = "Les {variables} du modèle sont remplacées. 201, 400, 404 modèle")
    public Notification send(@PathVariable String code, @Valid @RequestBody SendFromTemplateRequest request) {
        return service.send(code, request);
    }
}
