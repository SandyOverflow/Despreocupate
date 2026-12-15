-- Actualiza la base de datos sin borrar datos (solo añade lo que falta).
-- Ejecutar entero conectado a defaultdb (Aiven). En DBeaver: Alt + X.
-- Se puede ejecutar varias veces.
-- Vale con tablas en mayúsculas o en minúsculas.


-- PACIENTE
SET @tabla = (SELECT table_name FROM information_schema.tables
               WHERE table_schema = DATABASE() AND LOWER(table_name) = 'paciente');

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN tarjeta_sanitaria VARCHAR(30) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'tarjeta_sanitaria');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN codigo_postal VARCHAR(5) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'codigo_postal');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN ciudad VARCHAR(100) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'ciudad');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;


-- PROFESIONAL
SET @tabla = (SELECT table_name FROM information_schema.tables
               WHERE table_schema = DATABASE() AND LOWER(table_name) = 'profesional');

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN anyos_experiencia INT DEFAULT 0'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'anyos_experiencia');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN ciudad VARCHAR(100) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'ciudad');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN precio_hora DECIMAL(6,2) NOT NULL DEFAULT 50.00'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'precio_hora');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN documento_acreditativo VARCHAR(255) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'documento_acreditativo');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

-- Cancelación de cuenta por el administrador
SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN cancelado BOOLEAN NOT NULL DEFAULT FALSE'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'cancelado');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN motivo_cancelacion TEXT NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'motivo_cancelacion');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN fecha_cancelacion DATE NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'fecha_cancelacion');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

-- Cambios de datos profesionales pendientes de aprobar por el admin
SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN cambio_pendiente BOOLEAN NOT NULL DEFAULT FALSE'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'cambio_pendiente');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN especialidad_nueva VARCHAR(100) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'especialidad_nueva');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN titulacion_nueva VARCHAR(100) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'titulacion_nueva');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN numero_colegiado_nuevo VARCHAR(100) NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'numero_colegiado_nuevo');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN anyos_experiencia_nuevo INT NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'anyos_experiencia_nuevo');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN fecha_solicitud_cambio DATE NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'fecha_solicitud_cambio');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN motivo_rechazo_cambio TEXT NULL'))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'motivo_rechazo_cambio');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;


-- CITA: modalidad
SET @tabla = (SELECT table_name FROM information_schema.tables
               WHERE table_schema = DATABASE() AND LOWER(table_name) = 'cita');

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN tipo ENUM(''online'', ''presencial'') NOT NULL DEFAULT ''online'''))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'tipo');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;


-- MENSAJE: emisor
SET @tabla = (SELECT table_name FROM information_schema.tables
               WHERE table_schema = DATABASE() AND LOWER(table_name) = 'mensaje');

SET @sql = (SELECT IF(COUNT(*) > 0, 'SELECT 1',
                      CONCAT('ALTER TABLE `', @tabla, '` ADD COLUMN emisor ENUM(''paciente'', ''profesional'') NOT NULL DEFAULT ''paciente'''))
              FROM information_schema.columns
             WHERE table_schema = DATABASE() AND table_name = @tabla AND LOWER(column_name) = 'emisor');
PREPARE sentencia FROM @sql; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;


-- Tablas nuevas: FOTO_USUARIO y DOCUMENTO_PROFESIONAL
CREATE TABLE IF NOT EXISTS foto_usuario (
    id_usuario           INT PRIMARY KEY,
    imagen               LONGBLOB NOT NULL,
    tipo                 VARCHAR(50) NOT NULL,
    fecha_actualizacion  DATETIME,
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS documento_profesional (
    id_profesional  INT PRIMARY KEY,
    archivo         LONGBLOB NOT NULL,
    nombre_archivo  VARCHAR(255) NOT NULL,
    tipo            VARCHAR(100) NOT NULL,
    fecha_subida    DATE,
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
