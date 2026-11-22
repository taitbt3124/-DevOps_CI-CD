# Dockerfile đóng gói file .jar lấy từ artifacts của build_job
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# build/libs/ chỉ còn 1 file jar chính (đã xóa *-plain.jar ở build_job)
COPY build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
