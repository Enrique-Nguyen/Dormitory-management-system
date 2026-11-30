# Kế hoạch sửa lỗi sau lượt kiểm thử 30/11/2026

> Phiên bản 0.1 · 30/11/2026
> Nguồn lỗi: [báo cáo kiểm thử](Bao-cao-kiem-thu-E2E-2026-11-30.md), kiểm trên commit `bffc264`. Hướng sửa dựa trên đọc mã tại commit đó.
> Đây là **kế hoạch**, chưa sửa mã nào. Các mục "Cần quyết định" phải được người phụ trách chốt trước khi làm.

## 1. Tổng hợp và thứ tự

| Thứ tự | Mã | Mức | Nội dung | Yêu cầu | Ước lượng (ngày-người) | Cần quyết định trước |
|---:|---|---|---|---|---:|---|
| 1 | DEF-05 | P1 | Phát hành hóa đơn không tạo thông báo | FR-BIL-04, 07 (Must), AT-20 | 1–1,5 | Có (Q1, Q2) |
| 2 | DEF-06 | P1 | "Phòng của tôi" thiếu bạn cùng phòng, trưởng phòng | FR-ROOM-08 (Must) | 1–1,5 | Có (Q3) |
| 3 | DEF-04 | P2 | API tạo Staff thiếu đơn vị trả 404 | FR-ACC-06 | 0,25 | Không |
| 4 | OBS-01 | P2 | Mật khẩu tạm cấu hình sai báo như Keycloak sập | FR-ACC-05, 07 | 0,5 | Có (Q4) |
| 5 | OBS-02 | Cần xác nhận | Trang Keycloak hiển thị tiếng Anh | NFR-USA | 0,5–1 | Không, nhưng phải xác nhận trước |
| 6 | OBS-03 | Cần xác nhận | Cột "Đơn vị" hiện số ID | UI | 0,5 | Không, nhưng phải xác nhận trước |

Tổng phần sửa: khoảng **4–5,5 ngày-người**, chưa gồm review. DEF-04 làm được ngay. DEF-05 và DEF-06 độc lập nhau nên hai người có thể làm song song.

## 2. Câu hỏi cần chốt

| # | Câu hỏi | Đề xuất |
|---|---|---|
| Q1 | Hóa đơn điện nước gửi cho ai? FR-BIL-04 và AT-20 ghi trưởng phòng; UC-21 ghi trưởng phòng **và các thành viên** | Gửi cho mọi người đang ở (`STAY`), gồm trưởng phòng. Thỏa cả ba chỗ; phòng chưa có trưởng phòng (UC-21 3a) dùng cùng một quy tắc. Sửa FR-BIL-04 cho khớp |
| Q2 | Hóa đơn tạo tay (`MANUAL`) có gửi thông báo không? | Chưa gửi: FR-BIL-07 gắn thông báo với thao tác phát hành, và bản tạo tay còn được sửa hoặc xóa khi chưa thanh toán |
| Q3 | Sinh viên đang giữ chỗ (`HOLD`) có thấy bạn cùng phòng không, và có bị liệt kê không? | Chỉ người đang ở (`STAY`) được thấy và được liệt kê, vì người giữ chỗ chưa kích hoạt hợp đồng |
| Q4 | Mật khẩu cấu hình sai: dừng ngay lúc khởi động hay báo mã lỗi riêng? | Dừng lúc khởi động, thông báo nêu tên biến và không in giá trị |

## 3. Chi tiết từng lỗi

### 3.1. DEF-05: hóa đơn không tạo thông báo

**Nguyên nhân.** `issueRoomFee` và `issueUtility` trong [InvoiceServiceImpl.java](../../DMS/backend/src/main/java/vn/edu/tlu/dms/billing/service/impl/InvoiceServiceImpl.java) chỉ lưu hóa đơn, lịch sử và audit. Module `billing` không phát sự kiện. `NotificationSource.INVOICE_ISSUED` và đường dẫn `/invoices` đã có sẵn ở `NotificationServiceImpl`.

