package com.colectaapp.backend.indices.votacion;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.ColectaGrupoService;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupo;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import com.colectaapp.backend.indices.Indice;
import com.colectaapp.backend.indices.dto.IndicesDtos.*;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class VotacionGrupoService {

    private static final int DIAS_VOTACION = 10;

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Buenos_Aires");

    private final VotacionIndiceRepository repository;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final CicloLectivoRepository cicloRepository;
    private final ParticipanteRepository participanteRepository;
    private final ColectaGrupoService colectaGrupoService;

    public VotacionGrupoService(
            VotacionIndiceRepository repository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            CicloLectivoRepository cicloRepository,
            ParticipanteRepository participanteRepository) {
        this(repository, grupoRepository, membresiaRepository,
                cicloRepository, participanteRepository, null);
    }

    @Autowired
    public VotacionGrupoService(
            VotacionIndiceRepository repository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            CicloLectivoRepository cicloRepository,
            ParticipanteRepository participanteRepository,
            ColectaGrupoService colectaGrupoService) {

        this.repository = repository;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.cicloRepository = cicloRepository;
        this.participanteRepository = participanteRepository;
        this.colectaGrupoService = colectaGrupoService;
    }

    @Transactional
    public VotacionGrupoResponse abrir(
            String grupoId,
            String cicloId,
            String participanteId,
            NuevaVotacionRequest pedido) {

        MembresiaGrupo membresia =
                validarMembresia(grupoId, participanteId);

        exigirAdministrador(membresia);

        var ciclo = cicloRepository.findById(cicloId)
                .filter(c -> grupoId.equals(c.getGrupoId()))
                .filter(c -> c.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe un ciclo activo para el grupo."));

        if (repository.existsByGrupoIdAndCicloLectivoId(
                grupoId, cicloId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El ciclo ya tiene una votación.");
        }

        List<VotacionIndice.Opcion> opciones =
                validarOpciones(pedido);

        Instant ahora = Instant.now();

        VotacionIndice votacion = new VotacionIndice();

        votacion.setGrupoId(grupoId);
        votacion.setCicloLectivoId(cicloId);
        votacion.setCicloLectivo(ciclo.getAnio());
        votacion.setCreadaPor(participanteId);
        votacion.setEstado(VotacionIndice.ABIERTA);
        votacion.setFechaApertura(
                ahora.atZone(ZONA_HORARIA).toLocalDate());

        votacion.setFechaVencimiento(
                ahora.plus(DIAS_VOTACION, ChronoUnit.DAYS));

        votacion.setOpciones(opciones);

        return vistaDe(repository.save(votacion), membresia);
    }

    @Transactional
    public VotacionGrupoResponse consultar(
            String grupoId,
            String cicloId,
            String participanteId) {

        MembresiaGrupo membresia =
                validarMembresia(grupoId, participanteId);

        VotacionIndice votacion =
                buscarVotacion(grupoId, cicloId);

        actualizarEstadoSiVencio(votacion);
        sincronizarRuedaSiCerrada(votacion);

        return vistaDe(votacion, membresia);
    }

    // Consulta previa: solo invocar tras validar el código de invitación.
    @Transactional
    public ConsultaVotacionIngreso consultarParaIngreso(String grupoId) {
        var ciclo = cicloRepository.findByGrupoIdAndActivoTrue(grupoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El grupo no tiene un ciclo lectivo activo."));

        VotacionIndice votacion = buscarVotacion(grupoId, ciclo.getId());
        actualizarEstadoSiVencio(votacion);
        sincronizarRuedaSiCerrada(votacion);

        var opciones = votacion.getOpciones().stream()
                .map(o -> new OpcionIngreso(o.getIndice(),
                        o.getCantidadUnidades()))
                .toList();

        return new ConsultaVotacionIngreso(
                votacion.getId(), ciclo.getId(), votacion.getEstado(),
                votacion.getFechaVencimiento(), opciones,
                votacion.getIndiceElegido(), votacion.getCantidadUnidades());
    }

    public record OpcionIngreso(String indice, double cantidadUnidades) {}

    public record ConsultaVotacionIngreso(
            String votacionId,
            String cicloLectivoId,
            String estado,
            Instant fechaVencimiento,
            List<OpcionIngreso> opciones,
            String indiceElegido,
            Double cantidadUnidades) {}

    @Transactional
    public VotacionGrupoResponse votar(
            String grupoId,
            String cicloId,
            String participanteId,
            String indiceId) {

        MembresiaGrupo membresia =
                validarMembresia(grupoId, participanteId);

        VotacionIndice votacion =
                buscarVotacion(grupoId, cicloId);

        if (!VotacionIndice.ABIERTA.equals(votacion.getEstado())
                || !Instant.now().isBefore(
                votacion.getFechaVencimiento())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El plazo de votación ha finalizado.");
        }

        boolean opcionValida = votacion.getOpciones()
                .stream()
                .anyMatch(o -> o.getIndice().equals(indiceId));

        if (!opcionValida) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La opción seleccionada no es válida.");
        }

        // Si ya votó, reemplazamos su elección anterior.
        votacion.getVotos().removeIf(
                voto -> participanteId.equals(voto.getPadreId()));

        votacion.getVotos().add(
                new VotacionIndice.Voto(
                        participanteId,
                        indiceId,
                        LocalDate.now(ZONA_HORARIA)));

        return vistaDe(repository.save(votacion), membresia);
    }

    @Transactional
    public VotacionGrupoResponse desempatar(
            String grupoId,
            String cicloId,
            String participanteId,
            String indiceId) {

        MembresiaGrupo membresia =
                validarMembresia(grupoId, participanteId);

        exigirAdministrador(membresia);

        VotacionIndice votacion =
                buscarVotacion(grupoId, cicloId);

        actualizarEstadoSiVencio(votacion);

        if (!VotacionIndice.PENDIENTE_DESEMPATE.equals(
                votacion.getEstado())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No hay un empate pendiente de resolución.");
        }

        ResultadoOpcion ganadora = opcionesGanadoras(votacion)
                .stream()
                .filter(o -> o.indice().equals(indiceId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Debe elegir una de las opciones empatadas."));

        finalizar(votacion, ganadora);

        VotacionIndice guardada = repository.save(votacion);
        sincronizarRuedaSiCerrada(guardada);
        return vistaDe(guardada, membresia);
    }

    @Transactional
    public void cerrarVotacionesVencidas() {

        var vencidas =
                repository.findByEstadoAndFechaVencimientoLessThanEqual(
                        VotacionIndice.ABIERTA,
                        Instant.now());

        for (VotacionIndice votacion : vencidas) {
            actualizarEstadoSiVencio(votacion);
        }
    }

    private void actualizarEstadoSiVencio(
            VotacionIndice votacion) {

        if (!VotacionIndice.ABIERTA.equals(votacion.getEstado())
                || votacion.getFechaVencimiento() == null
                || Instant.now().isBefore(
                votacion.getFechaVencimiento())) {

            return;
        }

        List<ResultadoOpcion> ganadoras =
                opcionesGanadoras(votacion);

        if (ganadoras.size() == 1) {
            finalizar(votacion, ganadoras.get(0));
        } else {
            votacion.setEstado(
                    VotacionIndice.PENDIENTE_DESEMPATE);
        }

        repository.save(votacion);
        sincronizarRuedaSiCerrada(votacion);
    }

    private void sincronizarRuedaSiCerrada(VotacionIndice votacion) {
        if (colectaGrupoService != null
                && VotacionIndice.CERRADA.equals(votacion.getEstado())) {
            colectaGrupoService.generarOSincronizar(
                    votacion.getGrupoId(), votacion.getCicloLectivoId());
        }
    }

    private void finalizar(
            VotacionIndice votacion,
            ResultadoOpcion ganadora) {

        votacion.setEstado(VotacionIndice.CERRADA);
        votacion.setIndiceElegido(ganadora.indice());
        votacion.setCantidadUnidades(
                ganadora.cantidadUnidades());
        votacion.setFechaCierre(
                LocalDate.now(ZONA_HORARIA));
    }

    private List<ResultadoOpcion> opcionesGanadoras(
            VotacionIndice votacion) {

        List<ResultadoOpcion> resultados =
                resultados(votacion);

        int maximo = resultados.stream()
                .mapToInt(ResultadoOpcion::votos)
                .max()
                .orElse(0);

        return resultados.stream()
                .filter(r -> r.votos() == maximo)
                .toList();
    }

    private List<ResultadoOpcion> resultados(
            VotacionIndice votacion) {

        return votacion.getOpciones().stream()
                .map(opcion -> new ResultadoOpcion(
                        opcion.getIndice(),
                        opcion.getCantidadUnidades(),
                        (int) votacion.getVotos().stream()
                                .filter(voto -> voto.getIndice()
                                        .equals(opcion.getIndice()))
                                .count()))
                .toList();
    }

    private List<VotacionIndice.Opcion> validarOpciones(
            NuevaVotacionRequest pedido) {

        if (pedido == null
                || pedido.opciones() == null
                || pedido.opciones().size() != Indice.values().length) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe configurar los tres índices disponibles.");
        }

        Set<String> vistos = new HashSet<>();

        return pedido.opciones().stream().map(opcion -> {

            if (opcion == null
                    || Indice.desdeId(opcion.indice()).isEmpty()
                    || opcion.cantidadUnidades() == null
                    || !Double.isFinite(opcion.cantidadUnidades())
                    || opcion.cantidadUnidades() <= 0
                    || !vistos.add(opcion.indice())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Las opciones deben ser válidas, únicas "
                                + "y tener cantidades positivas.");
            }

            return new VotacionIndice.Opcion(
                    opcion.indice(),
                    opcion.cantidadUnidades());

        }).toList();
    }

    private VotacionIndice buscarVotacion(
            String grupoId,
            String cicloId) {

        return repository.findByGrupoIdAndCicloLectivoId(
                        grupoId, cicloId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe una votación para este ciclo."));
    }

    private MembresiaGrupo validarMembresia(
            String grupoId,
            String participanteId) {

        var grupo = grupoRepository.findById(grupoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El grupo no existe."));

        if (!grupo.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El grupo está inactivo.");
        }

        participanteRepository.findById(participanteId)
                .filter(p -> p.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El participante no está activo."));

        return membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId, participanteId)
                .filter(m -> m.isActivo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No pertenece al grupo."));
    }

    private void exigirAdministrador(
            MembresiaGrupo membresia) {

        if (membresia.getRol() != Rol.ADMINISTRADOR) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos para realizar esta acción.");
        }
    }

    private VotacionGrupoResponse vistaDe(
            VotacionIndice votacion,
            MembresiaGrupo membresia) {

        String miVoto = votacion.getVotos().stream()
                .filter(v -> membresia.getParticipanteId()
                        .equals(v.getPadreId()))
                .map(VotacionIndice.Voto::getIndice)
                .findFirst()
                .orElse(null);

        int cantidadParticipantes = membresiaRepository
                .findByGrupoIdAndActivoTrue(votacion.getGrupoId())
                .size();

        boolean puedeVotar =
                VotacionIndice.ABIERTA.equals(votacion.getEstado())
                        && Instant.now().isBefore(
                        votacion.getFechaVencimiento());

        boolean puedeDesempatar =
                VotacionIndice.PENDIENTE_DESEMPATE.equals(
                        votacion.getEstado())
                        && membresia.getRol() == Rol.ADMINISTRADOR;

        return new VotacionGrupoResponse(
                votacion.getId(),
                votacion.getGrupoId(),
                votacion.getCicloLectivoId(),
                votacion.getEstado(),
                votacion.getFechaApertura(),
                votacion.getFechaVencimiento(),
                votacion.getFechaCierre(),
                resultados(votacion),
                miVoto,
                votacion.getVotos().size(),
                cantidadParticipantes,
                votacion.getIndiceElegido(),
                votacion.getCantidadUnidades(),
                puedeVotar,
                puedeDesempatar);
    }
}
