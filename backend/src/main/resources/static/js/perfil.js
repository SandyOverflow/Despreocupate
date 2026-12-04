// Pantalla "Mi perfil" de DesPreocúpate+ (paciente y profesional).
// La foto y la opción de notificaciones se guardan en el navegador.
// Cuando exista el backend, los datos personales vendrán de la tabla usuario.
(function () {

    var rol = window.location.pathname.indexOf("/profesional/") !== -1 ? "profesional" : "paciente";
    var CLAVE_FOTO = "despreocupate_foto_" + rol;
    var CLAVE_NOTIFICACIONES = "despreocupate_notificaciones_" + rol;

    function guardar(clave, valor) {
        try {
            localStorage.setItem(clave, valor);
            return true;
        } catch (e) {
            return false;
        }
    }

    function leer(clave) {
        try { return localStorage.getItem(clave); } catch (e) { return null; }
    }

    function ponerFoto(datos) {
        var foto = document.getElementById("foto-perfil");
        foto.style.backgroundImage = "url(" + datos + ")";
        foto.classList.add("con-foto");
        foto.textContent = "";
    }

    // La imagen se reduce a 200 px para que quepa en el almacenamiento del navegador
    function cambiarFoto(archivo) {
        var aviso = document.getElementById("aviso-perfil");
        if (!archivo.type.startsWith("image/")) {
            aviso.textContent = "El archivo tiene que ser una imagen.";
            return;
        }

        var lector = new FileReader();
        lector.onload = function () {
            var imagen = new Image();
            imagen.onload = function () {
                var lado = 200;
                var lienzo = document.createElement("canvas");
                lienzo.width = lado;
                lienzo.height = lado;

                // Recorte cuadrado desde el centro de la imagen
                var minimo = Math.min(imagen.width, imagen.height);
                var x = (imagen.width - minimo) / 2;
                var y = (imagen.height - minimo) / 2;
                lienzo.getContext("2d").drawImage(imagen, x, y, minimo, minimo, 0, 0, lado, lado);

                var datos = lienzo.toDataURL("image/jpeg", 0.8);
                ponerFoto(datos);
                aviso.textContent = guardar(CLAVE_FOTO, datos)
                    ? "Foto actualizada."
                    : "La foto se ve ahora, pero no se ha podido guardar.";
            };
            imagen.src = lector.result;
        };
        lector.readAsDataURL(archivo);
    }

    document.addEventListener("DOMContentLoaded", function () {
        var fotoGuardada = leer(CLAVE_FOTO);
        if (fotoGuardada) { ponerFoto(fotoGuardada); }

        document.getElementById("archivo-foto").addEventListener("change", function () {
            if (this.files.length > 0) { cambiarFoto(this.files[0]); }
        });

        // Interruptor de notificaciones (activadas por defecto)
        var notificaciones = document.getElementById("notificaciones");
        notificaciones.checked = leer(CLAVE_NOTIFICACIONES) !== "no";
        notificaciones.addEventListener("change", function () {
            guardar(CLAVE_NOTIFICACIONES, this.checked ? "si" : "no");
            document.getElementById("aviso-perfil").textContent = this.checked
                ? "Notificaciones activadas."
                : "Notificaciones desactivadas.";
        });

        // Opciones que dependen del servidor
        document.querySelectorAll(".opcion-pendiente").forEach(function (boton) {
            boton.addEventListener("click", function () {
                document.getElementById("aviso-perfil").textContent =
                    boton.textContent + ": estará disponible cuando esté conectado el backend.";
            });
        });
    });

})();