**Hướng sửa** (giữ thứ tự phụ thuộc `billing` → `notification`, không gọi ngược):

1. Thêm một sự kiện trong `billing/domain`, mang **danh sách** hóa đơn vừa tạo của một đợt (ID, loại, sinh viên hoặc phòng, kỳ, hạn đóng, số tiền).
2. Phát sự kiện một lần ở cuối mỗi hàm phát hành, chỉ khi có hóa đơn mới.
3. Thêm listener trong `notification/service/impl` theo mẫu có sẵn: `@TransactionalEventListener(AFTER_COMMIT)`, `@Transactional(REQUIRES_NEW)`, lỗi chỉ ghi log. Lỗi của một hóa đơn không được chặn các hóa đơn còn lại.
4. Người nhận: phí phòng gửi sinh viên của hóa đơn; điện nước theo Q1, lấy qua `OccupancyQuery.findOccupantsAt` (và `isRoomLeader` nếu chỉ gửi trưởng phòng). Gọi `NotificationService.notifyUsers(..., INVOICE_ISSUED, invoiceId)`.
5. Nội dung thông báo và hạn đóng lấy từ hằng số message tập trung và dữ liệu hóa đơn; không hardcode.

**Rủi ro.** Phát hành toàn KTX khoảng 1.500 hóa đơn: listener đồng bộ cộng thêm thời gian vào request. Phải đo với NFR-PER-02 (dưới 30 giây) trước khi kết luận; nếu vượt thì mới tính đến ghi theo lô hoặc chạy bất đồng bộ.

**Kiểm chứng.**
- Unit cho listener: phí phòng, điện nước, phòng chưa có trưởng phòng, phòng không có người, lỗi một người nhận.
- Test tích hợp: phát hành tạo đúng số thông báo; phát hành lại không tạo thêm; phát hành bị rollback không có thông báo.
- E2E: BIL-08, 09, 10, NOT-05, AT-20.

**Xong khi:** sinh viên thấy thông báo trong hộp thư và bấm vào đến màn hóa đơn; không có thông báo trùng.

### 3.2. DEF-06: "Phòng của tôi" thiếu thông tin

**Nguyên nhân.** `searchMyRoomByPage` trong [OverviewServiceImpl.java](../../DMS/backend/src/main/java/vn/edu/tlu/dms/notification/service/impl/OverviewServiceImpl.java) chỉ đọc `v_current_stay`. API-Spec (bảng API phòng) đã yêu cầu "bạn cùng phòng (họ tên), trưởng phòng".

**Hướng sửa.**
1. Giữ endpoint và phạm vi hiện tại (người dùng lấy từ server). Bổ sung vào mỗi dòng hai trường: trưởng phòng và danh sách bạn cùng phòng, **chỉ có họ tên**.
2. Lấy người đang ở qua `OccupancyQuery`; `Occupant` chỉ có ID nên lấy họ tên qua Service công khai của module `account`. Truy vấn tên theo lô, tránh mỗi người một lần gọi.
3. Áp dụng Q3 cho `HOLD`.
4. Frontend: cập nhật resource `myRoom` trong `resources.ts` và phần xem chi tiết; kiểm ở 360 px. Có trạng thái "chưa có trưởng phòng".
5. Ghi rõ tên trường vào API-Spec và bỏ mục giới hạn tương ứng trong `DMS/backend/README.md`.

**Rủi ro.** Lộ thông tin cá nhân. Test phải khẳng định phản hồi không có số điện thoại, mã sinh viên, ID người khác ngoài những gì API-Spec cho phép, và sinh viên không ở không nhận được gì.

**Kiểm chứng:** test tích hợp (đang ở, giữ chỗ, không ở, phòng không có trưởng phòng, bạn đã chuyển đi); E2E ROOM-14 ở cả API và giao diện.

### 3.3. DEF-04: API tạo Staff thiếu đơn vị trả 404

