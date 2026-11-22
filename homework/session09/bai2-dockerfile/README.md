# Bài tập 2: Container hóa Payment Service

| Chỗ trống | Keyword | Ý nghĩa |
|-----------|---------|---------|
| 1 | `FROM` | Chọn base image `eclipse-temurin:17-jre-alpine` (chỉ có JRE 17, nền Alpine nên nhẹ) |
| 2 | `WORKDIR` | Tạo và chuyển vào thư mục `/app` trong container |
| 3 | `COPY` | Copy `build/libs/payment-service-1.0.0.jar` vào container, đổi tên thành `app.jar` |
| 4 | `EXPOSE` | Khai báo container lắng nghe port 8080 |
| 5 | `ENTRYPOINT` | Lệnh chạy ứng dụng: `java -jar app.jar` |

## Cách build và chạy thử

```bash
./gradlew build                                  # sinh build/libs/payment-service-1.0.0.jar
docker build -t payment-service:1.0.0 .          # build image
docker run -d -p 8080:8080 --name payment payment-service:1.0.0
docker logs -f payment                           # xem log khởi động Spring Boot
```
