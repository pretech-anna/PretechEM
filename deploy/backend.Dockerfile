# 多阶段构建 - SpringBoot 后端（context 为项目根）
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

RUN mkdir -p /root/.m2 \
    && printf '%s\n' \
       '<?xml version="1.0" encoding="UTF-8"?>' \
       '<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"' \
       '          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"' \
       '          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0 https://maven.apache.org/xsd/settings-1.0.0.xsd">' \
       '  <mirrors>' \
       '    <mirror>' \
       '      <id>aliyun-public</id>' \
       '      <mirrorOf>central</mirrorOf>' \
       '      <name>Aliyun Maven Central</name>' \
       '      <url>https://maven.aliyun.com/repository/central</url>' \
       '    </mirror>' \
       '  </mirrors>' \
       '</settings>' > /root/.m2/settings.xml

COPY backend/pom.xml .
RUN mvn -B dependency:go-offline
COPY backend/src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy
LABEL maintainer="PretechEM"
LABEL description="PretechEM 多租户 EMM 服务端"

ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

WORKDIR /app
COPY --from=builder /build/target/pretechem-backend.jar /app/app.jar

EXPOSE 8081

# JVM 参数走环境变量，云上换规格不用重建镜像（compose 里覆盖 JAVA_OPTS）。
ENV JAVA_OPTS="-Xms512m -Xmx1g -XX:MaxMetaspaceSize=256m"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Duser.timezone=Asia/Shanghai -jar /app/app.jar"]
