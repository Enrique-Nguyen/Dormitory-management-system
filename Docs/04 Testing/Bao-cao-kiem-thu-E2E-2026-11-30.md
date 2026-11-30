# Báo cáo kiểm thử DMS, lượt ngày 30/11/2026

| | |
|---|---|
| Phiên bản được kiểm | commit `bffc264`, nhánh `feature/account-social-login` |
| Người thực hiện | Claude Code, theo yêu cầu của người phụ trách |
| Kế hoạch | [E2E-ke-hoach-va-testcase.md](E2E-ke-hoach-va-testcase.md) (mục 8) |
| Bằng chứng | [e2e-artifacts-20261130](e2e-artifacts-20261130/) |

## 1. Kết luận

- **Chưa đủ điều kiện nghiệm thu.** Trong 232 testcase: **26 đạt trọn, 100 đạt một phần, 3 lỗi, 1 bị chặn, 102 chưa chạy.** P0 mới đạt trọn 19/143.
- Không phát hiện hồi quy trên những gì đã chạy: **cả 22 ca đạt ngày 24/11 vẫn đạt** sau khi nâng Spring Boot 4.2.0 và thêm commit `bffc264`.
- Backend `clean verify`: **543/543 test đạt**, độ phủ dòng tầng Service **83,78%** (ngưỡng 60%).
- **Ba lỗi ngày 24/11 không còn tái hiện** ở các điểm đã kiểm.
- Ghi nhận **3 lỗi sản phẩm** (DEF-05, DEF-06, và DEF-04 chỉ ảnh hưởng lời gọi API trực tiếp) và **2 vấn đề cần nhóm quyết định** (OBS-01, 02).
- **Chưa kiểm đăng nhập Google/Microsoft** (AUTH-20..25). Mới kiểm trường hợp không cấu hình (AUTH-19). Đây là phần chính của nhánh, nên chưa đạt cổng merge đề xuất ở mục 8.7 của kế hoạch.

## 2. Kết quả theo loại kiểm thử

| Loại | Kết quả | Ghi chú |
|---|---|---|
| Backend `mvnw clean verify` | 543/543 đạt (45 bộ) | Database ICU `vi-VN` mới, PostgreSQL 16 thật, không dùng Testcontainers vì Docker tắt |
| Frontend lint, kiểm kiểu, build | Đạt | oxlint không báo lỗi; build còn cảnh báo bundle > 500 kB |
| Playwright trong repo | 14/14 đạt | Đăng nhập 4 vai trò, chặn sai cổng |
| API end-to-end (Keycloak, backend, CSDL thật) | 197 đạt, 2 bị chặn, 0 lỗi | Bộ test ngày 24/11, đã chỉnh bốn kỳ vọng sai của script (mục 6) |
| Giao diện trên trình duyệt | 60/62, tái kiểm 4/4 | Hai ca không đạt là lỗi script cũ (chờ phần tử Keycloak không còn); bản tái kiểm đúng cách đạt |
| Ca bổ sung (tài khoản, phiên, mật khẩu tạm, popup, khoảng trống chức năng) | 12 đạt, 4 không đạt (1 chỉ ở lớp API, xem DEF-04) | Gồm cả hai lượt khởi động lại backend với cấu hình mật khẩu tạm khác nhau |
| Toàn vẹn dữ liệu cuối lượt | Đạt | Không giường/sinh viên nào có hai phân phòng mở; không phân phòng mở trên hợp đồng đã đóng; không hoàn cọc trùng |

Lượt `verify` **đầu tiên có 6 lỗi** trong `SystemJobsIntegrationTest` (hết giờ chờ khóa). Nguyên nhân là cấu hình chạy: tôi giới hạn pool 2 kết nối theo lượt cũ, trong khi hàm chờ khóa của test cần thêm kết nối để quan sát. Lượt thứ hai dùng pool mặc định, chạy lại trọn bộ trên database mới và đạt hết. Số liệu cả hai lượt nằm trong `backend-verify.json`.

## 3. Theo module

