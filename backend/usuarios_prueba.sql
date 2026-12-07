-- =====================================================================
-- DesPreocúpate+ · Usuarios de prueba (uno por rol)
--
--   Rol           Correo                                  Contraseña
--   paciente      paciente.prueba@despreocupate.es        Paciente2026
--   profesional   profesional.prueba@despreocupate.es     Profesional2026
--   admin         admin@despreocupate.es                  Admin2026
--
-- Además hay dos profesionales verificados de cada especialidad para que el
-- paciente pueda elegir al reservar (contraseña Profesional2026):
--   Psicología      profesional.prueba@ (Alejandro Agud) y psicologia.prueba@ (Lucía Ferrer)
--   Nutrición       nutricion1.prueba@ (Marta Ortega) y nutricion2.prueba@ (Javier Romero)
--   Fisioterapia    fisioterapia1.prueba@ (Sergio Navarro) y fisioterapia2.prueba@ (Elena Castro)
--   Entrenamiento   entrenamiento1.prueba@ (Daniel Iglesias) y entrenamiento2.prueba@ (Sara Méndez)
--
-- Las contraseñas se guardan cifradas con BCrypt (igual que al registrarse
-- desde la aplicación), así que aquí solo aparece el cifrado.
--
-- Además se crea una cita entre el paciente y el profesional y el historial
-- del paciente, para que el profesional lo tenga en "Mis pacientes" y pueda
-- abrir su historial. El profesional de prueba queda verificado, para que el
-- paciente pueda reservar y pagar con él. Para probar el panel del
-- administrador se crea otro profesional (Andrés Molina, Nutrición) que
-- queda pendiente de verificar.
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
       'Psicólogo especializado en ansiedad y estrés.', TRUE, 8, 'Madrid', 50.00, 'titulo_psicologia.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_profesional);

-- Si ya existía de una ejecución anterior (entonces empezaba sin verificar), se verifica ahora
UPDATE profesional SET verificado = TRUE WHERE id_usuario = @id_usuario_profesional;

SET @id_profesional = (SELECT id_profesional FROM profesional WHERE id_usuario = @id_usuario_profesional);

-- Cita que relaciona al paciente con el profesional
INSERT INTO cita (id_paciente, id_profesional, fecha, hora, observaciones, estado, tipo)
SELECT @id_paciente, @id_profesional, '2027-01-15', '10:00:00', 'Primera sesión', 'confirmada', 'online'
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE id_paciente = @id_paciente AND id_profesional = @id_profesional);

-- ---------- Segundo profesional, pendiente de verificar (para el panel del administrador) ----------
-- Misma contraseña que el profesional de prueba: Profesional2026
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Andrés', 'Molina', 'nutricion.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '633444555', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'nutricion.prueba@despreocupate.es');

