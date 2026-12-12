// Pantallas de la zona de profesional conectadas a la API (/api/profesional/...).
// Cada pantalla se reconoce por el atributo data-pagina del <body>.
(function () {

    var MESES = ["Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"];
    var DIAS = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];

    function aviso(contenedor, mensaje) {
        contenedor.innerHTML = '<p class="aviso-error" role="alert">' + esc(mensaje) + "</p>";
    }

    function iso(fecha) {
        return fecha.getFullYear() + "-" + String(fecha.getMonth() + 1).padStart(2, "0") + "-" + String(fecha.getDate()).padStart(2, "0");
    }

    function modalidad(tipo) {
        return tipo === "presencial" ? "Presencial" : "Online";
    }

    // ---------- Inicio ----------
    async function inicio() {
        try {
            var resumen = await api("/profesional/resumen");
            document.getElementById("saludo-pro").textContent = "Hola, " + resumen.nombre;
            document.getElementById("citas-hoy").textContent = resumen.citasHoy;
            document.getElementById("total-pacientes").textContent = resumen.pacientes;
            var contador = document.getElementById("contador-sin-leer");
            if (contador) { contador.textContent = resumen.mensajesSinLeer; }

            var hoy = await api("/profesional/citas");
            var ahora = new Date().toTimeString().slice(0, 5);
            var siguiente = hoy.filter(function (c) {
                return (c.estado === "pendiente" || c.estado === "confirmada") && c.hora >= ahora;
            })[0];
            var seccion = document.getElementById("siguiente-paciente");
            if (siguiente) {
                document.getElementById("sig-avatar").textContent = iniciales(siguiente.paciente);
                document.getElementById("sig-nombre").textContent = siguiente.paciente;
                document.getElementById("sig-detalle").textContent = siguiente.hora + " h · Modalidad " + modalidad(siguiente.tipo).toLowerCase();
            } else {
                seccion.hidden = true;
            }
        } catch (e) {
            aviso(document.querySelector(".contenido-panel"), e.message);
        }
    }

    // ---------- Agenda ----------
    var mesMostrado = new Date();
    var diaElegido = iso(new Date());

    async function agenda() {
        var primero = new Date(mesMostrado.getFullYear(), mesMostrado.getMonth(), 1);
        var ultimo = new Date(mesMostrado.getFullYear(), mesMostrado.getMonth() + 1, 0);
        var citas;
        try {
            citas = await api("/profesional/citas?desde=" + iso(primero) + "&hasta=" + iso(ultimo));
        } catch (e) {
            aviso(document.getElementById("lista-citas"), e.message);
            return;
        }

        document.getElementById("mes-actual").textContent = MESES[primero.getMonth()] + " " + primero.getFullYear();

        var conCitas = {};
        citas.forEach(function (c) { if (c.estado !== "cancelada") { conCitas[c.fecha] = true; } });

        var huecosIniciales = (primero.getDay() + 6) % 7; // la semana empieza en lunes
        var celdas = [];
        for (var i = 0; i < huecosIniciales; i++) { celdas.push("<td></td>"); }
        for (var d = 1; d <= ultimo.getDate(); d++) {
            var f = iso(new Date(primero.getFullYear(), primero.getMonth(), d));
            var clase = f === diaElegido ? "dia-activo" : (conCitas[f] ? "dia-con-citas" : "");
            celdas.push('<td><button type="button" class="dia-boton ' + clase + '" data-fecha="' + f + '">' + d + "</button></td>");
        }
        while (celdas.length % 7 !== 0) { celdas.push("<td></td>"); }
        var filas = "";
        for (var k = 0; k < celdas.length; k += 7) { filas += "<tr>" + celdas.slice(k, k + 7).join("") + "</tr>"; }
        document.getElementById("cuerpo-calendario").innerHTML = filas;

        document.querySelectorAll(".dia-boton").forEach(function (b) {
            b.addEventListener("click", function () { diaElegido = b.dataset.fecha; agenda(); });
        });

        var fecha = new Date(diaElegido + "T12:00:00");
        document.getElementById("fecha-agenda").textContent =
            DIAS[fecha.getDay()].charAt(0).toUpperCase() + DIAS[fecha.getDay()].slice(1) + " " + fecha.getDate() + " de " + MESES[fecha.getMonth()].toLowerCase();

        var delDia = citas.filter(function (c) { return c.fecha === diaElegido; });
        var lista = document.getElementById("lista-citas");
        if (delDia.length === 0) {
            lista.innerHTML = '<p class="vacio">No hay citas este día.</p>';
            return;
        }
        lista.innerHTML = delDia.map(function (c) {
            var botones = "";
            if (c.estado === "pendiente") {
                botones = '<button type="button" class="boton-mini" data-id="' + c.id + '" data-estado="confirmada">Confirmar</button>' +
                          '<button type="button" class="boton-mini secundario" data-id="' + c.id + '" data-estado="cancelada">Cancelar</button>';
            } else if (c.estado === "confirmada") {
                botones = '<button type="button" class="boton-mini" data-id="' + c.id + '" data-estado="finalizada">Finalizar</button>' +
                          '<button type="button" class="boton-mini secundario" data-id="' + c.id + '" data-estado="cancelada">Cancelar</button>';
            }
            return '<div class="cita-pro"><span><strong>' + esc(c.hora) + "</strong> - " + esc(c.paciente) + "</span>" +
                   '<span class="modalidad">(' + modalidad(c.tipo) + ") · " + esc(c.estado) + "</span></div>" +
                   (botones ? '<div class="acciones-cita">' + botones + "</div>" : "");
        }).join("");

        lista.querySelectorAll("[data-estado]").forEach(function (b) {
            b.addEventListener("click", async function () {
                b.disabled = true;
                try {
                    await api("/profesional/citas/" + b.dataset.id + "/estado", { metodo: "PUT", cuerpo: { estado: b.dataset.estado } });
                    agenda();
                } catch (e) {
                    b.disabled = false;
                    alert(e.message);
                }
            });
        });
    }

    function navegacionAgenda() {
        document.getElementById("mes-anterior").addEventListener("click", function () {
            mesMostrado = new Date(mesMostrado.getFullYear(), mesMostrado.getMonth() - 1, 1);
            diaElegido = iso(mesMostrado);
            agenda();
        });
        document.getElementById("mes-siguiente").addEventListener("click", function () {
            mesMostrado = new Date(mesMostrado.getFullYear(), mesMostrado.getMonth() + 1, 1);
            diaElegido = iso(mesMostrado);
            agenda();
        });
        agenda();
    }

    // ---------- Pacientes y ficha ----------
    async function pacientes() {
        var contenedor = document.getElementById("lista-pacientes");
        var todos;
        try {
            todos = await api("/profesional/pacientes");
        } catch (e) {
            aviso(contenedor, e.message);
            return;
        }

        function pintar(filtro) {
            var texto = filtro.trim().toLowerCase();
            var visibles = todos.filter(function (p) { return p.nombre.toLowerCase().indexOf(texto) !== -1; });
            if (visibles.length === 0) {
                contenedor.innerHTML = '<p class="vacio">No hay pacientes.</p>';
                return;
            }
            contenedor.innerHTML = visibles.map(function (p) {
                return '<div class="tarjeta-blanca tarjeta-paciente" data-id="' + p.idPaciente + '">' +
                    '<div class="datos-paciente"><div class="avatar" aria-hidden="true">' + esc(iniciales(p.nombre)) + "</div>" +
                    "<div><h3>" + esc(p.nombre) + "</h3><p>Última cita: " + esc(fechaCorta(p.ultimaCita)) + "</p></div></div>" +
                    '<button type="button" class="boton-ficha">Ver ficha clínica</button>' +
                    '<div class="ficha" hidden></div></div>';
            }).join("");

            contenedor.querySelectorAll(".boton-ficha").forEach(function (boton) {
                boton.addEventListener("click", function () {
                    var tarjeta = boton.closest(".tarjeta-paciente");
                    var ficha = tarjeta.querySelector(".ficha");
                    if (!ficha.hidden) { ficha.hidden = true; boton.textContent = "Ver ficha clínica"; return; }
                    boton.textContent = "Ocultar ficha";
                    ficha.hidden = false;
                    abrirFicha(tarjeta.dataset.id, ficha);
                });
            });
        }

        pintar("");
        document.querySelector(".barra-busqueda").addEventListener("input", function (e) { pintar(e.target.value); });
    }

    async function abrirFicha(idPaciente, ficha) {
        ficha.innerHTML = "<p>Cargando…</p>";
        var h;
        try {
            h = await api("/profesional/pacientes/" + idPaciente + "/historial");
        } catch (e) {
            aviso(ficha, e.message);
            return;
        }
        var docs = h.documentos.length === 0 ? '<p class="vacio">Sin documentos todavía.</p>' :
            h.documentos.map(function (d) {
                return '<div class="documento"><strong>' + esc(d.titulo) + "</strong> <span>(" + esc(d.tipo) + ", " + esc(fechaCorta(d.fecha)) + " · " + esc(d.profesional) + ")</span><p>" + esc(d.contenido) + "</p></div>";
            }).join("");
        ficha.innerHTML =
            "<p><strong>Antecedentes:</strong> " + esc(h.antecedentes || "—") + "</p>" +
            "<p><strong>Objetivos:</strong> " + esc(h.objetivos || "—") + "</p>" +
            "<p><strong>Observaciones:</strong> " + esc(h.observacionesGenerales || "—") + "</p>" +
            "<h4>Documentos</h4>" + docs +
            '<form class="formulario-documento"><h4>Nuevo documento</h4>' +
            '<label>Título<input name="titulo" maxlength="150" required></label>' +
            '<label>Tipo<select name="tipo"><option value="dieta">Dieta</option><option value="rutina">Rutina</option>' +
            '<option value="informe">Informe</option><option value="recomendacion">Recomendación</option><option value="otro">Otro</option></select></label>' +
            '<label>Contenido<textarea name="contenido" rows="4" maxlength="10000" required></textarea></label>' +
            '<button type="submit" class="boton-mini">Guardar documento</button><p class="aviso-error" role="alert" hidden></p></form>';

        var form = ficha.querySelector("form");
        form.addEventListener("submit", async function (e) {
            e.preventDefault();
            var error = form.querySelector(".aviso-error");
            error.hidden = true;
            try {
                await api("/profesional/pacientes/" + idPaciente + "/documentos", {
                    metodo: "POST",
                    cuerpo: { titulo: form.titulo.value, tipo: form.tipo.value, contenido: form.contenido.value }
                });
                abrirFicha(idPaciente, ficha);
            } catch (err) {
                error.textContent = err.message;
                error.hidden = false;
            }
        });
    }

    // ---------- Valoraciones ----------
    function estrellas(n) {
        return "★★★★★".slice(0, n) + "☆☆☆☆☆".slice(0, 5 - n);
    }

    async function valoraciones() {
        var lista = document.getElementById("lista-valoraciones");
        try {
            var r = await api("/profesional/valoraciones");
            document.getElementById("nota-media").firstChild.textContent = r.media === null ? "—" : String(r.media).replace(".", ",") + " ";
            document.getElementById("total-resenas").textContent = "Total de reseñas: " + r.total;
            lista.innerHTML = r.valoraciones.length === 0 ? '<p class="vacio">Aún no tienes valoraciones.</p>' :
                r.valoraciones.map(function (v) {
                    return '<article class="tarjeta-blanca resena"><div class="cabecera-resena"><strong>' + esc(v.paciente) +
                        '</strong><span class="fecha-resena">' + esc(fechaCorta(v.fecha)) + "</span></div>" +
                        '<div class="estrellas" aria-label="' + v.puntuacion + ' de 5 estrellas">' + estrellas(v.puntuacion) + "</div>" +
                        '<p class="comentario">' + esc(v.comentario) + "</p></article>";
                }).join("");
        } catch (e) {
            aviso(lista, e.message);
        }
    }

    document.addEventListener("DOMContentLoaded", function () {
        var pagina = document.body.dataset.pagina;
        if (pagina === "pro-inicio") { inicio(); }
        else if (pagina === "pro-agenda") { navegacionAgenda(); }
        else if (pagina === "pro-pacientes") { pacientes(); }
        else if (pagina === "pro-valoraciones") { valoraciones(); }
    });
})();
