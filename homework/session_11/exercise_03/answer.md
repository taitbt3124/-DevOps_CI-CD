### 1. Cài đặt Certbot và plugin Nginx trên Ubuntu

```bash
sudo apt update
sudo apt install -y certbot python3-certbot-nginx

```

---

### 2. Cấp phát SSL tự động và cấu hình Nginx cho `api.my-ecommerce.com`

```bash
sudo certbot --nginx -d api.my-ecommerce.com

```

Trong quá trình chạy, Certbot sẽ yêu cầu nhập email nhận thông báo hết hạn/bảo mật, đồng ý điều khoản dịch vụ, và hỏi có muốn tự động chuyển hướng toàn bộ HTTP (port 80) sang HTTPS (port 443) hay không (chọn **Redirect**).

---

### 3. Cấu hình Nginx HTTPS thủ công (Port 443) & Redirect từ Port 80

Khi cấu hình HTTPS thủ công (hoặc xem cách Certbot sinh file), bạn tách riêng block cổng `80` để chuyển hướng `301` sang `https://` và block cổng `443` bật `ssl` cùng cặp file chứng chỉ do Let's Encrypt tạo tại `/etc/letsencrypt/live/<domain>/`:

```nginx
# Chuyển hướng toàn bộ HTTP (Port 80) sang HTTPS (Port 443)
server {
    listen 80;
    listen [::]:80;

    server_name api.my-ecommerce.com;

    return 301 https://$host$request_uri;
}

# Phục vụ HTTPS (Port 443) và reverse proxy tới API Gateway
server {
    listen 443 ssl http2;
    listen [::]:443 ssl http2;

    server_name api.my-ecommerce.com;

    # Đường dẫn chứng chỉ SSL và khóa riêng (private key)
    ssl_certificate /etc/letsencrypt/live/api.my-ecommerce.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/api.my-ecommerce.com/privkey.pem;

    # Khuyến nghị giao thức TLS hiện đại
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_prefer_server_ciphers off;

    location / {
        proxy_pass http://localhost:8080;
        proxy_http_version 1.1;

        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}

```

Kiểm tra cú pháp và nạp lại cấu hình:

```bash
sudo nginx -t && sudo systemctl reload nginx

```

---

### 4. Bẫy: Tự động gia hạn (renew) chứng chỉ Let's Encrypt (hạn 90 ngày)

Chứng chỉ Let's Encrypt có hiệu lực **90 ngày**; thông thường Certbot chỉ thực sự gia hạn khi chứng chỉ còn **dưới 30 ngày**. Trên Ubuntu hiện đại, gói `certbot` thường đã tự đăng ký **systemd timer** (`certbot.timer`), nhưng bạn nên kiểm tra và chuẩn bị cả **cronjob** (hoặc `--deploy-hook` để reload Nginx sau khi gia hạn):

**Kiểm tra trạng thái systemd timer và chạy thử (dry-run):**

```bash
sudo systemctl status certbot.timer
sudo certbot renew --dry-run

```

**Cấu hình Cronjob gia hạn định kỳ (ví dụ chạy lúc 02:30 mỗi ngày và reload Nginx nếu có gia hạn):**

```bash
sudo crontab -e

```

Thêm dòng sau vào cuối file crontab:

```cron
30 2 * * * /usr/bin/certbot renew --quiet --deploy-hook "systemctl reload nginx"

```

* **Lưu ý:** Tránh chạy đồng thời cả `certbot.timer` lẫn cronjob nếu không cần thiết (nếu dùng cronjob, có thể vô hiệu hóa `certbot.timer` bằng `sudo systemctl disable --now certbot.timer`) và luôn đảm bảo cổng `80` hoặc `443` mở để xác thực ACME challenge thành công.
