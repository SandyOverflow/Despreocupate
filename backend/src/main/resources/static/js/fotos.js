// Fotos de pacientes y profesionales.
// De momento las fotos no se suben al servidor, así que a cada persona le
// ponemos una de las ilustraciones de img/personas según su nombre.
// A una misma persona siempre le toca la misma ilustración.

var RUTA_FOTOS = "../img/personas/";
var TOTAL_FOTOS_MUJER = 10;
var TOTAL_FOTOS_HOMBRE = 10;

// Nombres de mujer que no acaban en "a" y de hombre que sí acaban en "a"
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

// Convierte el nombre en un número entre 1 y total (siempre el mismo para el mismo nombre)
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

// Pone la foto en un div que antes mostraba las iniciales
function ponerFotoPersona(elemento, nombreCompleto) {
    if (!elemento || !nombreCompleto || !String(nombreCompleto).trim()) { return; }
    // Se ponen en línea porque algunas clases (.avatar, .foto...) usan "background" y lo pisarían
    elemento.style.backgroundImage = "url('" + rutaFotoPersona(nombreCompleto) + "')";
    elemento.style.backgroundSize = "cover";
    elemento.style.backgroundPosition = "center";
    elemento.classList.add("con-foto");
    elemento.textContent = "";
}

// Los avatares que vienen escritos en el HTML llevan el nombre en data-foto
document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("[data-foto]").forEach(function (elemento) {
        ponerFotoPersona(elemento, elemento.getAttribute("data-foto"));
    });
});