| Module | Tổng | Đạt | Một phần | Lỗi | Bị chặn | Chưa chạy |
|---|---:|---:|---:|---:|---:|---:|
| AUTH | 25 | 7 | 10 | 0 | 0 | 8 |
| ACC | 23 | 3 | 9 | 1 | 0 | 10 |
| RBAC | 16 | 2 | 9 | 0 | 0 | 5 |
| ROOM | 18 | 0 | 8 | 1 | 0 | 9 |
| REG | 24 | 4 | 9 | 0 | 0 | 11 |
| CON | 25 | 3 | 8 | 0 | 0 | 14 |
| MNT | 20 | 1 | 12 | 0 | 0 | 7 |
| BIL | 27 | 1 | 12 | 1 | 1 | 12 |
| SUM | 9 | 0 | 7 | 0 | 0 | 2 |
| NOT | 9 | 0 | 4 | 0 | 0 | 5 |
| JOB | 7 | 3 | 1 | 0 | 0 | 3 |
| UI | 15 | 1 | 6 | 0 | 0 | 8 |
| SEC | 8 | 1 | 5 | 0 | 0 | 2 |
| XF | 6 | 0 | 0 | 0 | 0 | 6 |
| **Cộng** | **232** | **26** | **100** | **3** | **1** | **102** |

| Ưu tiên | Tổng | Đạt | Một phần | Lỗi | Bị chặn | Chưa chạy |
|---|---:|---:|---:|---:|---:|---:|
| P0 | 143 | 19 | 80 | 2 | 1 | 41 |
| P1 | 73 | 6 | 20 | 1 | 0 | 46 |
| P2 | 16 | 1 | 0 | 0 | 0 | 15 |

**26 ca đạt trọn:** AUTH-01, 02, 03, 05, 07, 17, 18; ACC-04, 06, 21; RBAC-03, 05; REG-08, 16, 18, 19; CON-03, 04, 21; MNT-18; BIL-05; JOB-01, 03, 04; UI-04; SEC-03.

"Một phần" nghĩa là đã có kiểm tra thật và đạt, nhưng còn kỳ vọng hoặc lớp kiểm (thường là giao diện) chưa làm. Trạng thái từng ca nằm trong `coverage-summary.json`.

## 4. Lỗi và vấn đề phát hiện

### DEF-04 (P2, chỉ ở API): tạo Staff thiếu đơn vị trả 404

- **Đính chính:** bản báo cáo trước ghi E2E-ACC-06 lỗi vì mới kiểm qua API, trong khi ACC-06 là ca giao diện. Trên trình duyệt, form báo "Chọn đơn vị" ngay tại ô và **không gửi request**, nên **ACC-06 đạt**. Câu trước đó nói ô "Đơn vị" không được đánh dấu bắt buộc cũng sai.
- **Còn lại:** gọi thẳng `POST /api/admin/users/save-or-update` với `role=STAFF`, không có `managementUnitId`, nhận HTTP 404 (không tạo tài khoản). Đúng ra là lỗi validation 400.
- **Nguyên nhân:** [AccountReferenceServiceImpl.java:42](../../DMS/backend/src/main/java/vn/edu/tlu/dms/account/service/impl/AccountReferenceServiceImpl.java) dùng chung `notFound()` cho cả `id == null`.

### DEF-05 (P1): phát hành hóa đơn không tạo thông báo

- **Ca:** E2E-BIL-09; ảnh hưởng BIL-10, NOT-05, XF-02 và AT-20.
- **Thực tế:** sau khi bộ API phát hành hóa đơn điện nước và phí phòng, CSDL có 6 hóa đơn (gồm cả bản tạo tay) và **0 thông báo hóa đơn**. Quyền xem hóa đơn đúng.
- **Mong đợi:** trưởng phòng hoặc sinh viên nhận thông báo (FR-BIL-04, FR-BIL-07 mức Must; FR-NOT-04).
- **Đối chiếu mã:** `NotificationSource.INVOICE_ISSUED` chỉ dùng để chọn đường dẫn; module `billing` không phát sự kiện.

### DEF-06 (P1): "Phòng của tôi" thiếu bạn cùng phòng và trưởng phòng

- **Ca:** E2E-ROOM-14 (kiểm qua API và xác nhận trên màn "Phòng của tôi", xem phụ lục).
- **Thực tế:** `/api/me/room/search-by-page` chỉ trả `id, roomCode, bedCode, buildingCode, assignmentKind, priceMain, priceSummer`.
- **Mong đợi:** có bạn cùng phòng và trưởng phòng (FR-ROOM-08, Must). `DMS/backend/README.md` đã ghi đây là phần chưa làm.

