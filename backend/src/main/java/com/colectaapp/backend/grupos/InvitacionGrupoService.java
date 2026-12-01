package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class InvitacionGrupoService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final ZoneId ZONA_ARGENTINA =
            ZoneId.of("America/Argentina/Buenos_Aires");

    private final InvitacionGrupoRepository invitacionRepository;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;

    public InvitacionGrupoService(
            InvitacionGrupoRepository invitacionRepository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository) {

        this.invitacionRepository = invitacionRepository;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
    }

    @Transactional
    public InvitacionGrupoResponse generarInvitacion(
            String grupoId,
            String participanteId) {

        verificarAdministrador(grupoId, participanteId);

        if (!invitacionRepository
                .findByGrupoIdAndActivaTrue(grupoId)
                .isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El grupo ya tiene una invitación no revocada.");
        }

        return crearInvitacion(grupoId, participanteId);
    }

    @Transactional
    public InvitacionGrupoResponse regenerarInvitacion(
            String grupoId,
            String participanteId) {

        verificarAdministrador(grupoId, participanteId);

        Instant ahora = Instant.now();

        var invitaciones = invitacionRepository
                .findByGrupoIdAndActivaTrue(grupoId);

        for (InvitacionGrupo invitacion : invitaciones) {

            invitacion.setActiva(false);
            invitacion.setFechaRevocacion(ahora);

            invitacionRepository.save(invitacion);
        }

        return crearInvitacion(grupoId, participanteId);
    }

    public InvitacionGrupo validarCodigo(String codigo) {

        if (codigo == null || codigo.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El código de invitación es obligatorio.");
        }

        String codigoHash = calcularHash(codigo.trim());

        InvitacionGrupo invitacion = invitacionRepository
                .findByCodigoHash(codigoHash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Código de invitación inválido."));

        if (!invitacion.isActiva()) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "El código de invitación fue revocado.");
        }

        if (invitacion.getFechaExpiracion() == null
                || !Instant.now().isBefore(
                invitacion.getFechaExpiracion())) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "El código de invitación está vencido.");
        }

        verificarGrupoActivo(invitacion.getGrupoId());

        return invitacion;
    }

    private InvitacionGrupoResponse crearInvitacion(
            String grupoId,
            String participanteId) {

        String codigo;
        String codigoHash;

        do {
            codigo = generarCodigoSeguro();
            codigoHash = calcularHash(codigo);

        } while (invitacionRepository
                .existsByCodigoHash(codigoHash));

        Instant ahora = Instant.now();

        InvitacionGrupo invitacion = new InvitacionGrupo();

        invitacion.setGrupoId(grupoId);
        invitacion.setCreadaPor(participanteId);
        invitacion.setCodigoHash(codigoHash);
        invitacion.setFechaCreacion(ahora);

        invitacion.setFechaExpiracion(
                ahora.atZone(ZONA_ARGENTINA)
                        .plusMonths(6)
                        .toInstant());

        invitacion.setActiva(true);

        invitacion = invitacionRepository.save(invitacion);

        return new InvitacionGrupoResponse(
                invitacion.getGrupoId(),
                codigo,
                invitacion.getFechaCreacion(),
                invitacion.getFechaExpiracion());
    }

    private String generarCodigoSeguro() {

        byte[] bytes = new byte[16];

        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String calcularHash(String codigo) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    codigo.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "No se pudo calcular el hash del código.", e);
        }
    }

    private void verificarGrupoActivo(String grupoId) {

        grupoRepository.findById(grupoId)
                .filter(Grupo::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El grupo no existe o está inactivo."));
    }

    private void verificarAdministrador(
            String grupoId,
            String participanteId) {

        verificarGrupoActivo(grupoId);

        participanteRepository.findById(participanteId)
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El participante no existe o está inactivo."));

        membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId, participanteId)
                .filter(MembresiaGrupo::isActivo)
                .filter(m -> m.getRol() == Rol.ADMINISTRADOR)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No tiene permisos para gestionar invitaciones."));
    }

    public record InvitacionGrupoResponse(
            String grupoId,
            String codigo,
            Instant fechaCreacion,
            Instant fechaExpiracion) {
    }
}