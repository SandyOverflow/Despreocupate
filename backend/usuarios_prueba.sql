-- Usuarios de prueba
--   paciente      paciente.prueba@despreocupate.es        Paciente2026
--   profesional   profesional.prueba@despreocupate.es     Profesional2026
--   admin         admin@despreocupate.es                  Admin2026
-- El resto de pacientes y profesionales usan las mismas contraseñas.
-- Se puede ejecutar varias veces. En DBeaver, sobre defaultdb con Alt+X.

-- Para que se guarden bien las tildes
SET NAMES utf8mb4;

-- PACIENTE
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

-- PROFESIONAL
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

-- Por si se creó antes sin verificar
UPDATE profesional SET verificado = TRUE WHERE id_usuario = @id_usuario_profesional;

SET @id_profesional = (SELECT id_profesional FROM profesional WHERE id_usuario = @id_usuario_profesional);

-- Cita entre el paciente y el profesional
INSERT INTO cita (id_paciente, id_profesional, fecha, hora, observaciones, estado, tipo)
SELECT @id_paciente, @id_profesional, '2027-01-15', '10:00:00', 'Primera sesión', 'confirmada', 'online'
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE id_paciente = @id_paciente AND id_profesional = @id_profesional);

-- PROFESIONAL SIN VERIFICAR (para el panel del administrador)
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

-- MÁS PROFESIONALES VERIFICADOS (dos por especialidad)

-- Lucía Ferrer Gil (Psicología)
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

-- Marta Ortega Ruiz (Nutrición)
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

-- Javier Romero Sanz (Nutrición)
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

-- Sergio Navarro Díaz (Fisioterapia)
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

-- Elena Castro Vidal (Fisioterapia)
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

-- Daniel Iglesias Moreno (Entrenamiento)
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

-- Sara Méndez León (Entrenamiento)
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

-- DATOS PARA PROBAR MENSAJES, VALORACIONES Y VIDEOLLAMADA
-- Sesión pasada de Laura con Alejandro y dos pacientes más que ya le han valorado
INSERT INTO cita (id_paciente, id_profesional, fecha, hora, observaciones, estado, tipo)
SELECT @id_paciente, @id_profesional, '2026-11-20', '10:00:00', 'Pagada con tarjeta (Stripe)', 'confirmada', 'online'
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE id_paciente = @id_paciente AND id_profesional = @id_profesional AND fecha = '2026-11-20');

SET @id_cita_paciente = (SELECT id_cita FROM cita WHERE id_paciente = @id_paciente AND id_profesional = @id_profesional AND fecha = '2026-11-20' LIMIT 1);

INSERT INTO pago (id_paciente, id_profesional, id_cita, cantidad, metodo_pago, estado, fecha_pago)
SELECT @id_paciente, @id_profesional, @id_cita_paciente, 50.00, 'Tarjeta (Stripe)', 'pagado', '2026-11-18'
WHERE NOT EXISTS (SELECT 1 FROM pago WHERE id_cita = @id_cita_paciente);

INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Andrés', 'Carmona López', 'paciente2.prueba@despreocupate.es',
       '$2a$10$9L9aCN4buZg.TFg3HhYba..G0SyIxMbHkxAfmOOM5boiuSXglfUk2',
       '622111222', CURDATE(), 'paciente'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'paciente2.prueba@despreocupate.es');

SET @id_usuario_paciente2 = (SELECT id_usuario FROM usuario WHERE email = 'paciente2.prueba@despreocupate.es');

INSERT INTO paciente (id_usuario, fecha_nacimiento, genero, objetivos_bienestar, tarjeta_sanitaria, codigo_postal)
SELECT @id_usuario_paciente2, '1988-07-02', 'Hombre', 'Gestionar la ansiedad en el trabajo', 'BBBB987654321098', '28045'
WHERE NOT EXISTS (SELECT 1 FROM paciente WHERE id_usuario = @id_usuario_paciente2);

SET @id_paciente2 = (SELECT id_paciente FROM paciente WHERE id_usuario = @id_usuario_paciente2);

INSERT INTO cita (id_paciente, id_profesional, fecha, hora, observaciones, estado, tipo)
SELECT @id_paciente2, @id_profesional, '2026-11-12', '17:30:00', 'Pagada con tarjeta (Stripe)', 'confirmada', 'online'
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE id_paciente = @id_paciente2 AND id_profesional = @id_profesional AND fecha = '2026-11-12');

SET @id_cita_paciente2 = (SELECT id_cita FROM cita WHERE id_paciente = @id_paciente2 AND id_profesional = @id_profesional AND fecha = '2026-11-12' LIMIT 1);

INSERT INTO pago (id_paciente, id_profesional, id_cita, cantidad, metodo_pago, estado, fecha_pago)
SELECT @id_paciente2, @id_profesional, @id_cita_paciente2, 50.00, 'Tarjeta (Stripe)', 'pagado', '2026-11-10'
WHERE NOT EXISTS (SELECT 1 FROM pago WHERE id_cita = @id_cita_paciente2);

