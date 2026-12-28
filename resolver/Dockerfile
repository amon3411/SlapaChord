FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY . /src
RUN chmod +x ./gradlew && ./gradlew :resolver:installDist --no-daemon --console=plain

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/resolver/build/install/resolver /app/resolver
ENV PORT=8787 HOST=0.0.0.0 COOKIE_FILE=/data/ytmusic_cookie.txt
VOLUME ["/data"]
EXPOSE 8787
CMD ["/app/resolver/bin/resolver"]
