package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.FotoUsuario;
import com.despreocupate.despreocupate.entity.Pago;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.PagoRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Opciones de "Mi perfil" que son iguales para pacientes y profesionales:
 * cambiar la contraseña, la foto de perfil y el historial de pagos (paciente) o de cobros (profesional).
 */
@Service
public class CuentaService {

    private static final List<String> TIPOS_FOTO = List.of("image/jpeg", "image/png", "image/webp");
    private static final int MAXIMO_FOTO = 2 * 1024 * 1024;
    // La misma regla que al registrarse (AuthService)
    private static final int LONGITUD_MINIMA_CONTRASENA = 6;

    private final AuthService authService;
    private final UsuarioRepository usuarioRepository;
    private final FotoUsuarioRepository fotoUsuarioRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final PagoRepository pagoRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public CuentaService(
            AuthService authService,
            UsuarioRepository usuarioRepository,
            FotoUsuarioRepository fotoUsuarioRepository,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            PagoRepository pagoRepository
    ) {
        this.authService = authService;
        this.usuarioRepository = usuarioRepository;
        this.fotoUsuarioRepository = fotoUsuarioRepository;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.pagoRepository = pagoRepository;
    }

    // ---------- Contraseña ----------

    @Transactional
    public void cambiarContrasena(String token, String actual, String nueva) {
        Usuario usuario = authService.validarSesion(token);

        if (actual == null || !passwordEncoder.matches(actual, usuario.getContrasenya())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }
        if (nueva == null || nueva.length() < LONGITUD_MINIMA_CONTRASENA) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos " + LONGITUD_MINIMA_CONTRASENA + " caracteres.");
        }
        if (passwordEncoder.matches(nueva, usuario.getContrasenya())) {
            throw new IllegalArgumentException("La nueva contraseña tiene que ser distinta de la actual.");
        }

        usuario.setContrasenya(passwordEncoder.encode(nueva));
        usuarioRepository.save(usuario);
    }

    // ---------- Foto de perfil ----------

    @Transactional
    public void guardarFoto(String token, String imagenDataUrl) {
        Usuario usuario = authService.validarSesion(token);
        ArchivoSubido archivo = ArchivoSubido.desdeDataUrl(imagenDataUrl, TIPOS_FOTO, MAXIMO_FOTO);

        FotoUsuario foto = fotoUsuarioRepository.findById(usuario.getIdUsuario()).orElseGet(FotoUsuario::new);
        foto.setIdUsuario(usuario.getIdUsuario());
        foto.setImagen(archivo.contenido());
        foto.setTipo(archivo.tipo());
        foto.setFechaActualizacion(LocalDateTime.now(ZoneId.of("Europe/Madrid")));
        fotoUsuarioRepository.save(foto);
    }

    @Transactional
    public void borrarFoto(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (fotoUsuarioRepository.existsById(usuario.getIdUsuario())) {
            fotoUsuarioRepository.deleteById(usuario.getIdUsuario());
        }
    }

    // La foto de cualquier usuario (se ve en las tarjetas de los profesionales, en los mensajes...)
    @Transactional(readOnly = true)
    public FotoUsuario obtenerFoto(Integer idUsuario) {
        return fotoUsuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Este usuario no tiene foto."));
    }

    // Datos de la propia cuenta para la pantalla de perfil (de momento, si tiene foto)
    @Transactional(readOnly = true)
    public Map<String, Object> resumenCuenta(String token) {
        Usuario usuario = authService.validarSesion(token);
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idUsuario", usuario.getIdUsuario());
        datos.put("rol", usuario.getRol());
        datos.put("conFoto", fotoUsuarioRepository.existsById(usuario.getIdUsuario()));
        return datos;
    }

    // ---------- Pagos y cobros ----------

    // Paciente: lo que ha pagado. Profesional: lo que ha cobrado por sus citas.
    @Transactional(readOnly = true)
    public Map<String, Object> listarPagos(String token) {
        Usuario usuario = authService.validarSesion(token);
        List<Pago> pagos;
        boolean esPaciente = "paciente".equalsIgnoreCase(usuario.getRol());

        if (esPaciente) {
            Integer idPaciente = pacienteRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("Ficha de paciente no encontrada."))
                    .getIdPaciente();
            pagos = pagoRepository.findByPacienteIdPacienteOrderByIdPagoDesc(idPaciente);
        } else if ("profesional".equalsIgnoreCase(usuario.getRol())) {
            Integer idProfesional = profesionalRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("Ficha de profesional no encontrada."))
                    .getIdProfesional();
            pagos = pagoRepository.findByProfesionalIdProfesionalOrderByIdPagoDesc(idProfesional);
        } else {
            throw new IllegalArgumentException("Esta opción es solo para pacientes y profesionales.");
        }

        BigDecimal total = BigDecimal.ZERO;
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Pago pago : pagos) {
            // Los intentos que no se llegaron a pagar no interesan
            if (!"pagado".equals(pago.getEstado()) && !"reembolsado".equals(pago.getEstado())) {
                continue;
            }
            if ("pagado".equals(pago.getEstado())) {
                total = total.add(pago.getCantidad());
            }
            Usuario otro = esPaciente ? pago.getProfesional().getUsuario() : pago.getPaciente().getUsuario();
            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("idPago", pago.getIdPago());
            datos.put("persona", otro.getNombre() + " " + otro.getApellidos());
            datos.put("especialidad", pago.getProfesional().getEspecialidad());
            datos.put("importe", pago.getCantidad());
            datos.put("estado", pago.getEstado());
            datos.put("metodo", pago.getMetodoPago());
            datos.put("fechaPago", pago.getFechaPago());
            datos.put("fechaCita", pago.getCita() != null ? pago.getCita().getFecha() : null);
            lista.add(datos);
        }

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("rol", esPaciente ? "paciente" : "profesional");
        datos.put("total", total);
        datos.put("pagos", lista);
        return datos;
    }
}
