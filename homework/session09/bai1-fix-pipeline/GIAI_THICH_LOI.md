# Bài tập 1: Khắc phục sự cố Pipeline CI/CD cơ bản

## 1. File gốc bị lỗi

```yaml
stages:
build_app

build_job:
stage: build_app
script:
- ./gradlew clean build -x test
```

## 2. Phân tích các điểm lỗi

| # | Điểm lỗi | Vì sao lỗi | Cách sửa |
|---|----------|-----------|----------|
| 1 | **Thiếu `image`** chứa Java/Gradle | Không khai báo `image` thì job chạy bằng image mặc định của GitLab Runner (thường là `ruby`/`alpine`, hoặc shell executor của máy runner). Môi trường này không có JDK 17, nên `./gradlew` không chạy được và báo lỗi `java: command not found` / `JAVA_HOME is not set`. | Thêm `image: gradle:8.5-jdk17` (có sẵn JDK 17 + Gradle). |
| 2 | **Sai cú pháp mảng của `stages`** | `stages` phải là danh sách (array of strings). Viết `build_app` thẳng dưới `stages:` mà không có `- ` (và không thụt lề) thì YAML hiểu sai cấu trúc. GitLab báo lỗi kiểu `stages config should be an array of strings` hoặc `jobs config should contain at least one visible job`. | `stages:` rồi xuống dòng `  - build_app`. |
| 3 | **Không thụt lề trong job `build_job`** | `stage`, `script` phải thụt lề để là thuộc tính *con* của `build_job`. Không thụt lề thì YAML coi `stage`, `script` là khóa gốc (global key), còn `build_job` trở thành job rỗng (`null`), nên pipeline không hợp lệ. | Thụt 2 dấu cách cho `stage:`, `script:`, và 4 dấu cách cho từng lệnh. |
| 4 | **`gradlew` không có quyền thực thi** (lỗi tiềm ẩn) | Khi commit từ Windows, file `gradlew` thường mất bit `+x`, dẫn đến lỗi `Permission denied`. | Thêm `chmod +x ./gradlew` ở `before_script` (hoặc chạy `git update-index --chmod=+x gradlew` rồi commit). |

## 3. File đã sửa

Xem file [`.gitlab-ci.yml`](./.gitlab-ci.yml) trong cùng thư mục:

```yaml
image: gradle:8.5-jdk17

stages:
  - build_app

variables:
  GRADLE_OPTS: "-Dorg.gradle.daemon=false"

build_job:
  stage: build_app
  before_script:
    - java -version
    - chmod +x ./gradlew
  script:
    - ./gradlew clean build -x test
```

## 4. Kết quả

- File đúng cú pháp YAML (có thể kiểm tra bằng **CI/CD → Editor → Validate** hoặc **CI Lint** trên GitLab).
- Job `build_job` chạy trong container có JDK 17, lệnh `./gradlew clean build -x test` thực thi thành công và sinh file `.jar` trong `build/libs/`.
