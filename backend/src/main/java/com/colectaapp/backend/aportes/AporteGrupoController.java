package com.colectaapp.backend.aportes;

import com.colectaapp.backend.aportes.AportesDtos.CambioAporte;
import com.colectaapp.backend.aportes.AportesDtos.ResumenColecta;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/grupos/{grupoId}/ciclos/{cicloLectivoId}/colectas/{colectaId}")
public class AporteGrupoController {

    private final AporteService aporteService;

    public AporteGrupoController(AporteService aporteService) {
        this.aporteService = aporteService;
    }

    @GetMapping("/aportes")
    public List<Aporte> listar(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @PathVariable String colectaId,
            @AuthenticationPrincipal Jwt jwt) {
        return aporteService.obtenerAportesGrupo(
                grupoId, cicloLectivoId, colectaId, jwt.getSubject());
    }

    @PatchMapping("/aportes/{padreId}")
    public Aporte actualizar(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @PathVariable String colectaId,
            @PathVariable String padreId,
            @RequestBody CambioAporte cambio,
            @AuthenticationPrincipal Jwt jwt) {
        return aporteService.actualizarGrupo(
                grupoId, cicloLectivoId, colectaId, padreId, cambio, jwt.getSubject());
    }

    @GetMapping("/resumen")
    public ResumenColecta resumen(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @PathVariable String colectaId,
            @AuthenticationPrincipal Jwt jwt) {
        return aporteService.obtenerResumenGrupo(
                grupoId, cicloLectivoId, colectaId, jwt.getSubject());
    }

    @GetMapping("/deuda-pendiente")
    public List<Aporte> deudaPendiente(
            @PathVariable String grupoId,
            @PathVariable String cicloLectivoId,
            @PathVariable String colectaId,
            @AuthenticationPrincipal Jwt jwt) {
        return aporteService.obtenerDeudaPendienteGrupo(
                grupoId, cicloLectivoId, colectaId, jwt.getSubject());
    }
}
