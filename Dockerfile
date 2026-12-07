# 모아잡 BE. deploy/docker-compose.yml이 이 파일로 이미지를 만든다.
# 테스트는 커밋 전에 로컬에서 돌리므로(CLAUDE.md 9장) 이미지 빌드에서는 건너뛰어 EC2 빌드 시간·메모리를 줄인다.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# 의존성 내려받기를 소스와 따로 캐시해서, 코드만 바꿨을 때 다시 받지 않게 한다.
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src ./src
RUN ./gradlew --no-daemon bootJar -x test && cp build/libs/*-SNAPSHOT.jar /src/app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --create-home appuser
COPY --from=build /src/app.jar app.jar
USER appuser
EXPOSE 8080
# 한 EC2에 DB·AI 서버가 같이 뜨므로 JVM이 컨테이너 메모리 한도의 일부만 쓰게 한다.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
ENTRYPOINT ["java", "-jar", "app.jar"]
