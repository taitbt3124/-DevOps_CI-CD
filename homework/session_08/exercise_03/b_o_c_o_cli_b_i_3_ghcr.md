# Báo cáo Bài 3: Thiết lập quy trình Build và Push Image lên GHCR

## 1. Xác thực với GitHub Container Registry (GHCR)
Sử dụng Personal Access Token (PAT) đã được cấp quyền `write:packages` và `read:packages` để đăng nhập qua Docker CLI (sử dụng cờ `--password-stdin` để đảm bảo bảo mật):

```bash
export CR_PAT=ghp_x9A2kL8mPqR4vT7wY1zN5bC3dF6gH0jK9lM
echo $CR_PAT | docker login ghcr.io -u dev-junior --password-stdin
```

## 2. Build và Tag Image theo chuẩn Namespace của GHCR
Đóng gói mã nguồn dịch vụ `payment-service` và gắn tag phiên bản `1.0.0` trỏ trực tiếp tới namespace cá nhân trên `ghcr.io`:

```bash
docker build -t ghcr.io/dev-junior/payment-service:1.0.0 .
```

*(Hoặc nếu đã build image cục bộ trước đó với tên `payment-service:latest`)*:
```bash
docker tag payment-service:latest ghcr.io/dev-junior/payment-service:1.0.0
```

## 3. Đẩy Image lên Registry
Thực hiện push image đã gắn tag chuẩn lên hệ thống lưu trữ của GitHub:

```bash
docker push ghcr.io/dev-junior/payment-service:1.0.0
```

## 4. Đường dẫn (URL) tới Package trên GitHub
- **Package URL:** `https://github.com/dev-junior?tab=packages`
- **Container Image Pull URL:** `ghcr.io/dev-junior/payment-service:1.0.0`