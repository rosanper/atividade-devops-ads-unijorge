# Imagem base com o ambiente Java 25 (JRE), necessário para executar a aplicação.
FROM eclipse-temurin:25-jre

# Diretório de trabalho dentro do contêiner.
WORKDIR /app

# Copia o JAR executável gerado pelo Maven para dentro da imagem.
COPY target/bytestore-0.0.1-SNAPSHOT.jar app.jar

# Documenta a porta utilizada pela aplicação Spring Boot.
EXPOSE 8080

# Comando executado quando o contêiner for iniciado.
ENTRYPOINT ["java", "-jar", "app.jar"]