INSERT INTO valoracion (id_paciente, id_profesional, puntuacion, comentario, fecha)
SELECT @id_paciente2, @id_profesional, 4, 'Trato excelente y profesional. Repetiré.', '2026-11-13'
WHERE NOT EXISTS (SELECT 1 FROM valoracion WHERE id_paciente = @id_paciente2 AND id_profesional = @id_profesional);

INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Manuela', 'Herrera Gil', 'paciente3.prueba@despreocupate.es',
       '$2a$10$9L9aCN4buZg.TFg3HhYba..G0SyIxMbHkxAfmOOM5boiuSXglfUk2',
       '644555666', CURDATE(), 'paciente'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'paciente3.prueba@despreocupate.es');

SET @id_usuario_paciente3 = (SELECT id_usuario FROM usuario WHERE email = 'paciente3.prueba@despreocupate.es');

INSERT INTO paciente (id_usuario, fecha_nacimiento, genero, objetivos_bienestar, tarjeta_sanitaria, codigo_postal)
SELECT @id_usuario_paciente3, '1979-01-23', 'Mujer', 'Mejorar el descanso', 'BBBB555566667777', '46002'
WHERE NOT EXISTS (SELECT 1 FROM paciente WHERE id_usuario = @id_usuario_paciente3);

SET @id_paciente3 = (SELECT id_paciente FROM paciente WHERE id_usuario = @id_usuario_paciente3);

INSERT INTO cita (id_paciente, id_profesional, fecha, hora, observaciones, estado, tipo)
SELECT @id_paciente3, @id_profesional, '2026-11-26', '11:30:00', 'Pagada con tarjeta (Stripe)', 'confirmada', 'online'
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE id_paciente = @id_paciente3 AND id_profesional = @id_profesional AND fecha = '2026-11-26');

SET @id_cita_paciente3 = (SELECT id_cita FROM cita WHERE id_paciente = @id_paciente3 AND id_profesional = @id_profesional AND fecha = '2026-11-26' LIMIT 1);

INSERT INTO pago (id_paciente, id_profesional, id_cita, cantidad, metodo_pago, estado, fecha_pago)
SELECT @id_paciente3, @id_profesional, @id_cita_paciente3, 50.00, 'Tarjeta (Stripe)', 'pagado', '2026-11-24'
WHERE NOT EXISTS (SELECT 1 FROM pago WHERE id_cita = @id_cita_paciente3);

INSERT INTO valoracion (id_paciente, id_profesional, puntuacion, comentario, fecha)
SELECT @id_paciente3, @id_profesional, 5, 'Me ayuda mucho a mejorar. Lo recomiendo al 100%.', '2026-11-27'
WHERE NOT EXISTS (SELECT 1 FROM valoracion WHERE id_paciente = @id_paciente3 AND id_profesional = @id_profesional);

-- Mensajes (si la conversación está vacía)
INSERT INTO mensaje (id_paciente, id_profesional, contenido, fecha_envio, leido, emisor)
SELECT @id_paciente, @id_profesional, t.contenido, t.fecha_envio, t.leido, t.emisor
FROM (
    SELECT 'Hola, Laura. ¿Qué tal has dormido esta semana con las pautas que vimos?' AS contenido,
           '2026-12-01 18:00:00' AS fecha_envio, TRUE AS leido, 'profesional' AS emisor
    UNION ALL
    SELECT 'Bastante mejor, me cuesta menos dormirme. ¿La próxima sesión sigue siendo online?',
           '2026-12-01 19:10:00', TRUE, 'paciente'
    UNION ALL
    SELECT 'Sí, online. Te aparecerá el botón de la videollamada en el detalle de la cita.',
           '2026-12-02 09:05:00', FALSE, 'profesional'
) AS t
WHERE NOT EXISTS (SELECT 1 FROM mensaje WHERE id_paciente = @id_paciente AND id_profesional = @id_profesional);

INSERT INTO mensaje (id_paciente, id_profesional, contenido, fecha_envio, leido, emisor)
SELECT @id_paciente2, @id_profesional, 'Muchas gracias por la sesión de ayer, me ha ayudado mucho.',
       '2026-11-13 10:20:00', FALSE, 'paciente'
WHERE NOT EXISTS (SELECT 1 FROM mensaje WHERE id_paciente = @id_paciente2 AND id_profesional = @id_profesional);

-- ADMINISTRADOR
-- Solo tiene fila en usuario
INSERT INTO usuario (nombre, apellidos, email, contrasenya, telefono, fecha_registro, rol)
SELECT 'Administración', 'DesPreocúpate+', 'admin@despreocupate.es',
       '$2a$10$PaKxQGGVoRHzubp6DhPihelIq/khFiO080hCmTlX1XEmBYWGfbUpC',
       NULL, CURDATE(), 'admin'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE email = 'admin@despreocupate.es');

-- Comprobación: profesionales por especialidad
SELECT p.especialidad, u.nombre, u.apellidos, u.email, p.precio_hora, p.verificado
FROM profesional p JOIN usuario u ON u.id_usuario = p.id_usuario
WHERE u.email LIKE '%.prueba@despreocupate.es'
ORDER BY p.especialidad, u.nombre;
