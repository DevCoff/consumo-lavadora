FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY ConsumoLavadora.java .
RUN javac -encoding UTF-8 --add-modules jdk.httpserver ConsumoLavadora.java

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/*.class ./
COPY web/ ./web/
ENV HOST=0.0.0.0
ENV PORT=8080
EXPOSE 8080
USER 10001
CMD ["java", "--add-modules", "jdk.httpserver", "ConsumoLavadora"]
