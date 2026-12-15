package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.DocumentoProfesional;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.DocumentoProfesionalRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.SesionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Verificar y cancelar profesionales (admin)
@Service
public class AdminService {

    private final AuthService authService;
    private final ProfesionalRepository profesionalRepository;
    private final DocumentoProfesionalRepository documentoProfesionalRepository;
    private final FotoUsuarioRepository fotoUsuarioRepository;
    private final SesionRepository sesionRepository;

    static final int MAXIMO_MOTIVO = 1000;

    public AdminService(
            AuthService authService,
            ProfesionalRepository profesionalRepository,
            DocumentoProfesionalRepository documentoProfesionalRepository,
            FotoUsuarioRepository fotoUsuarioRepository,
            SesionRepository sesionRepository
    ) {
        this.authService = authService;
        this.profesionalRepository = profesionalRepository;
        this.documentoProfesionalRepository = documentoProfesionalRepository;
        this.fotoUsuarioRepository = fotoUsuarioRepository;
        this.sesionRepository = sesionRepository;
    }

    // Primero los pendientes, luego por orden de registro
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarProfesionales(String token) {
        comprobarAdmin(token);
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (Profesional profesional : profesionalRepository.findAll(Sort.by("verificado", "idProfesional"))) {
            resultado.add(mapearProfesional(profesional));
        }
        return resultado;
    }

    @Transactional
    public Map<String, Object> cambiarVerificacion(String token, Integer idProfesional, Boolean verificado) {
        comprobarAdmin(token);
        if (verificado == null) {
            throw new IllegalArgumentException("Debes indicar si el profesional queda verificado o no.");
        }
        Profesional profesional = buscarProfesional(idProfesional);
        if (Boolean.TRUE.equals(profesional.getCancelado())) {
            throw new IllegalArgumentException("La cuenta de este profesional está cancelada. Reactívala antes de verificarla.");
        }

        profesional.setVerificado(verificado);
        return mapearProfesional(profesionalRepository.save(profesional));
    }

    // Cancelar cuenta: deja de salir a los pacientes y se cierran sus sesiones
    @Transactional
    public Map<String, Object> cancelarCuenta(String token, Integer idProfesional, String motivo) {
        comprobarAdmin(token);
        String motivoLimpio = motivo == null ? "" : motivo.trim();
        if (motivoLimpio.isEmpty()) {
            throw new IllegalArgumentException("Escribe el motivo de la cancelación.");
        }
        if (motivoLimpio.length() > MAXIMO_MOTIVO) {
            throw new IllegalArgumentException("El motivo no puede tener más de " + MAXIMO_MOTIVO + " caracteres.");
        }

        Profesional profesional = buscarProfesional(idProfesional);
        profesional.setCancelado(true);
        profesional.setVerificado(false);
        profesional.setMotivoCancelacion(motivoLimpio);
        profesional.setFechaCancelacion(LocalDate.now());
        Profesional guardado = profesionalRepository.save(profesional);

        sesionRepository.deleteByUsuarioIdUsuario(profesional.getUsuario().getIdUsuario());
        return mapearProfesional(guardado);
    }

    // Reactivar: vuelve a pendiente de verificar
    @Transactional
    public Map<String, Object> reactivarCuenta(String token, Integer idProfesional) {
        comprobarAdmin(token);
        Profesional profesional = buscarProfesional(idProfesional);
        profesional.setCancelado(false);
        profesional.setMotivoCancelacion(null);
        profesional.setFechaCancelacion(null);
        return mapearProfesional(profesionalRepository.save(profesional));
    }

