package com.colectaapp.backend.participantes;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.aportes.Aporte;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.colectas.Colecta;
import com.colectaapp.backend.colectas.ColectaRepository;
import com.colectaapp.backend.congelamiento.PrecioReferencia;
import com.colectaapp.backend.congelamiento.PrecioReferenciaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ParticipanteServiceTest {

    private static final String CARLOS_ID = "carlos-id";
    private static final String MARIA_ID = "maria-id";
    private static final String ADMIN_ID = "admin-id";
    private static final String CARLOS_EMAIL = "carlos@test.com";
    private static final String MARIA_EMAIL = "maria@test.com";
    private static final String ADMIN_EMAIL = "admin@test.com";

    private ParticipanteRepository repository;
    private CicloLectivoRepository cicloRepository;
    private ColectaRepository colectaRepository;
    private PrecioReferenciaRepository precioRepository;
    private ParticipanteService service;
    private Participante carlos;
    private Participante maria;

    @BeforeEach
    void preparar() {
        repository = mock(ParticipanteRepository.class);
        cicloRepository = mock(CicloLectivoRepository.class);
        colectaRepository = mock(ColectaRepository.class);
        precioRepository = mock(PrecioReferenciaRepository.class);

        service = new ParticipanteService(
                repository, cicloRepository,
                colectaRepository, precioRepository);

        carlos = participante(CARLOS_ID, CARLOS_EMAIL, Rol.PARTICIPANTE);
        maria = participante(MARIA_ID, MARIA_EMAIL, Rol.PARTICIPANTE);
        Participante admin = participante(
                ADMIN_ID, ADMIN_EMAIL, Rol.ADMINISTRADOR);

        when(repository.findByEmail(CARLOS_EMAIL))
                .thenReturn(Optional.of(carlos));
        when(repository.findByEmail(MARIA_EMAIL))
                .thenReturn(Optional.of(maria));
        when(repository.findByEmail(ADMIN_EMAIL))
                .thenReturn(Optional.of(admin));
        when(repository.findById(CARLOS_ID))
                .thenReturn(Optional.of(carlos));
        when(repository.findById(MARIA_ID))
                .thenReturn(Optional.of(maria));
        when(repository.save(any(Participante.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void participantePuedeActualizarSuPropiaInformacion() {
        Participante datos = new Participante();
        datos.setNombre("Carlos actualizado");
        datos.setApellido("Fernández");

        Participante actualizado = service.actualizar(
                CARLOS_ID, datos, CARLOS_EMAIL);

        assertThat(actualizado.getNombre())
                .isEqualTo("Carlos actualizado");

        verify(repository).save(carlos);
    }

    @Test
    void participanteNoPuedeActualizarInformacionDeOtro() {
        Participante datos = new Participante();
        datos.setNombre("Nombre modificado");

        assertThatThrownBy(() ->
                service.actualizar(MARIA_ID, datos, CARLOS_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error))
                        .isEqualTo(HttpStatus.FORBIDDEN.value()));

        verify(repository, never()).save(any(Participante.class));
    }

    @Test
    void administradorPuedeActualizarOtroParticipante() {
        Participante datos = new Participante();
        datos.setNombre("Nombre administrado");

        Participante actualizado = service.actualizar(
                MARIA_ID, datos, ADMIN_EMAIL);

        assertThat(actualizado.getNombre())
                .isEqualTo("Nombre administrado");

        verify(repository).save(maria);
    }

    @Test
    void participantePuedeAgregarBeneficiarioPropio() {
        Beneficiario beneficiario = new Beneficiario(
                "Hijo", LocalDate.of(2018, 4, 12));

        Participante actualizado = service.agregarBeneficiario(
                CARLOS_ID, beneficiario, CARLOS_EMAIL);

        assertThat(actualizado.getHijos())
                .containsExactly(beneficiario);

        assertThat(beneficiario.getId()).isNotBlank();

        verify(repository).save(carlos);
    }

    @Test
    void padreSolicitaCambioSinModificarLaFechaVigente() {
        carlos.getHijos().add(
                new Beneficiario("Hijo", LocalDate.of(2018, 4, 12)));

        Participante actualizado = service.solicitarCambioFecha(
                CARLOS_ID, 0, LocalDate.of(2018, 5, 2), CARLOS_EMAIL);

        assertThat(actualizado.getHijos().get(0).getFechaNacimiento())
                .isEqualTo(LocalDate.of(2018, 4, 12));

        assertThat(actualizado.getHijos().get(0).getFechaNacimientoSolicitada())
                .isEqualTo(LocalDate.of(2018, 5, 2));
    }

    @Test
    void actualizacionGeneralDelPadreNoPuedeAplicarLaFechaDirectamente() {
        Beneficiario hijo = new Beneficiario(
                "Hijo", LocalDate.of(2018, 4, 12));

        hijo.setId("hijo-123");
        carlos.getHijos().add(hijo);

        Participante datos = new Participante();
        datos.setHijos(List.of(
                new Beneficiario("Hijo", LocalDate.of(2018, 5, 2))));

        Participante actualizado = service.actualizar(
                CARLOS_ID, datos, CARLOS_EMAIL);

        assertThat(actualizado.getHijos().get(0).getFechaNacimiento())
                .isEqualTo(LocalDate.of(2018, 4, 12));

        assertThat(actualizado.getHijos().get(0).getFechaNacimientoSolicitada())
                .isEqualTo(LocalDate.of(2018, 5, 2));

        assertThat(actualizado.getHijos().get(0).getId())
                .isEqualTo("hijo-123");
    }

    @Test
    void soloAdministradorPuedeAprobarLaSolicitud() {
        carlos.getHijos().add(
                new Beneficiario("Hijo", LocalDate.of(2018, 4, 12)));

        carlos.getHijos().get(0)
                .setFechaNacimientoSolicitada(LocalDate.of(2018, 5, 2));

        assertThatThrownBy(() ->
                service.aprobarCambioFecha(CARLOS_ID, 0, CARLOS_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error))
                        .isEqualTo(HttpStatus.FORBIDDEN.value()));

        assertThat(carlos.getHijos().get(0).getFechaNacimiento())
                .isEqualTo(LocalDate.of(2018, 4, 12));
    }

    @Test
    void aprobarCambioActualizaFechaYDescongelaSiTodaviaNoHuboAportes() {
        Beneficiario hijo = new Beneficiario(
                "Hijo", LocalDate.of(2018, 4, 12));

        hijo.setFechaNacimientoSolicitada(LocalDate.of(2018, 5, 2));
        carlos.getHijos().add(hijo);

        Colecta colecta = colectaSinAportes();
        colecta.setMontoIndividualPesos(1500);
        colecta.setIndiceReferencia("nafta_ypf");
        colecta.setCantidadUnidades(5.0);

        when(cicloRepository.findAllLegados())
                .thenReturn(List.of(new CicloLectivo("ciclo", 2018, true)));

        when(colectaRepository.findByCicloLectivo(2018))
                .thenReturn(List.of(colecta));

        PrecioReferencia precio = new PrecioReferencia();

        when(precioRepository.findByColectaId("colecta"))
                .thenReturn(Optional.of(precio));

        service.aprobarCambioFecha(CARLOS_ID, 0, ADMIN_EMAIL);

        assertThat(hijo.getFechaNacimiento())
                .isEqualTo(LocalDate.of(2018, 5, 2));

        assertThat(hijo.getFechaNacimientoSolicitada()).isNull();

        assertThat(colecta.getFechaCumpleanos())
                .isEqualTo(LocalDate.of(2018, 5, 2));

        assertThat(colecta.getMontoIndividualPesos()).isZero();
        assertThat(colecta.getIndiceReferencia()).isNull();
        assertThat(colecta.getCantidadUnidades()).isNull();

        verify(precioRepository).delete(precio);
        verify(colectaRepository).save(colecta);
    }

    @Test
    void aprobarCambioMantieneColectaYCongelamientoSiYaHuboAportes() {
        Beneficiario hijo = new Beneficiario(
                "Hijo", LocalDate.of(2018, 4, 12));

        hijo.setFechaNacimientoSolicitada(LocalDate.of(2018, 5, 2));
        carlos.getHijos().add(hijo);

        Colecta colecta = colectaSinAportes();
        colecta.setMontoIndividualPesos(1500);

        colecta.setAportes(new ArrayList<>(List.of(
                new Aporte(MARIA_ID, true, 1500, "2018-04-10", true))));

        when(cicloRepository.findAllLegados())
                .thenReturn(List.of(new CicloLectivo("ciclo", 2018, true)));

        when(colectaRepository.findByCicloLectivo(2018))
                .thenReturn(List.of(colecta));

        service.aprobarCambioFecha(CARLOS_ID, 0, ADMIN_EMAIL);

        assertThat(colecta.getFechaCumpleanos())
                .isEqualTo(LocalDate.of(2018, 4, 12));

        assertThat(colecta.getMontoIndividualPesos())
                .isEqualTo(1500);

        verify(colectaRepository, never()).save(any(Colecta.class));
        verify(precioRepository, never()).delete(any(PrecioReferencia.class));
    }

    @Test
    void participanteNoPuedeAgregarBeneficiarioAOtro() {
        Beneficiario beneficiario = new Beneficiario(
                "Hijo", LocalDate.of(2018, 4, 12));

        assertThatThrownBy(() ->
                service.agregarBeneficiario(
                        MARIA_ID, beneficiario, CARLOS_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error))
                        .isEqualTo(HttpStatus.FORBIDDEN.value()));

        verify(repository, never()).save(any(Participante.class));
    }

    @Test
    void cadaBeneficiarioNuevoTieneUuidDiferente() {
        Beneficiario primero = new Beneficiario("Ana", LocalDate.of(2018, 4, 12));
        Beneficiario segundo = new Beneficiario("Juan", LocalDate.of(2019, 5, 2));
        primero.setId("id-enviado-por-cliente");
        service.agregarBeneficiario(CARLOS_ID, primero, CARLOS_EMAIL);
        service.agregarBeneficiario(CARLOS_ID, segundo, CARLOS_EMAIL);
        assertThat(java.util.UUID.fromString(primero.getId())).isNotNull();
        assertThat(java.util.UUID.fromString(segundo.getId())).isNotNull();
        assertThat(primero.getId()).isNotEqualTo(segundo.getId());
    }

    @Test
    void administradorConservaIdAlActualizarFecha() {
        Beneficiario hijo = hijoConId("hijo-1", "Ana");
        carlos.getHijos().add(hijo);
        Beneficiario enviado = hijoConId("hijo-1", "Ana");
        enviado.setFechaNacimiento(LocalDate.of(2018, 5, 2));
        when(cicloRepository.findAllLegados()).thenReturn(List.of());
        service.actualizar(CARLOS_ID, datosConHijos(enviado), ADMIN_EMAIL);
        assertThat(carlos.getHijos().get(0)).isSameAs(hijo);
        assertThat(hijo.getId()).isEqualTo("hijo-1");
        assertThat(hijo.getFechaNacimiento()).isEqualTo(LocalDate.of(2018, 5, 2));
    }

    @Test
    void padreIdentificaHijosAunqueLleguenEnOtroOrden() {
        Beneficiario primero = hijoConId("hijo-1", "Ana");
        Beneficiario segundo = hijoConId("hijo-2", "Juan");
        carlos.getHijos().addAll(List.of(primero, segundo));
        Beneficiario enviado = hijoConId("hijo-2", "Juan");
        enviado.setFechaNacimiento(LocalDate.of(2018, 5, 2));
        service.actualizar(CARLOS_ID, datosConHijos(enviado, hijoConId("hijo-1", "Ana")), CARLOS_EMAIL);
        assertThat(primero.getFechaNacimientoSolicitada()).isNull();
        assertThat(segundo.getFechaNacimientoSolicitada()).isEqualTo(LocalDate.of(2018, 5, 2));
        assertThat(carlos.getHijos()).containsExactly(primero, segundo);
    }

    @Test
    void administradorIdentificaHijosAunqueLleguenEnOtroOrden() {
        Beneficiario primero = hijoConId("hijo-1", "Ana");
        Beneficiario segundo = hijoConId("hijo-2", "Juan");
        carlos.getHijos().addAll(List.of(primero, segundo));
        Beneficiario enviado = hijoConId("hijo-2", "Juan");
        enviado.setFechaNacimiento(LocalDate.of(2018, 5, 2));
        when(cicloRepository.findAllLegados()).thenReturn(List.of());
        service.actualizar(CARLOS_ID, datosConHijos(enviado, hijoConId("hijo-1", "Ana")), ADMIN_EMAIL);
        assertThat(primero.getFechaNacimiento()).isEqualTo(LocalDate.of(2018, 4, 12));
        assertThat(segundo.getFechaNacimiento()).isEqualTo(LocalDate.of(2018, 5, 2));
        assertThat(carlos.getHijos()).containsExactly(primero, segundo);
        assertThat(segundo.getId()).isEqualTo("hijo-2");
    }

    @Test
    void padreNoPuedeEnviarDosVecesElMismoId() {
        carlos.getHijos().addAll(List.of(hijoConId("hijo-1", "Ana"), hijoConId("hijo-2", "Juan")));
        Beneficiario enviado = hijoConId("hijo-1", "Ana");
        enviado.setFechaNacimiento(LocalDate.of(2018, 5, 2));
        assertThatThrownBy(() -> service.actualizar(CARLOS_ID,
                datosConHijos(enviado, enviado), CARLOS_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error)).isEqualTo(400));
        assertThat(carlos.getHijos().get(0).getFechaNacimientoSolicitada()).isNull();
        verify(repository, never()).save(any(Participante.class));
    }

    @Test
    void administradorNoPuedeEnviarDosVecesElMismoId() {
        carlos.getHijos().addAll(List.of(hijoConId("hijo-1", "Ana"), hijoConId("hijo-2", "Juan")));
        Beneficiario enviado = hijoConId("hijo-1", "Ana");
        enviado.setFechaNacimiento(LocalDate.of(2018, 5, 2));
        assertThatThrownBy(() -> service.actualizar(CARLOS_ID,
                datosConHijos(enviado, enviado), ADMIN_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error)).isEqualTo(400));
        assertThat(carlos.getHijos().get(0).getFechaNacimiento()).isEqualTo(LocalDate.of(2018, 4, 12));
        verify(repository, never()).save(any(Participante.class));
        verify(colectaRepository, never()).save(any(Colecta.class));
    }

    @Test
    void padreNoPuedeEnviarIdDeHijoAjeno() {
        carlos.getHijos().add(hijoConId("hijo-1", "Ana"));
        maria.getHijos().add(hijoConId("hijo-2", "Ana"));
        assertThatThrownBy(() -> service.actualizar(CARLOS_ID,
                datosConHijos(hijoConId("hijo-2", "Ana")), CARLOS_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error)).isEqualTo(400));
        verify(repository, never()).save(any(Participante.class));
    }

    @Test
    void administradorNoPuedeAsignarIdDeHijoAjeno() {
        carlos.getHijos().add(hijoConId("hijo-1", "Ana"));
        maria.getHijos().add(hijoConId("hijo-2", "Ana"));
        assertThatThrownBy(() -> service.actualizar(CARLOS_ID,
                datosConHijos(hijoConId("hijo-2", "Ana")), ADMIN_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error)).isEqualTo(400));
        verify(repository, never()).save(any(Participante.class));
    }

    @Test
    void padreConservaHijosAlActualizarDatosPersonales() {
        Beneficiario hijo = hijoConId("hijo-1", "Ana");
        carlos.getHijos().add(hijo);
        Participante datos = new Participante();
        datos.setNombre("Carlos actualizado");
        service.actualizar(CARLOS_ID, datos, CARLOS_EMAIL);
        assertThat(carlos.getHijos()).containsExactly(hijo);
        assertThat(hijo.getId()).isEqualTo("hijo-1");
    }

    @Test
    void administradorConservaHijosAlActualizarDatosPersonales() {
        Beneficiario hijo = hijoConId("hijo-1", "Ana");
        carlos.getHijos().add(hijo);
        Participante datos = new Participante();
        datos.setNombre("Carlos actualizado");
        datos.setHijos(List.of());
        service.actualizar(CARLOS_ID, datos, ADMIN_EMAIL);
        assertThat(carlos.getHijos()).containsExactly(hijo);
        assertThat(hijo.getId()).isEqualTo("hijo-1");
    }
    @Test
    void administradorLegadoNoPuedeConsultarCuentaIndependiente() {

        maria.setAccesoLegado(false);

        assertThatThrownBy(() ->
                service.buscarParticipanteLegado(MARIA_ID))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error))
                        .isEqualTo(404));
    }

    @Test
    void administradorLegadoNoPuedeModificarCuentaIndependiente() {

        maria.setAccesoLegado(false);

        Participante datos = new Participante();
        datos.setNombre("Nombre modificado");

        assertThatThrownBy(() ->
                service.actualizar(MARIA_ID, datos, ADMIN_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(estado(error))
                        .isEqualTo(404));

        verify(repository, never()).save(any(Participante.class));
    }

    @Test
    void cuentaIndependientePuedeAgregarSuPropioHijo() {

        carlos.setAccesoLegado(false);

        Beneficiario hijo = new Beneficiario(
                "Ana", LocalDate.of(2018, 4, 12));

        Participante actualizado = service.agregarBeneficiario(
                CARLOS_ID, hijo, CARLOS_EMAIL);

        assertThat(actualizado.getHijos()).containsExactly(hijo);
        assertThat(hijo.getId()).isNotBlank();

        verify(repository).save(carlos);
    }

    private static Beneficiario hijoConId(String id, String nombre) {
        Beneficiario hijo = new Beneficiario(nombre, LocalDate.of(2018, 4, 12));
        hijo.setId(id);
        return hijo;
    }

    private static Participante datosConHijos(Beneficiario... hijos) {
        Participante datos = new Participante();
        datos.setHijos(List.of(hijos));
        return datos;
    }

    private static Participante participante(
            String id, String email, Rol rol) {

        Participante participante = new Participante();
        participante.setId(id);
        participante.setEmail(email);
        participante.setRol(rol);
        participante.setAccesoLegado(true);

        return participante;
    }

    private Colecta colectaSinAportes() {
        Colecta colecta = new Colecta();
        colecta.setId("colecta");
        colecta.setCicloLectivo(2018);
        colecta.setFechaCumpleanos(LocalDate.of(2018, 4, 12));
        colecta.setEstadoColecta("en_recaudacion");
        colecta.setActivo(true);
        colecta.setPadreId(CARLOS_ID);
        colecta.setBeneficiarioNombre("Hijo");

        return colecta;
    }

    private static int estado(Throwable error) {
        return ((ResponseStatusException) error)
                .getStatusCode().value();
    }
}
