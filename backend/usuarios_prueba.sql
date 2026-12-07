-- =====================================================================
-- DesPreocúpate+ · Usuarios de prueba (uno por rol)
--
--   Rol           Correo                                  Contraseña
--   paciente      paciente.prueba@despreocupate.es        Paciente2026
--   profesional   profesional.prueba@despreocupate.es     Profesional2026
--   admin         admin@despreocupate.es                  Admin2026
--
-- Las contraseñas se guardan cifradas con BCrypt (igual que al registrarse
-- desde la aplicación), así que aquí solo aparece el cifrado.
--
-- Además se crea una cita entre el paciente y el profesional y el historial
-- del paciente, para que el profesional lo tenga en "Mis pacientes" y pueda
-- abrir su historial. El profesional empieza pendiente de verificar para
-- poder probar el panel del administrador.
--
-- Se puede ejecutar varias veces: si un dato ya existe, no se duplica.
-- En DBeaver: abrir el script sobre defaultdb y ejecutarlo entero (Alt+X).
-- =====================================================================

-- Para que las tildes se guarden bien sea cual sea el programa con el que se ejecute
SET NAMES utf8mb4;

-- ---------- Paciente ----------
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Laura', 'Sánchez Ruiz', 'paciente.prueba@despreocupate.es',
       '$2a$10$9L9aCN4buZg.TFg3HhYba..G0SyIxMbHkxAfmOOM5boiuSXglfUk2',
       '600123456', CURDATE(), 'paciente'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'paciente.prueba@despreocupate.es');

SET @id_usuario_paciente = (SELECT id_usuario FROM usuario WHERE email = 'paciente.prueba@despreocupate.es');

INSERT INTO paciente (id_usuario, fecha_nacimiento, genero, objetivos_bienestar, tarjeta_sanitaria, codigo_postal)
SELECT @id_usuario_paciente, '1995-03-14', 'Mujer', 'Dormir mejor y reducir el estrés',
       'BBBB123456789012', '28013'
WHERE NOT EXISTS (SELECT 1 FROM paciente WHERE id_usuario = @id_usuario_paciente);

SET @id_paciente = (SELECT id_paciente FROM paciente WHERE id_usuario = @id_usuario_paciente);

INSERT INTO historial_bienestar (id_paciente, antecedentes, objetivos, observaciones_generales, fecha_actualizacion)
SELECT @id_paciente, 'Sin antecedentes de interés.', 'Dormir mejor y reducir el estrés',
       'Primera consulta pendiente.', CURDATE()
WHERE NOT EXISTS (SELECT 1 FROM historial_bienestar WHERE id_paciente = @id_paciente);

-- ---------- Profesional ----------
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Alejandro', 'Agud', 'profesional.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611222333', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'profesional.prueba@despreocupate.es');

SET @id_usuario_profesional = (SELECT id_usuario FROM usuario WHERE email = 'profesional.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_profesional, 'Psicología', 'M-12345', 'Grado en Psicología',
       'Psicólogo especializado en ansiedad y estrés.', FALSE, 8, 'Madrid', 50.00, 'titulo_psicologia.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_profesional);

SET @id_profesional = (SELECT id_profesional FROM profesional WHERE id_usuario = @id_usuario_profesional);

-- Cita que relaciona al paciente con el profesional
INSERT INTO cita (id_paciente, id_profesional, fecha, hora, observaciones, estado, tipo)
SELECT @id_paciente, @id_profesional, '2027-01-15', '10:00:00', 'Primera sesión', 'confirmada', 'online'
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE id_paciente = @id_paciente AND id_profesional = @id_profesional);

-- ---------- Administrador ----------
-- El administrador solo tiene fila en usuario (no es paciente ni profesional)
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Administración', 'DesPreocúpate+', 'admin@despreocupate.es',
       '$2a$10$PaKxQGGVoRHzubp6DhPihelIq/khFiO080hCmTlX1XEmBYWGfbUpC',
       NULL, CURDATE(), 'admin'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'admin@despreocupate.es');

-- Comprobación: deberían salir los tres usuarios
SELECT id_usuario, nombre, apellidos, email, rol FROM usuario
WHERE email IN ('paciente.prueba@despreocupate.es', 'profesional.prueba@despreocupate.es', 'admin@despreocupate.es');
