# Imagen para desplegar el backend en Northflank (o en cualquier servidor con Docker).
# Se construye en dos etapas: primero se compila el .jar y después se copia
# a una imagen más pequeña que solo tiene Java para ejecutarlo.

# ---------- Etapa 1: compilar ----------
FROM eclipse-temurin:25-jdk AS compilacion
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/

# Los tests necesitan la base de datos, por eso se saltan al compilar la imagen
RUN chmod +x mvnw && ./mvnw -B package -DskipTests

# ---------- Etapa 2: ejecutar ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=compilacion /app/target/*.jar app.jar

# La aplicación escucha en el 8080 (o en el que indique la variable PORT)
EXPOSE 8080

# El plan gratuito tiene poca memoria, así que limitamos la de Java
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
