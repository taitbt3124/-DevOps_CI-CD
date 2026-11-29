1. Ý nghĩa của chỉ thị proxy_pass
proxy_pass là chỉ thị cốt lõi của mô hình Reverse Proxy trong Nginx, dùng để xác định địa chỉ đích (upstream server) mà Nginx sẽ chuyển tiếp request khớp với location tới.

Trong cấu hình trên, mọi request đến cổng 80 (location /) sẽ được Nginx chuyển tiếp nội bộ tới http://localhost:3000, nhận phản hồi từ ứng dụng React rồi trả lại cho trình duyệt người dùng.

Người dùng chỉ thấy [http://domain.com](http://domain.com) mà không cần biết ứng dụng thực tế đang lắng nghe ở cổng 3000 hay cấu trúc mạng nội bộ phía sau.

2. Bẫy: Ứng dụng React ở port 3000 bị sập thì Nginx trả về mã lỗi nào?
Nginx sẽ trả về 502 Bad Gateway.

Nguyên nhân: Nginx vẫn đang chạy và nhận được request từ client ở cổng 80, nhưng khi cố gắng kết nối tới localhost:3000 để lấy phản hồi thì bị từ chối kết nối hoặc không nhận được phản hồi hợp lệ do tiến trình ở port 3000 đã dừng/sập.

Phân biệt nhanh với 504 Gateway Timeout: 502 xảy ra khi kết nối tới upstream thất bại/lỗi phản hồi; 504 xảy ra khi upstream vẫn mở kết nối nhưng xử lý quá chậm, vượt quá thời gian chờ (proxy_read_timeout) của Nginx.
