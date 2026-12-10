// Iconos del ojo (abierto = contraseña oculta, cerrado = contraseña visible)
const svgOjoAbierto = '<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path><circle cx="12" cy="12" r="3"></circle></svg>';

const svgOjoCerrado = '<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"></path><line x1="1" y1="1" x2="23" y2="23"></line></svg>';

// Muestra u oculta la contraseña de un campo y cambia el icono
function togglePassword(inputId, iconoElement) {
    const input = document.getElementById(inputId);

    if (input.type === "password") {
        input.type = "text";
        iconoElement.innerHTML = svgOjoCerrado;
    } else {
        input.type = "password";
        iconoElement.innerHTML = svgOjoAbierto;
    }
}

// Al cargar la página se pone el icono del ojo en todos los campos de contraseña
document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll(".icono-toggle").forEach(function (icono) {
        icono.innerHTML = svgOjoAbierto;
    });
});

// ---------- Mensajes de los formularios de acceso ----------

// Muestra un aviso debajo del formulario (en rojo si es un error)
function mostrarMensaje(idElemento, texto, esError) {
    const elemento = document.getElementById(idElemento);
    if (!elemento) {
        return;
    }
    elemento.textContent = texto || "";
    elemento.classList.toggle("error", Boolean(esError));
}

function contrasenasIguales(idMensaje) {
    const password = document.getElementById("contrasena").value;
    const confirmacion = document.getElementById("confirmar-contrasena").value;
    if (password !== confirmacion) {
        mostrarMensaje(idMensaje, "Las contraseñas no coinciden.", true);
        return false;
    }
    return true;
}

// Las tres funciones siguientes usan apiFetch y guardarSesion de sesion.js,
// así que las páginas que las usan cargan sesion.js antes que este archivo.

// Inicio de sesión: si es correcto, guarda el token y lleva a cada rol a su zona
async function iniciarSesion(evento) {
    evento.preventDefault();
    const boton = evento.target.querySelector("button[type='submit']");
    mostrarMensaje("mensaje-acceso", "");
    boton.disabled = true;

    try {
        const datos = await apiFetch("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({
                email: document.getElementById("correo").value.trim(),
                contrasenya: document.getElementById("contrasena").value
            })
        });
        guardarSesion(datos);

        const rol = (datos.usuario && datos.usuario.rol ? datos.usuario.rol : "").toLowerCase();
        if (rol === "profesional") {
            window.location.href = "/profesional/agenda.html";
        } else if (rol === "admin") {
            window.location.href = "/admin/inicio.html";
        } else {
            window.location.href = "/paciente/inicio.html";
        }
    } catch (error) {
        mostrarMensaje("mensaje-acceso", error.message || "No se ha podido iniciar sesión.", true);
        boton.disabled = false;
    }
}

// Devuelve el valor de un campo sin espacios, o null si está vacío
function valorCampo(id) {
    const campo = document.getElementById(id);
    const valor = campo ? campo.value.trim() : "";
    return valor === "" ? null : valor;
}

// Registro de paciente: crea el usuario y su ficha de paciente en la base de datos
async function registrarPaciente(evento) {
    evento.preventDefault();
    if (!contrasenasIguales("mensaje-registro")) {
        return;
    }
    const boton = evento.target.querySelector("button[type='submit']");
    boton.disabled = true;

    try {
        const datos = await apiFetch("/api/auth/registro/paciente", {
            method: "POST",
            body: JSON.stringify({
                nombre: valorCampo("nombre"),
                apellidos: valorCampo("apellidos"),
                email: valorCampo("correo"),
                contrasenya: document.getElementById("contrasena").value,
                telefono: valorCampo("telefono"),
                fechaNacimiento: valorCampo("nacimiento"),
                genero: valorCampo("genero"),
                objetivosBienestar: valorCampo("objetivos"),
                tarjetaSanitaria: valorCampo("tarjeta"),
                codigoPostal: valorCampo("codigo-postal")
            })
        });
        mostrarMensaje("mensaje-registro", (datos && datos.mensaje ? datos.mensaje : "Cuenta creada") + ". Ya puedes iniciar sesión.");
        setTimeout(function () {
            window.location.href = "login.html";
        }, 1200);
    } catch (error) {
        mostrarMensaje("mensaje-registro", error.message || "No se ha podido crear la cuenta.", true);
        boton.disabled = false;
    }
}

// Lee un archivo del formulario como "data:tipo;base64,..." para mandarlo en el JSON
function leerComoDataUrl(archivo) {
    return new Promise(function (resolver, rechazar) {
        const lector = new FileReader();
        lector.onload = function () { resolver(lector.result); };
        lector.onerror = function () { rechazar(new Error("No se ha podido leer el documento.")); };
        lector.readAsDataURL(archivo);
    });
}

// Registro de profesional: crea el usuario y su ficha de profesional (pendiente de verificar)
async function registrarProfesional(evento) {
    evento.preventDefault();
    if (!contrasenasIguales("mensaje-registro")) {
        return;
    }
    const boton = evento.target.querySelector("button[type='submit']");

    // El documento acreditativo (PDF o imagen) se manda entero para que el administrador pueda revisarlo
    const documento = document.getElementById("documento");
    const archivo = documento && documento.files.length > 0 ? documento.files[0] : null;
    if (!archivo) {
        mostrarMensaje("mensaje-registro", "Adjunta tu documento acreditativo (título o colegiación).", true);
        return;
    }
    const tiposValidos = ["application/pdf", "image/jpeg", "image/png"];
    if (tiposValidos.indexOf(archivo.type) === -1) {
        mostrarMensaje("mensaje-registro", "El documento tiene que ser un PDF, JPG o PNG.", true);
        return;
    }
    if (archivo.size > 5 * 1024 * 1024) {
        mostrarMensaje("mensaje-registro", "El documento no puede pesar más de 5 MB.", true);
        return;
    }

    boton.disabled = true;

    try {
        const contenidoDocumento = await leerComoDataUrl(archivo);
        await apiFetch("/api/auth/registro/profesional", {
            method: "POST",
            body: JSON.stringify({
                nombre: valorCampo("nombre"),
                apellidos: valorCampo("apellidos"),
                email: valorCampo("correo"),
                contrasenya: document.getElementById("contrasena").value,
                telefono: valorCampo("telefono"),
                especialidad: valorCampo("especialidad"),
                numeroColegiado: valorCampo("colegiado"),
                titulacion: valorCampo("titulacion"),
                descripcion: valorCampo("descripcion"),
                anyosExperiencia: Number(valorCampo("experiencia") || 0),
                ciudad: valorCampo("ciudad"),
                precioHora: Number(valorCampo("precio-hora") || 50),
                documentoAcreditativo: archivo.name,
                documentoArchivo: contenidoDocumento
            })
        });
        mostrarMensaje("mensaje-registro",
            "Cuenta creada. Revisaremos tu titulación y colegiación para verificar tu perfil. Ya puedes iniciar sesión.");
        setTimeout(function () {
            window.location.href = "../login.html";
        }, 1800);
    } catch (error) {
        mostrarMensaje("mensaje-registro", error.message || "No se ha podido crear la cuenta.", true);
        boton.disabled = false;
    }
}
