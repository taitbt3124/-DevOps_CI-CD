# Bài tập 4: Đẩy Docker Image lên Docker Hub qua GitLab CI

## Luồng pipeline

```
[test] test_job ──► [build] build_job ──(artifact: build/libs/*.jar)──► [dockerize] dockerize_job
                                                                         ├─ docker login (biến bảo mật)
                                                                         ├─ docker build -t <user>/hr-service:<sha>
                                                                         └─ docker push  → Docker Hub
```

## Các bước thực hiện

### Bước 1: Tạo Docker Hub repository
1. Đăng nhập https://hub.docker.com → **Create repository**.
2. Đặt tên repo: `hr-service` (trùng biến `DOCKER_REPO` trong `.gitlab-ci.yml`), chọn Public → **Create**.
3. Nên tạo **Access Token** (Account Settings → Personal access tokens → Read & Write) để dùng thay mật khẩu.

### Bước 2: Khai báo CI/CD Variables trên GitLab
Vào project GitLab → **Settings → CI/CD → Variables → Add variable**:

| Key | Value | Masked | Protected |
|-----|-------|--------|-----------|
| `DOCKER_USERNAME` | username Docker Hub | ☐ | ☑ |
| `DOCKER_PASSWORD` | Access Token Docker Hub | ☑ | ☑ |

> Nếu tick *Protected* thì biến chỉ có trên nhánh protected (mặc định `main`). Job `dockerize` cũng chỉ chạy trên nhánh mặc định nên hai cài đặt khớp nhau.

**Chụp ảnh màn hình trang Variables này để nộp** (giá trị Masked hiển thị `*****`).

### Bước 3: Đặt file vào project
```
project/
├── .gitlab-ci.yml
├── Dockerfile
├── build.gradle
├── gradlew
└── src/...
```
Commit và push lên nhánh `main` → vào **Build → Pipelines** xem 3 stage chạy xanh.

### Bước 4: Kiểm tra trên Docker Hub
Image xuất hiện tại: `https://hub.docker.com/r/<DOCKER_USERNAME>/hr-service/tags` với 2 tag là `latest` và mã commit ngắn.

Chạy thử:
```bash
docker pull <DOCKER_USERNAME>/hr-service:latest
docker run -d -p 8080:8080 <DOCKER_USERNAME>/hr-service:latest
```

## Điểm bảo mật
- Không hard-code tài khoản: file chỉ dùng `$DOCKER_USERNAME`, `$DOCKER_PASSWORD`.
- `--password-stdin` giúp mật khẩu không xuất hiện trong log job hay danh sách tiến trình.
- `DOCKER_PASSWORD` để **Masked**, nên GitLab tự che giá trị nếu nó lỡ in ra log.
- `docker logout` trong `after_script` xóa thông tin đăng nhập khỏi runner.

## Cần nộp
- [x] File `.gitlab-ci.yml` (thư mục này)
- [ ] Link Docker Hub repo: `https://hub.docker.com/r/<DOCKER_USERNAME>/hr-service`
- [ ] Ảnh chụp màn hình trang CI/CD Variables