SET @id_usuario_nutricion = (SELECT id_usuario FROM usuario WHERE email = 'nutricion.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_nutricion, 'Nutrición', 'NUT-778', 'Grado en Nutrición Humana y Dietética',
       'Nutricionista especializado en alimentación saludable.', FALSE, 5, 'Valencia', 45.00, 'titulo_nutricion.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_nutricion);

-- ---------- Más profesionales verificados (dos de cada especialidad) ----------
-- Para que el paciente pueda elegir entre varios al reservar. Psicología ya tiene
-- a Alejandro Agud, así que se añade una psicóloga más y dos de cada una de las
-- otras especialidades. Todos usan la contraseña Profesional2026.

-- Lucía Ferrer Gil · Psicología
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Lucía', 'Ferrer Gil', 'psicologia.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000201', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'psicologia.prueba@despreocupate.es');

SET @id_usuario_psicologia2 = (SELECT id_usuario FROM usuario WHERE email = 'psicologia.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_psicologia2, 'Psicología', 'B-23456', 'Grado en Psicología y Máster en Psicología General Sanitaria',
       'Psicóloga especializada en autoestima y relaciones de pareja.', TRUE, 11, 'Barcelona', 55.00, 'titulo_psicologia_lucia.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_psicologia2);

-- Marta Ortega Ruiz · Nutrición
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Marta', 'Ortega Ruiz', 'nutricion1.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000301', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'nutricion1.prueba@despreocupate.es');

SET @id_usuario_nutricion1 = (SELECT id_usuario FROM usuario WHERE email = 'nutricion1.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_nutricion1, 'Nutrición', 'NUT-1023', 'Grado en Nutrición Humana y Dietética',
       'Nutricionista especializada en pérdida de peso y hábitos saludables.', TRUE, 6, 'Madrid', 40.00, 'titulo_nutricion_marta.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_nutricion1);

-- Javier Romero Sanz · Nutrición
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Javier', 'Romero Sanz', 'nutricion2.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000302', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'nutricion2.prueba@despreocupate.es');

SET @id_usuario_nutricion2 = (SELECT id_usuario FROM usuario WHERE email = 'nutricion2.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_nutricion2, 'Nutrición', 'NUT-2087', 'Grado en Nutrición Humana y Dietética',
       'Nutricionista deportivo, ayuda a mejorar el rendimiento con la alimentación.', TRUE, 9, 'Sevilla', 45.00, 'titulo_nutricion_javier.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_nutricion2);

-- Sergio Navarro Díaz · Fisioterapia
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Sergio', 'Navarro Díaz', 'fisioterapia1.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000401', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'fisioterapia1.prueba@despreocupate.es');

SET @id_usuario_fisio1 = (SELECT id_usuario FROM usuario WHERE email = 'fisioterapia1.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_fisio1, 'Fisioterapia', 'FIS-3341', 'Grado en Fisioterapia',
       'Fisioterapeuta especializado en lesiones deportivas y dolor de espalda.', TRUE, 7, 'Madrid', 45.00, 'titulo_fisioterapia_sergio.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_fisio1);

-- Elena Castro Vidal · Fisioterapia
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Elena', 'Castro Vidal', 'fisioterapia2.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000402', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'fisioterapia2.prueba@despreocupate.es');

SET @id_usuario_fisio2 = (SELECT id_usuario FROM usuario WHERE email = 'fisioterapia2.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_fisio2, 'Fisioterapia', 'FIS-4120', 'Grado en Fisioterapia',
       'Fisioterapeuta especializada en rehabilitación y suelo pélvico.', TRUE, 12, 'Zaragoza', 42.00, 'titulo_fisioterapia_elena.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_fisio2);

-- Daniel Iglesias Moreno · Entrenamiento
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Daniel', 'Iglesias Moreno', 'entrenamiento1.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000501', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'entrenamiento1.prueba@despreocupate.es');

SET @id_usuario_entrena1 = (SELECT id_usuario FROM usuario WHERE email = 'entrenamiento1.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_entrena1, 'Entrenamiento', 'CAFD-5532', 'Grado en Ciencias de la Actividad Física y del Deporte',
       'Entrenador personal centrado en fuerza y pérdida de grasa.', TRUE, 5, 'Madrid', 35.00, 'titulo_entrenamiento_daniel.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_entrena1);

-- Sara Méndez León · Entrenamiento
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Sara', 'Méndez León', 'entrenamiento2.prueba@despreocupate.es',
       '$2a$10$wpXIOdrJY/rIIpND1NGNHuy6ShxLVCeKBHD4pbftGVImjXcdKfMZK',
       '611000502', CURDATE(), 'profesional'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'entrenamiento2.prueba@despreocupate.es');

SET @id_usuario_entrena2 = (SELECT id_usuario FROM usuario WHERE email = 'entrenamiento2.prueba@despreocupate.es');

INSERT INTO profesional (id_usuario, especialidad, numero_colegiado, titulacion, descripcion, verificado,
                         anyos_experiencia, ciudad, precio_hora, documento_acreditativo)
SELECT @id_usuario_entrena2, 'Entrenamiento', 'CAFD-6014', 'Grado en Ciencias de la Actividad Física y del Deporte',
       'Entrenadora personal especializada en movilidad y entrenamiento para mayores de 50.', TRUE, 8, 'Valencia', 38.00, 'titulo_entrenamiento_sara.pdf'
WHERE NOT EXISTS (SELECT 1 FROM profesional WHERE id_usuario = @id_usuario_entrena2);

-- ---------- Administrador ----------
-- El administrador solo tiene fila en usuario (no es paciente ni profesional)
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Administración', 'DesPreocúpate+', 'admin@despreocupate.es',
       '$2a$10$PaKxQGGVoRHzubp6DhPihelIq/khFiO080hCmTlX1XEmBYWGfbUpC',
       NULL, CURDATE(), 'admin'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'admin@despreocupate.es');

-- Comprobación: profesionales por especialidad (Andrés Molina sale sin verificar)
SELECT p.especialidad, u.nombre, u.apellidos, u.email, p.precio_hora, p.verificado
FROM profesional p JOIN usuario u ON u.id_usuario = p.id_usuario
WHERE u.email LIKE '%.prueba@despreocupate.es'
ORDER BY p.especialidad, u.nombre;