### OBS-01 (P2, cần quyết định): mật khẩu tạm cấu hình sai báo như Keycloak bị sập

- **Ca:** E2E-ACC-22.
- **Tái hiện:** chạy backend với `DMS_DEFAULT_PASSWORD` không đạt chính sách rồi tạo tài khoản.
- **Thực tế:** HTTP 503 `IDENTITY_UNAVAILABLE`. Dữ liệu nhất quán: không còn tài khoản mồ côi ở DMS hay Keycloak. Backend vẫn khởi động bình thường.
- **Đề xuất:** báo lỗi cấu hình riêng, hoặc kiểm giá trị ngay lúc khởi động. SRS chỉ ghi "phải đạt chính sách", chưa quy định cách báo. Ca được ghi `FAIL` vì chưa đạt yêu cầu "bị từ chối rõ" của kế hoạch. Chưa thử nhánh reset.

### OBS-02 (cần xác nhận): trang đổi mật khẩu lần đầu hiển thị tiếng Anh

Ảnh `screenshots/auth05-forced-change.png` hiện "Update password", trong khi ứng dụng dùng tiếng Việt. Ảnh chụp ở realm E2E, dựng từ realm mẫu, bằng trình duyệt tự động không đặt ngôn ngữ cho phiên này. Chưa kiểm trên realm demo nên chưa kết luận là lỗi.

### Tái kiểm lỗi ngày 24/11

| Lỗi | Đã kiểm lại | Kết quả | Còn lại để đóng testcase |
|---|---|---|---|
| DEF-01 lọc nhật ký trả 500 | Hai API danh mục, tải trang nhật ký | Hết lỗi | Đủ bộ lọc của ACC-18, Drawer 900 px của UI-11 |
| DEF-02 lưu được điện thoại `abc` | Form báo lỗi dưới trường, không gửi lưu; API gọi thẳng trả 400; số cũ giữ nguyên | Hết lỗi | Trạng thái đang lưu của ACC-02 |
| DEF-03 chuỗi bị ép thành số | `page:"1"`, `size:"2"`, `id:"123"` đều 400 `VALIDATION_FAILED` | Hết lỗi, SEC-03 đạt | Chưa lặp trên endpoint ghi của mọi module |

### Ca bị chặn và nghi vấn

- **BIL-13:** học kỳ hè của dữ liệu thử nằm ngoài ngày chạy nên không phát hành được phí hè. Cần dữ liệu "đang trong hè".
- **AUTH-11 (một nhánh):** chưa có token ký hợp lệ nhưng sai issuer/audience. Token bị sửa nội dung đều bị từ chối.
- **Thông báo khi hủy giữ chỗ:** không sinh nhầm thông báo "đã duyệt", và cũng không có thông báo nào cho việc hủy. FR-NOT-04 không liệt kê sự kiện này, nhưng REG-20 và XF-05 đang mong đợi có. Cần chốt kỳ vọng.
- **BIL-20 (điều chỉnh hóa đơn) và BIL-25 (tra cứu công nợ):** chưa chạy. Nhận định có thể còn thiếu chức năng mới dựa trên đọc mã.

## 5. Kịch bản nghiệm thu SRS

AT-02, AT-04 và AT-12 có mọi ca E2E tương ứng đã đạt. AT-03 được kiểm bằng test tích hợp ràng buộc CSDL, nằm trong lượt `verify` đã đạt. **29 AT còn lại chưa đủ bằng chứng E2E**, gồm AT-20 đang vướng DEF-05. AT-07 vẫn chưa thấy test chèn lỗi giữa transaction chuyển phòng.

## 6. Môi trường, cách chạy và giới hạn

