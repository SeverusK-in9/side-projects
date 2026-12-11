# trip-api 배포용 이미지 (Render가 이 파일로 빌드해요)
# 1단계(build): JDK로 jar를 만들고  2단계(run): JRE에 jar만 담아서 이미지를 작게 해요.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
# 빌드 설정을 먼저 복사해서 의존성 다운로드를 캐시해요. (src만 바뀌면 이 단계는 건너뜀)
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
# 테스트는 로컬 DB가 필요해서 여기서는 빼요. (커밋 전에 로컬에서 돌려요)
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
# Render 무료 서버는 메모리가 512MB라서 JVM이 그 안에서 움직이게 맞춰요.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
