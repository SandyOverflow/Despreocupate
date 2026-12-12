// Llamadas a la API del backend. Todas las pantallas que hablan con el servidor usan esta función.
// Devuelve el JSON de la respuesta (o null si no hay cuerpo) y lanza un Error con el mensaje
// del servidor si algo falla. Si no hay sesión iniciada, lleva al inicio de sesión.
async function api(ruta, opciones) {
    opciones = opciones || {};
    var cabeceras = { "Accept": "application/json" };
    if (opciones.cuerpo !== undefined) {
        cabeceras["Content-Type"] = "application/json";
    }

    var respuesta;
    try {
        respuesta = await fetch("/api" + ruta, {
            method: opciones.metodo || "GET",
            headers: cabeceras,
            credentials: "same-origin",
            body: opciones.cuerpo !== undefined ? JSON.stringify(opciones.cuerpo) : undefined
        });
    } catch (e) {
        throw new Error("No se puede conectar con el servidor");
    }

    var texto = await respuesta.text();
    var datos = null;
    if (texto) {
        try { datos = JSON.parse(texto); } catch (e) { datos = null; }
    }

    if (!respuesta.ok) {
        // Sin mensaje del servidor y con 401/403: no hay sesión
        if ((respuesta.status === 401 || respuesta.status === 403) && !(datos && datos.error)) {
            window.location.href = "/login.html";
            throw new Error("Sesión no iniciada");
        }
        throw new Error((datos && datos.error) || "Error " + respuesta.status);
    }
    return datos;
}

// Escapa el texto antes de meterlo en HTML, para que un nombre o un comentario
// con etiquetas no se pueda ejecutar como código.
function esc(texto) {
    return String(texto === null || texto === undefined ? "" : texto)
        .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

// "2026-12-05" -> "05/12"
function fechaCorta(iso) {
    return iso ? iso.slice(8, 10) + "/" + iso.slice(5, 7) : "";
}

function iniciales(nombre) {
    return String(nombre || "").split(" ").filter(Boolean).slice(0, 2)
        .map(function (p) { return p[0].toUpperCase(); }).join("");
}