- **Tách khỏi demo:** cụm PostgreSQL riêng cổng 55432, realm `dms-e2e` trên Keycloak cổng 8181, backend 8081, frontend 5174. Tiến trình demo (5432, 8180, 8080, 5173) vẫn chạy và không bị ghi dữ liệu. Tài khoản, dữ liệu đều là dữ liệu giả.
- **Build:** từ bản sao mã nguồn để không đè JAR mà backend demo đang dùng.
- **Bộ công cụ:** tái sử dụng script ngày 24/11, còn trên máy tại `DMS/backend/data/e2e-*` (Git bỏ qua). Bản đã chỉnh cổng và script ca bổ sung nằm ở `DMS/backend/data/e2e2-*`. **Các script này chưa nằm trong repo.**
- **Bốn kỳ vọng sai của script cũ đã chỉnh** (đều đã được phân loại ở lượt 24/11): `role` là trường hợp lệ của bộ lọc chung; không kiểm hủy đơn trên trạng thái được phép hủy giữ chỗ (kiểm ràng buộc này bằng ca phòng vệ riêng, có chỉnh trạng thái trực tiếp trong CSDL E2E rồi khôi phục); Staff bị 403 khi sửa nội dung đơn là đúng, nên kiểm phạm vi bằng `approve`; đợt hè không có chỉ tiêu.
- **API không thay giao diện:** phần lớn kiểm tra nghiệp vụ đi qua API, vì vậy nhiều ca chỉ được tính "một phần".
- **Tác vụ định kỳ** chạy mỗi 10 giây; dữ liệu quá hạn được tạo bằng cách lùi mốc thời gian trong CSDL E2E.
- **Chưa làm:** đăng nhập Google/Microsoft, các luồng xuyên suốt bằng giao diện (XF), quét truy cập axe, tải 100 người dùng và 1.500 hóa đơn, chạy xanh 3 lần liên tiếp, CI E2E.
- UI-15 mới kiểm hộp thoại **sửa** phòng và loại phòng bằng tài khoản Staff.
- Bằng chứng gồm toàn bộ ảnh đã chụp, đều đã soát bằng mắt: chỉ có dữ liệu thử, không thấy mật khẩu. Vài ảnh hộp thoại hồ sơ bị mờ do chụp lúc đang mở; ảnh toàn trang ở 360 px có thanh điều hướng dưới nằm giữa ảnh do cách chụp. Ảnh nhóm 8.1 và ảnh ACC-06 được chụp bổ sung sau lượt chạy chính, trên cùng database E2E. Không đưa trace, video, log thô của backend và HTTP.

## 7. Việc tiếp theo đề xuất

Kế hoạch và hướng sửa chi tiết: [Ke-hoach-sua-loi-2026-11-30.md](Ke-hoach-sua-loi-2026-11-30.md).

1. Quyết định DEF-05, DEF-06 (làm trước hay hoãn), DEF-04 và OBS-01.
2. Kiểm AUTH-20..24 bằng nhà cung cấp giả; người phụ trách chạy tay AUTH-25 trước khi merge nhánh.
3. Đưa bộ test API và giao diện vào repo (bỏ phần chứa thông tin đăng nhập, bỏ đường dẫn cố định) để không chỉ tồn tại trên một máy.
4. Tiếp tục các đợt 2–6 trong kế hoạch, ưu tiên phần giao diện của 80 ca P0 đang "một phần".

## 8. Phụ lục ảnh minh chứng

### 8.1. Ca lỗi và vấn đề

**DEF-05: sinh viên đã có 2 hóa đơn** (`def05-student-has-invoices.png`)

![DEF-05: sinh viên đã có 2 hóa đơn](e2e-artifacts-20261130/screenshots/def05-student-has-invoices.png)

**DEF-05: hộp thư 7 thông báo, không có thông báo hóa đơn** (`def05-student-inbox-without-invoice-notice.png`)

![DEF-05: hộp thư 7 thông báo, không có thông báo hóa đơn](e2e-artifacts-20261130/screenshots/def05-student-inbox-without-invoice-notice.png)

**DEF-06: Phòng của tôi không có bạn cùng phòng và trưởng phòng** (`def06-student-my-room.png`)

![DEF-06: Phòng của tôi không có bạn cùng phòng và trưởng phòng](e2e-artifacts-20261130/screenshots/def06-student-my-room.png)

**OBS-01: mật khẩu tạm cấu hình sai, giao diện báo máy chủ tài khoản chưa sẵn sàng** (`obs01-create-with-invalid-temp-password.png`)

![OBS-01: mật khẩu tạm cấu hình sai, giao diện báo máy chủ tài khoản chưa sẵn sàng](e2e-artifacts-20261130/screenshots/obs01-create-with-invalid-temp-password.png)

### 8.2. Đăng nhập và tài khoản

**AUTH-02: sai mật khẩu** (`e2e-auth-02-retest.png`)