    // Aprobar: los datos nuevos pasan a ser los del profesional
    @Transactional
    public Map<String, Object> aprobarCambio(String token, Integer idProfesional) {
        comprobarAdmin(token);
        Profesional profesional = buscarConCambioPendiente(idProfesional);
        profesional.setEspecialidad(profesional.getEspecialidadNueva());
        profesional.setTitulacion(profesional.getTitulacionNueva());
        profesional.setNumeroColegiado(profesional.getNumeroColegiadoNuevo());
        profesional.setAnyosExperiencia(profesional.getAnyosExperienciaNuevo());
        profesional.setMotivoRechazoCambio(null);
        ProfesionalService.borrarCambioPendiente(profesional);
        return mapearProfesional(profesionalRepository.save(profesional));
    }

    // Rechazar: se quedan los datos de antes y el profesional ve el motivo en su perfil
    @Transactional
    public Map<String, Object> rechazarCambio(String token, Integer idProfesional, String motivo) {
        comprobarAdmin(token);
        String motivoLimpio = motivo == null ? "" : motivo.trim();
        if (motivoLimpio.isEmpty()) {
            throw new IllegalArgumentException("Escribe el motivo del rechazo.");
        }
        if (motivoLimpio.length() > MAXIMO_MOTIVO) {
            throw new IllegalArgumentException("El motivo no puede tener más de " + MAXIMO_MOTIVO + " caracteres.");
        }
        Profesional profesional = buscarConCambioPendiente(idProfesional);
        profesional.setMotivoRechazoCambio(motivoLimpio);
        ProfesionalService.borrarCambioPendiente(profesional);
        return mapearProfesional(profesionalRepository.save(profesional));
    }

    private Profesional buscarConCambioPendiente(Integer idProfesional) {
        Profesional profesional = buscarProfesional(idProfesional);
        if (!Boolean.TRUE.equals(profesional.getCambioPendiente())) {
            throw new IllegalArgumentException("Este profesional no tiene ningún cambio pendiente de revisar.");
        }
        return profesional;
    }

    private Profesional buscarProfesional(Integer idProfesional) {
        return profesionalRepository.findById(idProfesional)
                .orElseThrow(() -> new IllegalArgumentException("Profesional no encontrado."));
    }

    // Documento que subió al registrarse
    @Transactional(readOnly = true)
    public DocumentoProfesional obtenerDocumento(String token, Integer idProfesional) {
        comprobarAdmin(token);
        return documentoProfesionalRepository.findById(idProfesional)
                .orElseThrow(() -> new IllegalArgumentException("Este profesional no ha subido ningún documento."));
    }

    private void comprobarAdmin(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (!"admin".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("El usuario autenticado no tiene rol de administrador.");
        }
    }

    private Map<String, Object> mapearProfesional(Profesional profesional) {
        Usuario usuario = profesional.getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idProfesional", profesional.getIdProfesional());
        datos.put("nombre", usuario.getNombre());
        datos.put("apellidos", usuario.getApellidos());
        datos.put("email", usuario.getEmail());
        datos.put("fechaRegistro", usuario.getFechaRegistro());
        datos.put("especialidad", profesional.getEspecialidad());
        datos.put("numeroColegiado", profesional.getNumeroColegiado());
        datos.put("titulacion", profesional.getTitulacion());
        datos.put("anyosExperiencia", profesional.getAnyosExperiencia());
        datos.put("ciudad", profesional.getCiudad());
        datos.put("documentoAcreditativo", profesional.getDocumentoAcreditativo());
        datos.put("tieneDocumento", documentoProfesionalRepository.existsById(profesional.getIdProfesional()));
        datos.put("idUsuario", usuario.getIdUsuario());
        datos.put("conFoto", fotoUsuarioRepository.existsById(usuario.getIdUsuario()));
        datos.put("verificado", profesional.getVerificado());
        datos.put("cancelado", Boolean.TRUE.equals(profesional.getCancelado()));
        datos.put("motivoCancelacion", profesional.getMotivoCancelacion());
        datos.put("fechaCancelacion", profesional.getFechaCancelacion());
        datos.put("cambioPendiente", ProfesionalService.mapearCambioPendiente(profesional));
        return datos;
    }
}
