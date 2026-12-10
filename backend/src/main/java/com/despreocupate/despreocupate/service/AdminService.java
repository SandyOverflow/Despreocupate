package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.DocumentoProfesional;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.DocumentoProfesionalRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Tareas del administrador: de momento, revisar a los profesionales que se registran
// y marcarlos como verificados cuando se ha comprobado su titulación y colegiación.
@Service
public class AdminService {

    private final AuthService authService;
    private final ProfesionalRepository profesionalRepository;
    private final DocumentoProfesionalRepository documentoProfesionalRepository;
    private final FotoUsuarioRepository fotoUsuarioRepository;

    public AdminService(
            AuthService authService,
            ProfesionalRepository profesionalRepository,
            DocumentoProfesionalRepository documentoProfesionalRepository,
            FotoUsuarioRepository fotoUsuarioRepository
    ) {
        this.authService = authService;
        this.profesionalRepository = profesionalRepository;
        this.documentoProfesionalRepository = documentoProfesionalRepository;
        this.fotoUsuarioRepository = fotoUsuarioRepository;
    }

    // Primero los pendientes de verificar y, dentro de cada grupo, por orden de registro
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
        Profesional profesional = profesionalRepository.findById(idProfesional)
                .orElseThrow(() -> new IllegalArgumentException("Profesional no encontrado."));

        profesional.setVerificado(verificado);
        return mapearProfesional(profesionalRepository.save(profesional));
    }

    // El título o la colegiación que subió el profesional al registrarse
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
        return datos;
    }
}
