package tn.esprit.medicare.prescription.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.medicare.prescription.dto.ItemResponse;
import tn.esprit.medicare.prescription.dto.PrescriptionItemDto;
import tn.esprit.medicare.prescription.service.PrescriptionService;
import java.util.List;

@RestController
@RequestMapping("/api/prescriptions/{id}/items")
@Tag(name = "Lignes d’ordonnance", description = "Médecin. Modification avant délivrance uniquement.")
public class PrescriptionItemController {
    private final PrescriptionService service;

    public PrescriptionItemController(PrescriptionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les lignes avec leurs identifiants")
    public List<ItemResponse> list(@PathVariable Long id) {
        return service.items(id);
    }

    @GetMapping("/{itemId}")
    @Operation(summary = "Lire une ligne de cette ordonnance")
    public ItemResponse get(@PathVariable Long id, @PathVariable Long itemId) {
        return service.getItem(id, itemId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une ligne")
    public ItemResponse create(@PathVariable Long id, @Valid @RequestBody PrescriptionItemDto request) {
        return service.addItem(id, request);
    }

    @PutMapping("/{itemId}")
    @Operation(summary = "Modifier une ligne")
    public ItemResponse update(@PathVariable Long id, @PathVariable Long itemId,
                               @Valid @RequestBody PrescriptionItemDto request) {
        return service.updateItem(id, itemId, request);
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une ligne", description = "409 si dernière ligne ou ordonnance déjà délivrée.")
    public void delete(@PathVariable Long id, @PathVariable Long itemId) {
        service.removeItem(id, itemId);
    }
}
