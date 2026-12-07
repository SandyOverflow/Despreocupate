// Vacío = el mismo servidor que sirve la página (vale en local y en Northflank)
const API_BASE_URL = "";
const CLAVE_TOKEN = "despreocupate_token";
const CLAVE_USUARIO = "despreocupate_usuario";

function guardarSesion(respuestaLogin) {
    if (respuestaLogin && respuestaLogin.token) {
        localStorage.setItem(CLAVE_TOKEN, respuestaLogin.token);
    }
    if (respuestaLogin && respuestaLogin.usuario) {
        localStorage.setItem(CLAVE_USUARIO, JSON.stringify(respuestaLogin.usuario));
    }
}

function obtenerToken() {
    return localStorage.getItem(CLAVE_TOKEN) || "";
}

function obtenerUsuarioSesion() {
    const raw = localStorage.getItem(CLAVE_USUARIO);
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch {
        return null;
    }
}

function limpiarSesion() {
    localStorage.removeItem(CLAVE_TOKEN);
    localStorage.removeItem(CLAVE_USUARIO);
}

function obtenerCabecerasAuth(incluirJson = true) {
    const headers = {};
    if (incluirJson) {
        headers["Content-Type"] = "application/json; charset=utf-8";
    }
    const token = obtenerToken();
    if (token) {
        headers["Authorization"] = `Bearer ${token}`;
    }
    return headers;
}

async function apiFetch(ruta, opciones = {}) {
    const cabecerasBase = obtenerCabecerasAuth(opciones.body !== undefined);
    const config = {
        ...opciones,
        headers: {
            ...cabecerasBase,
            ...(opciones.headers || {})
        }
    };

    const respuesta = await fetch(`${API_BASE_URL}${ruta}`, config);
    const texto = await respuesta.text();
    let datos = null;

    if (texto) {
        try {
            datos = JSON.parse(texto);
        } catch {
            datos = { mensaje: texto };
        }
    }

    if (!respuesta.ok) {
        const mensajeError =
            (datos && (datos.error || datos.message || datos.mensaje)) ||
            `Error HTTP ${respuesta.status}`;
        throw new Error(mensajeError);
    }

    return datos;
}

function exigirRol(rolEsperado, rutaRedireccion = "/login.html") {
    const usuario = obtenerUsuarioSesion();
    const token = obtenerToken();
    if (!token || !usuario) {
        window.location.href = rutaRedireccion;
        return null;
    }
    if (rolEsperado && usuario.rol && usuario.rol.toLowerCase() !== rolEsperado.toLowerCase()) {
        window.location.href = rutaRedireccion;
        return null;
    }
    return usuario;
}

function cerrarSesion(rutaLogin = "/login.html") {
    limpiarSesion();
    window.location.href = rutaLogin;
}