**Nguyên nhân.** `requireUnit` ở [AccountReferenceServiceImpl.java](../../DMS/backend/src/main/java/vn/edu/tlu/dms/account/service/impl/AccountReferenceServiceImpl.java) ném `notFound()` cho cả `id == null`. Giao diện đã chặn đúng nên người dùng thường không gặp.

**Hướng sửa.** Trong nhánh tạo của `UserServiceImpl`, nếu vai trò cần đơn vị mà `managementUnitId` trống thì ném lỗi validation trên field `managementUnitId`, dùng hằng số có sẵn `UNIT_REQUIRED_FOR_ROLE`. ID có giá trị nhưng không tồn tại vẫn giữ 404. Không đổi `requireUnit` vì `BuildingServiceImpl` của module `room` cũng đang gọi hàm này, và hành vi 404 cho ID lạ là đúng. Nhánh sửa tài khoản cũng gọi hàm này, cần rà lại cùng lúc.

**Kiểm chứng:** test tạo STAFF và TECHNICIAN thiếu đơn vị (400, đúng field, không tạo tài khoản ở DMS và Keycloak), ID không tồn tại (404); chạy lại ACC-06 ở API và giao diện.

### 3.4. OBS-01: mật khẩu tạm cấu hình sai

**Nguyên nhân.** `newTemporaryPassword` trong [AuthServiceImpl.java](../../DMS/backend/src/main/java/vn/edu/tlu/dms/account/service/impl/AuthServiceImpl.java) dùng thẳng giá trị cấu hình. Hàm `translate` của `KeycloakIdentityAccountServiceImpl` đổi mọi lỗi khác 409 thành `IDENTITY_UNAVAILABLE`, nên lỗi chính sách mật khẩu bị che.

**Hướng sửa** (theo đề xuất Q4):
1. Khi khởi động, nếu `DMS_DEFAULT_PASSWORD` khác rỗng thì kiểm độ dài 8–64, có chữ và số. Sai thì không khởi động; thông báo nêu tên biến, **không in giá trị**. Quy tắc khai ở một chỗ.
2. Quy tắc "không dùng lại mật khẩu cũ" của Keycloak không kiểm được lúc khởi động; ghi rõ giới hạn này.
3. Ghi log nguyên nhân gốc (đã bỏ dữ liệu nhạy cảm) trong `translate` để sự cố identity khác cũng dễ tìm.

Nếu chọn báo lỗi lúc thao tác thay vì lúc khởi động: thêm mã lỗi mới và cập nhật đồng thời API-Spec mục 5 và `errorMessages.ts`.

**Kiểm chứng:** unit cho các giá trị hợp lệ, sai và rỗng; chạy lại ACC-20, 21, 22.

### 3.5. OBS-02: trang Keycloak tiếng Anh

**Hiện trạng.** Ảnh [đăng nhập sai](e2e-artifacts-20261130/screenshots/e2e-auth-02-retest.png) và [buộc đổi mật khẩu](e2e-artifacts-20261130/screenshots/auth05-forced-change.png) hiện tiếng Anh. `messages_en.properties` ghi realm không bật đa ngôn ngữ nên dùng gói "en", và mới chỉ viết tiếng Việt cho một khóa.

**Bước 1, xác nhận:** mở trang đăng nhập của realm demo.
**Bước 2, sửa:** ưu tiên bật đa ngôn ngữ với mặc định `vi` trong realm mẫu, **sau khi kiểm** bản Keycloak 26.8.1 có gói tiếng Việt đủ dùng. Nếu không đủ, viết thêm khóa tiếng Việt cho các màn đăng nhập, đổi mật khẩu và báo lỗi theo cách đang làm. `--import-realm` bỏ qua realm đã tồn tại, nên cần hướng dẫn hoặc script cập nhật cho máy đã có realm.

**Kiểm chứng:** AUTH-02, 03, 05, 06 và ảnh chụp mới.

### 3.6. OBS-03: cột "Đơn vị" hiện số ID

