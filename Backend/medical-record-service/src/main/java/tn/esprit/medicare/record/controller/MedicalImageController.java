package tn.esprit.medicare.record.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.medicare.record.document.MedicalImage;
import tn.esprit.medicare.record.enums.ImageType;
import tn.esprit.medicare.record.service.ImagingService;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
@Tag(name = "Imagerie médicale", description = "Résultats de scanner, IRM, radio... (fichiers dans MongoDB GridFS)")
public class MedicalImageController {

    private final ImagingService service;

    public MedicalImageController(ImagingService service) {
        this.service = service;
    }

    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un résultat d'imagerie (médecin)",
            description = "multipart/form-data : file (JPEG, PNG, WebP ou PDF, 10 Mo max), type, title, doctorId, "
                    + "description et takenAt (optionnels). 201, 400, 404")
    public MedicalImage upload(@PathVariable String id,
                               @RequestParam("file") MultipartFile file,
                               @RequestParam ImageType type,
                               @RequestParam String title,
                               @RequestParam Long doctorId,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate takenAt) {
        return service.upload(id, file, type, title, description, doctorId, takenAt);
    }

    @GetMapping("/{id}/images")
    @Operation(summary = "Lister l'imagerie d'un dossier", description = "La plus récente d'abord")
    public List<MedicalImage> list(@PathVariable String id) {
        return service.list(id);
    }

    @GetMapping("/{id}/images/{imageId}/file")
    @Operation(summary = "Afficher / télécharger le fichier", description = "Renvoie l'image ou le PDF. 200, 404")
    public ResponseEntity<Resource> file(@PathVariable String id, @PathVariable String imageId) {
        MedicalImage img = service.get(id, imageId);
        Resource res = service.file(id, imageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(img.getContentType()))
                .contentLength(img.getSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(img.getFileName() == null ? "image" : img.getFileName(), StandardCharsets.UTF_8).build().toString())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                .body(res);
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un résultat d'imagerie", description = "Supprime aussi le fichier GridFS. 204, 404")
    public void delete(@PathVariable String id, @PathVariable String imageId) {
        service.delete(id, imageId);
    }
}