![AUTH-02: sai mật khẩu](e2e-artifacts-20261130/screenshots/e2e-auth-02-retest.png)

**AUTH-03: tài khoản không tồn tại** (`e2e-auth-03-retest.png`)

![AUTH-03: tài khoản không tồn tại](e2e-artifacts-20261130/screenshots/e2e-auth-03-retest.png)

**AUTH-05: buộc đổi mật khẩu tạm (OBS-02: trang tiếng Anh)** (`auth05-forced-change.png`)

![AUTH-05: buộc đổi mật khẩu tạm (OBS-02: trang tiếng Anh)](e2e-artifacts-20261130/screenshots/auth05-forced-change.png)

**AUTH-18: trang Quên mật khẩu** (`forgot-password.png`)

![AUTH-18: trang Quên mật khẩu](e2e-artifacts-20261130/screenshots/forgot-password.png)

**ACC-06 đạt: form báo lỗi tại ô Đơn vị** (`def04-staff-without-unit.png`)

![ACC-06 đạt: form báo lỗi tại ô Đơn vị](e2e-artifacts-20261130/screenshots/def04-staff-without-unit.png)

**ACC-02 tái kiểm: điện thoại sai bị báo lỗi tại trường** (`acc02-invalid-phone.png`)

![ACC-02 tái kiểm: điện thoại sai bị báo lỗi tại trường](e2e-artifacts-20261130/screenshots/acc02-invalid-phone.png)

**ACC-18 tái kiểm: trang nhật ký tải được** (`acc18-audit-filter.png`)

![ACC-18 tái kiểm: trang nhật ký tải được](e2e-artifacts-20261130/screenshots/acc18-audit-filter.png)

### 8.3. Bố cục hộp thoại sửa (UI-15), tên ghi kèm bề rộng px

**UI-15: room types 1440** (`ui15-staff-room-types-1440.png`)

![UI-15: room types 1440](e2e-artifacts-20261130/screenshots/ui15-staff-room-types-1440.png)

**UI-15: room types (360 px)** (`ui15-staff-room-types-360.png`)

![UI-15: room types (360 px)](e2e-artifacts-20261130/screenshots/ui15-staff-room-types-360.png)

**UI-15: room types 768** (`ui15-staff-room-types-768.png`)

![UI-15: room types 768](e2e-artifacts-20261130/screenshots/ui15-staff-room-types-768.png)

**UI-15: rooms 1440** (`ui15-staff-rooms-1440.png`)

![UI-15: rooms 1440](e2e-artifacts-20261130/screenshots/ui15-staff-rooms-1440.png)

**UI-15: rooms (360 px)** (`ui15-staff-rooms-360.png`)

![UI-15: rooms (360 px)](e2e-artifacts-20261130/screenshots/ui15-staff-rooms-360.png)

**UI-15: rooms 768** (`ui15-staff-rooms-768.png`)

![UI-15: rooms 768](e2e-artifacts-20261130/screenshots/ui15-staff-rooms-768.png)

### 8.4. Cổng Admin

**Admin: audit logs** (`admin-audit-logs-desktop.png`)

![Admin: audit logs](e2e-artifacts-20261130/screenshots/admin-audit-logs-desktop.png)

**Admin: configs** (`admin-configs-desktop.png`)

![Admin: configs](e2e-artifacts-20261130/screenshots/admin-configs-desktop.png)

**Admin: home** (`admin-home.png`)

![Admin: home](e2e-artifacts-20261130/screenshots/admin-home.png)

**Admin: profile** (`admin-profile.png`)

![Admin: profile](e2e-artifacts-20261130/screenshots/admin-profile.png)

**Admin: role permissions** (`admin-role-permissions-desktop.png`)

![Admin: role permissions](e2e-artifacts-20261130/screenshots/admin-role-permissions-desktop.png)

**Admin: users** (`admin-users-desktop.png`)

![Admin: users](e2e-artifacts-20261130/screenshots/admin-users-desktop.png)

### 8.5. Cổng Staff (gồm UI-01 lưu nguyên trạng)

**Staff: applications** (`staff-applications-desktop.png`)

![Staff: applications](e2e-artifacts-20261130/screenshots/staff-applications-desktop.png)

**Staff: contracts** (`staff-contracts-desktop.png`)

![Staff: contracts](e2e-artifacts-20261130/screenshots/staff-contracts-desktop.png)

