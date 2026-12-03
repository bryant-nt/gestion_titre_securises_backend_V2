package bi.gov.titres.controller;

import bi.gov.titres.dto.stat.DashboardDto.Dashboard;
import bi.gov.titres.service.DashboardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tableaux de bord thématiques : une permission par tableau (module « Tableau de bord »). */
@Tag(name = "Tableaux de bord")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService service;

    @GetMapping("/titres")
    @PreAuthorize("hasAuthority('DASHBOARD_TITRES')")
    public Dashboard titres() {
        return service.titres();
    }

    @GetMapping("/impressions")
    @PreAuthorize("hasAuthority('DASHBOARD_IMPRESSION')")
    public Dashboard impressions() {
        return service.impressions();
    }

    @GetMapping("/archives")
    @PreAuthorize("hasAuthority('DASHBOARD_ARCHIVES')")
    public Dashboard archives() {
        return service.archives();
    }

    @GetMapping("/cadastre")
    @PreAuthorize("hasAuthority('DASHBOARD_CADASTRE')")
    public Dashboard cadastre() {
        return service.cadastre();
    }

    @GetMapping("/securite")
    @PreAuthorize("hasAuthority('DASHBOARD_SECURITE')")
    public Dashboard securite() {
        return service.securite();
    }
}