**Hiện trạng.** Ảnh [danh sách tài khoản](e2e-artifacts-20261130/screenshots/admin-users-desktop.png) hiện cột "Đơn vị" là `1`, `2`; ảnh [đơn đăng ký của sinh viên](e2e-artifacts-20261130/screenshots/student-applications-360.png) hiện "Đơn vị: 1". Phát hiện khi soát ảnh, chưa gắn testcase.

**Bước 1:** xem phản hồi API có trả tên đơn vị không. `resources.ts` đã ánh xạ `managementUnitId` sang `managementUnitName`/`unitName`.
**Bước 2:** nếu thiếu, bổ sung tên đơn vị vào DTO danh sách (truy vấn theo lô); nếu đã có, sửa ánh xạ cột ở frontend. Rà các cột khóa ngoại khác theo cùng cách.

## 4. Việc liên quan chưa phải lỗi đã xác nhận

Các mục dưới đây **chưa chạy để xác nhận**, không đưa vào ước lượng ở mục 1.

| Mã | Nội dung | Ca bị ảnh hưởng | Việc cần làm |
|---|---|---|---|
| G1 | Chưa thấy chức năng điều chỉnh hóa đơn (chỉ có cột và câu thông báo lỗi) | BIL-20, FR-BIL-12 (Should) | Quyết định làm hay hoãn; chốt cách ghi (dòng điều chỉnh ở kỳ kế tiếp theo SRS, khác với câu lỗi hiện có) |
| G4 | Chưa thấy API công nợ riêng và báo cáo theo kỳ | BIL-25, FR-BIL-11 (Should) | Xác nhận phạm vi rồi lập việc phát triển |
| G5 | Hủy giữ chỗ và tự hủy quá hạn không có thông báo | REG-20, XF-05 | Chốt kỳ vọng; FR-NOT-04 không liệt kê sự kiện này |
| AT-07 | Chưa thấy test chèn lỗi giữa transaction chuyển phòng | AT-07 | Thêm test tích hợp |
| BIL-13 | Thiếu dữ liệu "đang trong hè" | BIL-13, AT-26 | Tạo dữ liệu theo ngày tương đối |
| AUTH-11 | Thiếu token ký hợp lệ nhưng sai issuer/audience | AUTH-11, AT-30 | Thêm realm phụ cho test |
| Harness | Script API và giao diện chỉ có trên một máy, còn đường dẫn cố định và đi kèm file chứa thông tin đăng nhập | Mọi lượt sau | Đưa vào `DMS/frontend/e2e/`, đọc tài khoản từ biến môi trường, không mang theo file ngữ cảnh |

## 5. Cách làm và điều kiện đóng

- **Nhánh:** theo quy ước dự án, mỗi nhóm một nhánh từ `develop` mới nhất: `fix/billing-thong-bao-hoa-don` (DEF-05), `fix/room-phong-cua-toi` (DEF-06), `fix/account-loi-tao-tai-khoan` (DEF-04, OBS-01), `fix/shared-hien-thi-tieng-viet` (OBS-02, 03). PR vào `develop`, 1 approval, CI xanh.
- **Mỗi lỗi:** viết test tái hiện (đỏ) trước, sửa cho xanh, chạy `mvnw verify`, lint, build, rồi chạy lại ca E2E ghi ở mục 3.
- **Tài liệu:** đổi hợp đồng API hoặc quy tắc thì cập nhật SRS, API-Spec, `errorMessages.ts` trong cùng PR và tăng phiên bản.
- **Không sửa migration đã chạy.** Các lỗi trên dự kiến không cần migration mới.
- **Đóng lỗi khi:** ca E2E liên quan đạt đủ lớp yêu cầu, có ảnh mới cho phần giao diện, và kết quả được ghi vào lượt báo cáo mới, không ghi đè báo cáo cũ.
- **Hồi quy sau cả đợt:** `mvnw verify`, 14 test Playwright, bộ API và giao diện đã chạy ngày 30/11.
