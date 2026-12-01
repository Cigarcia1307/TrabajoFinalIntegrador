package com.colectaapp.backend.indices.votacion;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class VotacionGrupoScheduler {

    private final VotacionGrupoService votacionGrupoService;

    public VotacionGrupoScheduler(
            VotacionGrupoService votacionGrupoService) {

        this.votacionGrupoService = votacionGrupoService;
    }

    @Scheduled(fixedDelay = 60000)
    public void revisarVotacionesVencidas() {

        votacionGrupoService.cerrarVotacionesVencidas();
    }
}