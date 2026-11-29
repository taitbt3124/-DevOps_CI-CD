1. Pipeline câu lệnh Linux tìm Top 5 IP gây lỗi HTTP 404
Bash
grep '" 404 ' /var/log/nginx/access.log | awk '{print $1}' | sort | uniq -c | sort -rn | head -n 5
(Hoặc lọc trực tiếp theo cột status code 404 bằng awk để tránh khớp nhầm chuỗi " 404 " nằm trong User-Agent hoặc URI:)

Bash
awk '$9 == 404 {print $1}' /var/log/nginx/access.log | sort | uniq -c | sort -rn | head -n 5
Áp dụng lên file log mẫu ở đề bài, kết quả sẽ là:

2 192.168.1.15 (2 lần 404: /.env và /api/.env)

1 10.0.0.5 (1 lần 404: /.env)

2. Tác dụng của từng lệnh trong chuỗi pipeline
grep '" 404 ' /var/log/nginx/access.log (hoặc awk '$9 == 404 {print $1}'): Lọc ra các dòng log có mã trạng thái HTTP là 404 (Not Found) từ file access.log. Dấu cách quanh " 404 " giúp giảm nhầm lẫn với kích thước response hoặc chuỗi khác.

awk '{print $1}': Tách từng dòng theo khoảng trắng mặc định và in ra trường đầu tiên ($1), chính là địa chỉ IP của client gửi request.

sort: Sắp xếp danh sách các địa chỉ IP theo thứ tự bảng chữ cái/số để các IP giống nhau nằm cạnh nhau — điều kiện bắt buộc trước khi dùng uniq -c.

uniq -c: Gộp các dòng trùng nhau liên tiếp và đếm số lần xuất hiện của từng IP (-c = count), xuất ra dạng <số_lần> <địa_chỉ_IP>.

sort -rn: Sắp xếp kết quả đếm theo thứ tự giảm dần dựa trên giá trị số (-r = reverse/giảm dần, -n = numeric/so sánh theo số thay vì chuỗi ký tự, tránh trường hợp 9 đứng sau 10).

head -n 5: Lấy ra 5 dòng đầu tiên, tương ứng với Top 5 địa chỉ IP có số lượng request trả về 404 cao nhất để kiểm tra hoặc chặn.
