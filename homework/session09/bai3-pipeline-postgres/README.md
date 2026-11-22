# Bài tập 3: Pipeline CI/CD kết nối PostgreSQL

## Luồng pipeline

```
push code ──► [test] test_job ──(pass)──► [build] build_job ──► artifacts: build/libs/*.jar (giữ 1 ngày)
                  │
                  └── services: postgres:14-alpine (alias "postgres", port 5432)
```

## Giải thích các phần chính

- **`stages`**: hai stage `test` và `build` chạy tuần tự. Nếu `test` fail thì `build` không chạy.
- **`services`**: GitLab khởi động container `postgres:14-alpine` chạy song song với job test. Job test kết nối tới DB qua hostname `postgres` (đặt bằng `alias`), port `5432`.
- **`variables`**:
  - `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` để container PostgreSQL tạo sẵn database và user.
  - `SPRING_DATASOURCE_*`: Spring Boot tự map biến môi trường này vào `spring.datasource.*`, nên test kết nối đúng tới DB tạm, không phải sửa `application.yml`.
- **`./gradlew test`**: chạy Unit/Integration Test với DB thật.
- **`artifacts`** ở `build_job`: `paths: - build/libs/*.jar` lưu file jar, `expire_in: 1 day` tự xóa sau 1 ngày. File jar này được bài 4 dùng để build Docker image.

## Lưu ý về `application.yml` (tùy chọn)

Nếu project muốn tách cấu hình cho test, có thể dùng:

```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/hr_db}
    username: ${SPRING_DATASOURCE_USERNAME:hr_user}
    password: ${SPRING_DATASOURCE_PASSWORD:hr_password}
  jpa:
    hibernate:
      ddl-auto: update
```

Project cần có dependency `runtimeOnly 'org.postgresql:postgresql'` trong `build.gradle`.

> Mật khẩu trong file chỉ dùng cho DB tạm của CI, mất đi sau khi job kết thúc. Với môi trường thật thì phải đưa vào **Settings → CI/CD → Variables** (như bài 4).
