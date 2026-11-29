1. Cấu hình Nginx sau khi cập nhật timeout (120s)
Nginx
server {
    listen 80;
    server_name api.example.com;

    location /api/export/ {
        proxy_pass http://localhost:8080;

        proxy_connect_timeout 120s;
        proxy_send_timeout 120s;
        proxy_read_timeout 120s;
    }
}
Sau khi cập nhật, kiểm tra cú pháp và reload cấu hình:

Bash
sudo nginx -t && sudo systemctl reload nginx
2. Giải thích ý nghĩa các thông số timeout
Mặc định của Nginx cho các thông số này là 60s, nên tác vụ export mất ~90 giây sẽ bị ngắt và trả về 504 Gateway Time-out:

proxy_read_timeout 120s; (Quan trọng nhất cho tình huống này): Thời gian tối đa Nginx chờ đọc dữ liệu phản hồi từ upstream (Spring Boot) sau khi đã thiết lập kết nối. Khi Spring Boot xử lý báo cáo lâu hơn 60 giây trước khi gửi byte phản hồi tiếp theo/hoàn tất, vượt ngưỡng mặc định sẽ gây lỗi 504.

proxy_send_timeout 120s;: Thời gian tối đa Nginx chờ gửi request (hoặc từng gói dữ liệu request) sang upstream. Nếu gửi payload/request lớn sang backend bị chậm, Nginx sẽ ngắt nếu vượt quá giới hạn này.

proxy_connect_timeout 120s;: Thời gian tối đa Nginx chờ thiết lập kết nối TCP ban đầu tới máy chủ upstream (localhost:8080). Thường kết nối nội bộ chỉ mất vài mili-giây, nhưng đặt đồng bộ giúp tránh timeout sớm nếu hệ thống tải cao.

(Lưu ý thực tế: Với báo cáo chạy lâu như 90 giây, ngoài việc tăng proxy_read_timeout, trên hệ thống production người ta cũng thường cân nhắc xử lý bất đồng bộ/job nền để tránh giữ kết nối HTTP mở quá lâu.)
