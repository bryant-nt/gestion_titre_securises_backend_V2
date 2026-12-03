package bi.gov.titres.controller;

import bi.gov.titres.dto.response.JournalConnexionResponse;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.SessionResponse;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.service.SessionAdminService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Sessions et journal des connexions")
@RestController
@RequestMapping("/api/securite")
@RequiredArgsConstructor
public class SecuriteController {

    private final SessionAdminService service;

    @GetMapping("/sessions")
    @PreAuthorize("hasAuthority('SESSION_MANAGE')")
    public List<SessionResponse> sessions() {
        return service.sessionsActives();
    }

    @DeleteMapping("/sessions/{id}")
    @PreAuthorize("hasAuthority('SESSION_MANAGE')")
    public MessageResponse revoquer(@PathVariable String id) {
        service.revoquer(id);
        return MessageResponse.of("Session révoquée : l'utilisateur est déconnecté");
    }

    @GetMapping("/connexions")
    @PreAuthorize("hasAuthority('LOG_CONNEXION_VIEW')")
    public PageResponse<JournalConnexionResponse> connexions(@RequestParam(required = false) String username,
                                                             @RequestParam(required = false) TypeEvenementConnexion type,
                                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
                                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
                                                             @RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "20") int size) {
        return service.journal(username, type, debut, fin, page, size);
    }
}
