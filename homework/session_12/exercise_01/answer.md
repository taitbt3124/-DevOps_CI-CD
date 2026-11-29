1. Xác định nguyên nhân lỗiThông báo lỗi nginx: [emerg] unexpected "proxy_set_header" in /etc/nginx/sites-enabled/app.conf:7 cho thấy Nginx gặp từ khóa proxy_set_header ở dòng 7 khi chưa kết thúc câu lệnh trước đó.Dòng lỗi: proxy_pass http://localhost:8080 (dòng 6) đang thiếu dấu chấm phẩy (;) ở cuối chỉ thị.Giải thích: Trong cú pháp Nginx, mọi chỉ thị đơn (simple directive) đều phải kết thúc bằng dấu ;. Khi thiếu dấu ;, Nginx hiểu proxy_set_header Host $host; ngay dòng dưới là phần tiếp theo của proxy_pass, dẫn đến báo lỗi cú pháp ngay tại dòng có proxy_set_header.

2. Cấu hình app.conf sau khi sửaNginxserver {
    listen 80;
    server_name example.com;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
(Lưu ý: Vì /etc/nginx/sites-enabled/app.conf thường là symlink trỏ tới /etc/nginx/sites-available/app.conf, sửa trực tiếp file đang được include sẽ cập nhật cả hai.)

3. Lệnh kiểm tra cấu hình và reload dịch vụKiểm tra cú pháp cấu hình trước khi áp dụng:Bashsudo nginx -t
Kết quả mong đợi: Hiển thị nginx: the configuration file /etc/nginx/nginx.conf syntax is ok và nginx: configuration file /etc/nginx/nginx.conf test is successful.Reload Nginx để áp dụng cấu hình mới không gián đoạn:Bashsudo systemctl reload nginx
Kết quả mong đợi: Lệnh thoát với mã 0 (không báo lỗi), và kiểm tra sudo systemctl status nginx cho thấy dịch vụ đang ở trạng thái active (running).
