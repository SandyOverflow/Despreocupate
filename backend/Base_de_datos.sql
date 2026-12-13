-- =====================================================================
-- DesPreocúpate+ · Esquema de la base de datos (MySQL 8 · InnoDB)
--
-- Crea las 12 tablas desde cero. Ejecútalo sobre el esquema al que se
-- conecta la aplicación (spring.datasource.url en application.properties,
-- ahora mismo "defaultdb" en Aiven).
--
-- Si la base de datos ya existe y tiene datos, NO uses este script:
-- usa actualizar_bd.sql, que solo añade lo que falta.
-- =====================================================================

-- 1. USUARIO (base para pacientes y profesionales)
CREATE TABLE IF NOT EXISTS usuario (
    id_usuario      INT AUTO_INCREMENT PRIMARY KEY,
    nombre          VARCHAR(100) NOT NULL,
    apellidos       VARCHAR(150) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    contrasenya     VARCHAR(250) NOT NULL,
    telefono        VARCHAR(20),
    fecha_registro  DATE NOT NULL,
    rol             ENUM('paciente', 'profesional', 'admin') NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. PACIENTE
CREATE TABLE IF NOT EXISTS paciente (
    id_paciente          INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario           INT NOT NULL,
    fecha_nacimiento     DATE,
    genero               VARCHAR(30),
    objetivos_bienestar  TEXT,
    tarjeta_sanitaria    VARCHAR(30),
    codigo_postal        VARCHAR(5),
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. PROFESIONAL
CREATE TABLE IF NOT EXISTS profesional (
    id_profesional           INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario               INT NOT NULL,
    especialidad             VARCHAR(100),
    numero_colegiado         VARCHAR(100),
    titulacion               VARCHAR(100),
    descripcion              TEXT,
    verificado               BOOLEAN DEFAULT FALSE,
    anyos_experiencia        INT DEFAULT 0,
    ciudad                   VARCHAR(100),
    precio_hora              DECIMAL(6,2) NOT NULL DEFAULT 50.00,
    documento_acreditativo   VARCHAR(255),
    cancelado                BOOLEAN NOT NULL DEFAULT FALSE,   -- cuenta cancelada por el administrador
    motivo_cancelacion       TEXT,
    fecha_cancelacion        DATE,
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. CITA
CREATE TABLE IF NOT EXISTS cita (
    id_cita         INT AUTO_INCREMENT PRIMARY KEY,
    id_paciente     INT NOT NULL,
    id_profesional  INT NOT NULL,
    fecha           DATE NOT NULL,
    hora            TIME NOT NULL,
    observaciones   TEXT,
    estado          ENUM('pendiente', 'confirmada', 'cancelada', 'finalizada') DEFAULT 'pendiente',
    tipo            ENUM('online', 'presencial') NOT NULL DEFAULT 'online',
    FOREIGN KEY (id_paciente)    REFERENCES paciente(id_paciente),
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. HISTORIAL_BIENESTAR (coordinación multidisciplinar: uno por paciente)
CREATE TABLE IF NOT EXISTS historial_bienestar (
    id_historial             INT AUTO_INCREMENT PRIMARY KEY,
    id_paciente              INT NOT NULL UNIQUE,
    antecedentes             TEXT,
    objetivos                TEXT,
    observaciones_generales  TEXT,
    fecha_actualizacion      DATE,
    FOREIGN KEY (id_paciente) REFERENCES paciente(id_paciente)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. DOCUMENTO (dietas, rutinas, informes… que comparten los profesionales)
CREATE TABLE IF NOT EXISTS documento (
    id_documento    INT AUTO_INCREMENT PRIMARY KEY,
    id_historial    INT NOT NULL,
    id_profesional  INT NOT NULL,
    titulo          VARCHAR(150),
    contenido       TEXT,
    fecha_creacion  DATE,
    tipo_documento  ENUM('dieta', 'rutina', 'informe', 'recomendación', 'otro'),
    FOREIGN KEY (id_historial)   REFERENCES historial_bienestar(id_historial),
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. PAGO
CREATE TABLE IF NOT EXISTS pago (
    id_pago         INT AUTO_INCREMENT PRIMARY KEY,
    id_paciente     INT NOT NULL,
    id_profesional  INT NOT NULL,
    id_cita         INT,
    cantidad        DECIMAL(10,2) NOT NULL,
    metodo_pago     VARCHAR(50),
    estado          ENUM('pendiente', 'pagado', 'fallido', 'reembolsado'),
    fecha_pago      DATE,
    FOREIGN KEY (id_paciente)    REFERENCES paciente(id_paciente),
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional),
    FOREIGN KEY (id_cita)        REFERENCES cita(id_cita)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. MENSAJE (chat paciente ↔ profesional; "emisor" indica quién lo envía)
CREATE TABLE IF NOT EXISTS mensaje (
    id_mensaje      INT AUTO_INCREMENT PRIMARY KEY,
    id_paciente     INT NOT NULL,
    id_profesional  INT NOT NULL,
    contenido       TEXT NOT NULL,
    fecha_envio     DATETIME DEFAULT CURRENT_TIMESTAMP,
    leido           BOOLEAN DEFAULT FALSE,
    emisor          ENUM('paciente', 'profesional') NOT NULL DEFAULT 'paciente',
    FOREIGN KEY (id_paciente)    REFERENCES paciente(id_paciente),
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 9. VALORACION (puntuación de 1 a 5)
CREATE TABLE IF NOT EXISTS valoracion (
    id_valoracion   INT AUTO_INCREMENT PRIMARY KEY,
    id_paciente     INT NOT NULL,
    id_profesional  INT NOT NULL,
    puntuacion      INT,
    comentario      TEXT,
    fecha           DATE,
    CONSTRAINT chk_valoracion_puntuacion CHECK (puntuacion BETWEEN 1 AND 5),
    FOREIGN KEY (id_paciente)    REFERENCES paciente(id_paciente),
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 10. SESION (tokens de acceso)
CREATE TABLE IF NOT EXISTS sesion (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario  INT NOT NULL,
    token       VARCHAR(250) NOT NULL,
    inicio      DATE,
    expiracion  DATE,
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 11. FOTO_USUARIO (foto de perfil; va aparte para no cargarla cada vez que se lee un usuario)
CREATE TABLE IF NOT EXISTS foto_usuario (
    id_usuario           INT PRIMARY KEY,
    imagen               LONGBLOB NOT NULL,
    tipo                 VARCHAR(50) NOT NULL,
    fecha_actualizacion  DATETIME,
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 12. DOCUMENTO_PROFESIONAL (título o colegiación que sube el profesional al registrarse)
CREATE TABLE IF NOT EXISTS documento_profesional (
    id_profesional  INT PRIMARY KEY,
    archivo         LONGBLOB NOT NULL,
    nombre_archivo  VARCHAR(255) NOT NULL,
    tipo            VARCHAR(100) NOT NULL,
    fecha_subida    DATE,
    FOREIGN KEY (id_profesional) REFERENCES profesional(id_profesional) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
