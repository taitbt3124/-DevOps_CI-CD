1. Cấu hình Nginx hoàn chỉnh với HTTP Security Headers
Nginx
server {
    listen 443 ssl;
    server_name secure.example.com;

    ssl_certificate /etc/nginx/ssl/server.crt;
    ssl_certificate_key /etc/nginx/ssl/server.key;

    # HTTP Security Headers
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
Ý nghĩa từng header:

X-Frame-Options: SAMEORIGIN — Chống Clickjacking, chỉ cho phép nhúng trang vào <iframe>/<frame> trên cùng origin.

X-Content-Type-Options: nosniff — Chống MIME-sniffing, buộc trình duyệt tuân thủ đúng Content-Type do server khai báo (giảm rủi ro thực thi mã độc/XSS từ file tải lên).

Strict-Transport-Security: max-age=31536000; includeSubDomains (HSTS) — Ép trình duyệt luôn dùng HTTPS trong 1 năm (31536000 giây) cho domain và mọi subdomain.

Từ khóa always giúp Nginx trả về các header này cả trên những mã phản hồi lỗi (4xx, 5xx), không chỉ trên 2xx/3xx. (Lưu ý: trong Nginx, nếu một location con có định nghĩa riêng add_header, nó sẽ ghi đè tập add_header kế thừa từ block server cha.)

Kiểm tra cấu hình và nạp lại Nginx:

Bash
sudo nginx -t && sudo systemctl reload nginx


2. Câu lệnh curl -I kiểm chứng headers
Bash
curl -I https://secure.example.com
Nếu đang test trực tiếp trên máy chủ khi DNS chưa trỏ hoặc chưa mở cổng từ ngoài, bạn có thể ép host và bỏ qua kiểm tra cert tự ký nếu cần:

Bash
curl -Ik --resolve secure.example.com:443:127.0.0.1 https://secure.example.com
Trong output trả về, kiểm tra các dòng sau xuất hiện đúng giá trị:

x-frame-options: SAMEORIGIN

x-content-type-options: nosniff

strict-transport-security: max-age=31536000; includeSubDomains
