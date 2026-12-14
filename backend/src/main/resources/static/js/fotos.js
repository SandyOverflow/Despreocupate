// Fotos de pacientes y profesionales
// Si no han subido foto, se usa una ilustración según el nombre

var RUTA_FOTOS = "../img/personas/";
var TOTAL_FOTOS_MUJER = 10;
var TOTAL_FOTOS_HOMBRE = 10;

// Nombres que no siguen la regla de la "a"
var NOMBRES_MUJER = ["ines", "carmen", "pilar", "isabel", "raquel", "belen", "mercedes", "rocio",
    "beatriz", "ruth", "noemi", "abril", "esther", "lourdes", "marisol", "soledad", "nieves",
    "montserrat", "luz", "mar", "consuelo", "dolores", "rosario", "amparo", "iris", "noelia"];
var NOMBRES_HOMBRE = ["borja", "luca", "joshua", "elia", "nicola", "bautista"];

function quitarTildes(texto) {
    return String(texto || "").normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().trim();
}

function esNombreDeMujer(nombreCompleto) {
    var nombre = quitarTildes(nombreCompleto).split(/\s+/)[0] || "";
    if (NOMBRES_MUJER.indexOf(nombre) !== -1) { return true; }
    if (NOMBRES_HOMBRE.indexOf(nombre) !== -1) { return false; }
    return nombre.charAt(nombre.length - 1) === "a";
}

// Mismo nombre, mismo número (de 1 a total)
function numeroDeFoto(nombreCompleto, total) {
    var texto = quitarTildes(nombreCompleto);
    var suma = 0;
    for (var i = 0; i < texto.length; i++) {
        suma = (suma * 31 + texto.charCodeAt(i)) % 100000;
    }
    return (suma % total) + 1;
}

function rutaFotoPersona(nombreCompleto) {
    var mujer = esNombreDeMujer(nombreCompleto);
    var numero = numeroDeFoto(nombreCompleto, mujer ? TOTAL_FOTOS_MUJER : TOTAL_FOTOS_HOMBRE);
    var texto = numero < 10 ? "0" + numero : String(numero);
    return RUTA_FOTOS + (mujer ? "mujer-" : "hombre-") + texto + ".svg";
}

// Foto subida por el usuario
// El ?v= evita que se quede la foto antigua en caché
var VERSION_FOTOS = Date.now();

function rutaFotoSubida(idUsuario) {
    return "/api/fotos/" + encodeURIComponent(idUsuario) + "?v=" + VERSION_FOTOS;
}

// Pone la foto en el div de las iniciales
// datos es opcional: { idUsuario, conFoto }
function ponerFotoPersona(elemento, nombreCompleto, datos) {
    if (!elemento) { return; }
    var tieneFoto = datos && datos.conFoto && datos.idUsuario;
    if (!tieneFoto && (!nombreCompleto || !String(nombreCompleto).trim())) { return; }
    var ruta = tieneFoto ? rutaFotoSubida(datos.idUsuario) : rutaFotoPersona(nombreCompleto);
    // En línea para que no lo pisen clases como .avatar
    elemento.style.backgroundImage = "url('" + ruta + "')";
    elemento.style.backgroundSize = "cover";
    elemento.style.backgroundPosition = "center";
    elemento.classList.add("con-foto");
    elemento.textContent = "";
}

// Avatares del HTML (nombre en data-foto)
document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("[data-foto]").forEach(function (elemento) {
        ponerFotoPersona(elemento, elemento.getAttribute("data-foto"));
    });
});