**Staff: dashboard** (`staff-dashboard-desktop.png`)

![Staff: dashboard](e2e-artifacts-20261130/screenshots/staff-dashboard-desktop.png)

**Staff: home** (`staff-home.png`)

![Staff: home](e2e-artifacts-20261130/screenshots/staff-home.png)

**Staff: invoices** (`staff-invoices-desktop.png`)

![Staff: invoices](e2e-artifacts-20261130/screenshots/staff-invoices-desktop.png)

**Staff: maintenance** (`staff-maintenance-desktop.png`)

![Staff: maintenance](e2e-artifacts-20261130/screenshots/staff-maintenance-desktop.png)

**Staff: profile** (`staff-profile.png`)

![Staff: profile](e2e-artifacts-20261130/screenshots/staff-profile.png)

**Staff: room types save unchanged** (`staff-room-types-save-unchanged.png`)

![Staff: room types save unchanged](e2e-artifacts-20261130/screenshots/staff-room-types-save-unchanged.png)

**Staff: rooms** (`staff-rooms-desktop.png`)

![Staff: rooms](e2e-artifacts-20261130/screenshots/staff-rooms-desktop.png)

**Staff: rooms save unchanged** (`staff-rooms-save-unchanged.png`)

![Staff: rooms save unchanged](e2e-artifacts-20261130/screenshots/staff-rooms-save-unchanged.png)

**Staff: semesters save unchanged** (`staff-semesters-save-unchanged.png`)

![Staff: semesters save unchanged](e2e-artifacts-20261130/screenshots/staff-semesters-save-unchanged.png)

### 8.6. Cổng Sinh viên

**Sinh viên: 360 (360 px)** (`student-360.png`)

![Sinh viên: 360 (360 px)](e2e-artifacts-20261130/screenshots/student-360.png)

**Sinh viên: applications (360 px)** (`student-applications-360.png`)

![Sinh viên: applications (360 px)](e2e-artifacts-20261130/screenshots/student-applications-360.png)

**Sinh viên: contracts (360 px)** (`student-contracts-360.png`)

![Sinh viên: contracts (360 px)](e2e-artifacts-20261130/screenshots/student-contracts-360.png)

**Sinh viên: home** (`student-home.png`)

![Sinh viên: home](e2e-artifacts-20261130/screenshots/student-home.png)

**Sinh viên: invoices (360 px)** (`student-invoices-360.png`)

![Sinh viên: invoices (360 px)](e2e-artifacts-20261130/screenshots/student-invoices-360.png)

**Sinh viên: maintenance (360 px)** (`student-maintenance-360.png`)

![Sinh viên: maintenance (360 px)](e2e-artifacts-20261130/screenshots/student-maintenance-360.png)

**Sinh viên: notifications (360 px)** (`student-notifications-360.png`)

![Sinh viên: notifications (360 px)](e2e-artifacts-20261130/screenshots/student-notifications-360.png)

**Sinh viên: profile invalid phone** (`student-profile-invalid-phone.png`)

![Sinh viên: profile invalid phone](e2e-artifacts-20261130/screenshots/student-profile-invalid-phone.png)

**Sinh viên: profile reloaded** (`student-profile-reloaded.png`)

![Sinh viên: profile reloaded](e2e-artifacts-20261130/screenshots/student-profile-reloaded.png)

**Sinh viên: profile** (`student-profile.png`)

![Sinh viên: profile](e2e-artifacts-20261130/screenshots/student-profile.png)

### 8.7. Cổng Kỹ thuật viên

**Kỹ thuật viên: home** (`technician-home.png`)

![Kỹ thuật viên: home](e2e-artifacts-20261130/screenshots/technician-home.png)

**Kỹ thuật viên: profile (360 px)** (`technician-profile-360.png`)

![Kỹ thuật viên: profile (360 px)](e2e-artifacts-20261130/screenshots/technician-profile-360.png)

**Kỹ thuật viên: profile** (`technician-profile.png`)

![Kỹ thuật viên: profile](e2e-artifacts-20261130/screenshots/technician-profile.png)

**Kỹ thuật viên: tasks (360 px)** (`technician-tasks-360.png`)

![Kỹ thuật viên: tasks (360 px)](e2e-artifacts-20261130/screenshots/technician-tasks-360.png)
