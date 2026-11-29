Tại sao phải truyền X-Forwarded-For? Không truyền thì Backend thấy IP của ai?
Nếu không truyền X-Forwarded-For, Backend API Gateway sẽ chỉ thấy IP của chính Nginx (thường là 127.0.0.1 hoặc IP nội bộ của container/máy chủ chạy Nginx), chứ không thấy IP thật của người dùng.

Lý do: Kết nối TCP trực tiếp tới cổng 8080 được mở bởi Nginx, nên ở tầng mạng của Backend, địa chỉ nguồn (remote_addr) luôn là Nginx.

Tác dụng của X-Forwarded-For: Header này ghi lại chuỗi địa chỉ IP của client gốc và các proxy trung gian đi qua ($proxy_add_x_forwarded_for nối thêm $remote_addr vào danh sách hiện có).

Ý nghĩa thực tế: Khi thiếu X-Forwarded-For, các tính năng phụ thuộc IP thật ở Backend như rate limiting (chống brute-force/DDoS theo IP), chặn IP xấu, ghi log truy cập hoặc định vị địa lý sẽ áp nhầm lên IP của Nginx—dẫn tới nguy cơ chặn nhầm toàn bộ lưu lượng người dùng.
