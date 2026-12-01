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

// Inicio de sesión. De momento no hay servidor: entra directamente a la zona de paciente.
// TODO: enviar el correo y la contraseña al servidor y redirigir según el rol (paciente o profesional).
function iniciarSesion(evento) {
    evento.preventDefault();
    window.location.href = "paciente/inicio.html";
}

// Comprueba que las contraseñas coinciden y pasa a la pantalla de inicio de sesión
function registrarPaciente(evento) {
    evento.preventDefault();

    const password = document.getElementById("contrasena").value;
    const confirmacion = document.getElementById("confirmar-contrasena").value;

    if (password !== confirmacion) {
        alert("Las contraseñas no coinciden");
        return;
    }

    // TODO: enviar los datos al servidor para crear el paciente
    window.location.href = "login.html";
}

// Registro de profesional: comprueba que las contraseñas coinciden y vuelve al inicio de sesión.
// TODO: enviar los datos y el documento acreditativo al servidor.
function registrarProfesional(evento) {
    evento.preventDefault();

    const password = document.getElementById("contrasena").value;
    const confirmacion = document.getElementById("confirmar-contrasena").value;

    if (password !== confirmacion) {
        alert("Las contraseñas no coinciden");
        return;
    }

    window.location.href = "../login.html";
}
