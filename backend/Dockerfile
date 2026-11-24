# --- 1) Compilar con Maven ---
FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN ./mvnw -B -ntp package -DskipTests

# --- 2) Imagen final: solo el JRE y el .jar, sin código fuente ni Maven ---
FROM eclipse-temurin:21-jre
WORKDIR /app
# Usuario sin privilegios: si alguien comprometiera la app, no sería root dentro del contenedor
RUN useradd --system --uid 10001 app
COPY --from=compilacion /app/target/*.jar app.jar
USER app
EXPOSE 8080
# El plan gratis de Render tiene 512 MB: limitamos la memoria de Java para no pasarnos
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+UseSerialGC", "-Xss512k", "-jar", "app.jar"]
