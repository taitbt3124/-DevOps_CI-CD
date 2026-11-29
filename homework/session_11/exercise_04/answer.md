1. Cấu hình tối ưu: client_max_body_size (10MB) và nén gzip
Mặc định Nginx giới hạn kích thước request body là 1m (1MB), nên file ảnh 3MB sẽ bị chặn ngay ở tầng Nginx với mã lỗi 413 Request Entity Too Large. Bạn có thể đặt client_max_body_size 10M; ở http, server, hoặc location (ví dụ /api/users/avatar hoặc toàn bộ server), và bật gzip trong block http hoặc server:

Nginx
server {
    listen 80;
    server_name domain.com www.domain.com;

    client_max_body_size 10M;

    gzip on;
    gzip_vary on;
    gzip_proxied any;
    gzip_comp_level 5;
    gzip_min_length 1024;
    gzip_types
        text/plain
        text/css
        text/javascript
        application/javascript
        application/json
        application/xml
        image/svg+xml;

    location /api/ {
        proxy_pass http://localhost:8080;
        proxy_http_version 1.1;

        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    location / {
        proxy_pass http://localhost:3000;
        proxy_http_version 1.1;

        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
2. Bẫy cực kỳ nguy hiểm: systemctl reload nginx vs systemctl restart nginx trên Production
Trên môi trường production, luôn dùng systemctl reload nginx thay vì systemctl restart nginx.

Lệnh kiểm tra cú pháp trước tiên: Luôn chạy sudo nginx -t đầu tiên. Lệnh này kiểm tra cú pháp và đường dẫn file cấu hình trước khi áp dụng; chỉ khi báo syntax is ok và test is successful mới tiến hành reload.

Sự khác biệt chí mạng với khách hàng đang online:

systemctl reload nginx (Zero-downtime reload): Tiến trình master của Nginx đọc cấu hình mới, khởi tạo các worker mới với cấu hình đó, cho phép các worker cũ hoàn tất nốt các kết nối/request đang xử lý rồi mới đóng lại. Người dùng đang thanh toán, duyệt web hoặc upload dữ liệu không bị ngắt kết nối đột ngột hay rớt request.

systemctl restart nginx (Gián đoạn dịch vụ): Dừng hẳn toàn bộ tiến trình Nginx hiện tại (đóng socket/kết nối đang mở) rồi khởi động lại từ đầu. Nếu cấu hình mới có lỗi cú pháp, dịch vụ sẽ dừng hẳn và sập web cho tới khi sửa xong; ngay cả khi cấu hình đúng, các kết nối đang dở dang trên production vẫn có thể bị ngắt hoặc lỗi.
