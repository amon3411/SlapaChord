FROM eclipse-temurin:17-jre
WORKDIR /app
# Build context should include the full repo; run with: docker build -f resolver/Dockerfile .
COPY . /src
WORKDIR /src
RUN ./gradlew :resolver:installDist --no-daemon --console=plain
RUN cp -r resolver/build/install/resolver /app/resolver
ENV PORT=8787
EXPOSE 8787
CMD ["/app/resolver/bin/resolver"]
