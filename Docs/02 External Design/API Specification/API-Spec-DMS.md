# Đặc tả API — DMS

> **Phiên bản 0.33**, 02/12/2026, Nhóm 3 — Chuyên đề CNTT, 65CNTT
> Căn cứ: `SRS-DMS.md` v0.15 (mục 3, 6.2, 10), `SAD-DMS.md` v1.5, `DB-Design-DMS.md` v0.13, `DMS-UI-UX-Design.md` (mục 27.2)
> Trạng thái: **đã chốt Q-API-01..07** (mục 9) theo thẩm định của nhóm

### Lịch sử thay đổi

| Phiên bản | Ngày | Nội dung |
|---|---|---|
| 0.33 | 02/12/2026 | FR-BIL-11, FR-BIL-12 (SRS giữ 0.20): phát hành `POST /api/invoices/{id}/adjustments` (dòng điều chỉnh cho hóa đơn phát hành chưa thanh toán; hành động `add-adjustment` và danh sách `adjustableInvoices` trong chi tiết); phát hành `POST /api/debts/students/search-by-page`, `POST /api/debts/rooms/search-by-page` và xuất `.xlsx` bằng `POST /api/debts/export?kind=` (bộ lọc nằm trong body như các màn danh sách, thay cho `GET` vì `SearchRequest` chỉ nhận JSON); bộ lọc trạng thái hợp đồng dùng trường `status`. Mã lỗi `ADJUSTMENT_INVALID` được ánh xạ từ ràng buộc `invoice_total_amount_check`. `/api/me/debts` vẫn chưa phát hành. |
| 0.32 | 30/11/2026 | SRS 0.20, không thêm endpoint hay mã lỗi: `/api/me/room/search-by-page` trả thêm `leaderName`, `roommateNames`; phản hồi tài khoản thêm `managementUnitName`, phản hồi đơn đăng ký thêm `preferredUnitName`; phát hành hóa đơn tạo thông báo `INVOICE_ISSUED`; tạo Staff/KTV thiếu đơn vị trả 400 `VALIDATION_FAILED` ở `managementUnitId`; `DMS_DEFAULT_PASSWORD` sai chính sách làm backend dừng lúc khởi động |
| 0.31 | 30/11/2026 | SRS 0.19: không đổi endpoint hay schema; mật khẩu tạm lấy từ cấu hình `DMS_DEFAULT_PASSWORD` (phải đạt chính sách mật khẩu), để trống thì sinh ngẫu nhiên. Reset xóa thông tin mật khẩu cũ tại Keycloak trước khi đặt mật khẩu tạm |
| 0.30 | 30/11/2026 | FR-ACC-11 (SRS 0.18): đăng nhập Google/Microsoft xử lý hoàn toàn tại Keycloak, không thêm endpoint DMS; hai endpoint reset mật khẩu gỡ thêm mọi liên kết tài khoản ngoài. |
| 0.29 | 22/11/2026 | Màn hợp đồng nhập một lần: thêm `POST /api/applications/{id}/assign-contract` gộp phân giường, chốt ngày hợp đồng, đơn giá phòng riêng, mức cọc riêng và kích hoạt trong một transaction (mục 4.4). Danh sách và chi tiết hợp đồng trả thêm khối `summary` (chỗ ở, loại phòng, đơn giá, cọc). |
| 0.28 | 19/11/2026 | Flyway V18: mở rộng body/response danh mục (trường, khoa, khóa, quê quán, năm học, tiện nghi, hạng mục sửa chữa), học kỳ, diện ưu tiên và vị trí kho; thêm mã lỗi `ACADEMIC_YEAR_OVERLAP`. |
| 0.27 | 19/11/2026 | Flyway V16: mở rộng body/response đơn vị, tòa, tầng, loại phòng, phòng, giường theo trường nghiệp vụ đầy đủ; thêm mã lỗi `FLOOR_IN_USE`, `FLOOR_OUT_OF_RANGE`, `USER_UNIT_MISMATCH`. |
| 0.26 | 04/11/2026 | Hợp nhất bộ lọc danh mục, hợp đồng, hộp thư, kho và các màn nghiệp vụ với các thay đổi đăng ký và tài chính từ develop. |
| 0.25 | 04/11/2026 | Bổ sung lọc theo cột cho đơn vị, tòa, tầng, vị trí kho, loại phòng, học kỳ và đợt đăng ký. |
| 0.24 | 04/11/2026 | Bổ sung lọc sinh viên và khoảng ngày bắt đầu/kết thúc hợp đồng. |
| 0.23 | 04/11/2026 | Sửa theo review module đăng ký KTX (SRS 0.16): `POST /api/applications/{id}/assign` trả `409 BED_UNIT_MISMATCH` khi giường không thuộc đơn vị nguyện vọng (kể cả ADMIN); danh sách đơn của Staff mặc định `priorityScore,desc` rồi `submittedAt,asc`; sinh viên nhận `weight: null` ở diện ưu tiên; thông báo `APPLICATION_REJECTED` mới, duyệt/từ chối/giữ chỗ đều báo sinh viên; KTV đọc được đợt đăng ký của đơn vị mình, tạo/sửa/xóa đợt ghi audit; lựa chọn hè chỉ tạo/sửa khi đợt hè đang mở (`409 PERIOD_NOT_OPEN`), sửa bản REJECTED là gửi lại về PENDING, `DELETE` chuyển CANCELLED thay vì xóa cứng và tạo lại cùng học kỳ mở lại bản ghi đó; `q` của danh sách hè khớp họ tên, tài khoản, mã sinh viên, mã hợp đồng. Bổ sung lọc khoảng thời gian tạo cho hộp thư thông báo. |
| 0.22 | 04/11/2026 | Sửa theo review Điện nước/Hóa đơn/Tiền cọc: phạm vi hóa đơn phí phòng của Staff chỉ tính đơn nguyện vọng APPROVED/ASSIGNED trong đợt của học kỳ; `issue-utility` phát hành cho mọi phòng có người ở trong tháng (kể cả đã trả phòng sau đó), không còn lọc phòng ACTIVE/đang ở; trừ cọc chỉ cho hợp đồng ACTIVE, nếu không `409 CONTRACT_NOT_ACTIVE`; hoàn cọc trực tiếp bắt buộc có `move_out_record` và `amount` đúng `refund_amount` đã chốt, nếu không `409 INVALID_STATE_TRANSITION`; đơn giá mới không được có `effectiveFrom` trước hôm nay (`400 VALIDATION_FAILED`, trường `effectiveFrom`); sửa chỉ số gửi `replacementReason: ""` xóa cả nhóm thay đồng hồ; bỏ endpoint `POST /api/contracts/{id}/initial-deposit` (thu cọc ban đầu chỉ qua `POST /api/contracts/{id}/activate`); item của `deposit-balances/search-by-page` trả `allowedActions: []`, hành động chỉ tính ở `GET /api/contracts/{id}/deposit-balance`; nút xác nhận thanh toán chỉ dựa trên `allowedActions` của chi tiết hóa đơn. Bổ sung lọc chính xác số giường và giá của loại phòng. |
| 0.21 | 04/11/2026 | Danh mục dùng chung, lookup form/bộ lọc, tham chiếu hồ sơ bằng ID, tiện nghi nhiều lựa chọn, tầng theo tòa và vị trí kho; giữ mã tự nhiên của năm học/hạng mục sửa chữa. |
| 0.20 | 31/10/2026 | DMS-PREF-01: thêm `GET /api/me/preferences` và `POST /api/me/preferences/save-or-update` lưu sở thích giao diện theo tài khoản (theme mode, accent preset, mật độ bảng); chủ sở hữu lấy từ `CurrentUser`, chưa có dòng trả mặc định không ghi CSDL, version lệch trả 409 `CONCURRENT_UPDATE`. |
| 0.19 | 31/10/2026 | Đồng bộ SRS v0.14 / DEC-BIL-01: không tạo chỉ số điện nước cho kỳ mới khi đã có lịch sử nhưng thiếu kỳ liền trước; kỳ đầu vẫn nhập chỉ số đầu. |
| 0.18 | 30/10/2026 | TV1: sửa đọc file import đúng cấu trúc có khoảng trắng Unicode/chữ tiếng Việt tổ hợp, mã SV kiểu số dài và dòng trống đã định dạng; giới hạn 5.000 dòng có dữ liệu, không làm tròn/đoán lại mã. Giữ nguyên endpoint, JSON và transaction |
| 0.17 | 25/10/2026 | Sửa theo review PR #13: đồng bộ contract phát hành/Dashboard/sổ cọc; quyền ghi theo đơn vị; cấu hình hạn đóng; khóa chống phát hành trùng; thống nhất mã lỗi cọc và tra cứu PENDING. Công nợ sinh viên/phòng hiện chỉ là Service nội bộ, chưa mở REST endpoint. |
| 0.16 | 22/10/2026 | TV5: hoàn thiện API sổ cọc (thu cọc, trừ cọc, bù cọc, hoàn cọc), tra cứu công nợ sinh viên và phòng, phát hành hóa đơn tự động (tiền phòng & điện nước), xác nhận thanh toán và tổng hợp KPI Staff Dashboard |
| 0.15 | 21/10/2026 | TV1: import sinh viên hai bước đã triển khai, bổ sung createdAccounts trả mật khẩu một lần và no-store; đọc chi tiết audit trước/sau, hiển thị SYSTEM; lỗi bảo mật có requestId. Staff không được đổi mã SV/họ tên/giới tính |
| 0.1 | 10/10/2026 | Bản đầu tiên: quy ước chung, danh mục endpoint theo 7 module, schema cho các nghiệp vụ chính, danh mục `errorCode`, `allowedActions`, định dạng file import |
| 0.2 | 10/10/2026 | Theo thẩm định: Staff tạo ticket của phòng (`roomId`); xem trước trả phòng cảnh báo ticket chưa kết luận chi phí; xem trước điện nước trả phòng thiếu trưởng phòng và thiếu chỉ số; một thông báo `ROOM` cho mỗi hóa đơn điện nước; tổng hóa đơn không âm sau điều chỉnh; quy ước tên hành động không đổi trạng thái; `link` của thông báo do backend suy ra; chốt Q-API-01..07; trừ cọc chia cho người Staff chọn (`chargedStudentIds`, endpoint `chargeable-students`) |
| 0.3 | 13/10/2026 | Bổ sung GET chi tiết/DELETE danh mục và DELETE phòng/giường chưa có lịch sử cho khung CRUD; ghi rõ giới hạn triển khai và dẫn README backend |
| 0.4 | 13/10/2026 | Chốt phạm vi khung CRUD BE + React; bổ sung hồ sơ sinh viên, hợp đồng/hóa đơn chờ, yêu cầu/lựa chọn chờ, chỉ số, sửa/xóa thông báo và các ngoại lệ chỉ đọc |
| 0.5 | 13/10/2026 | Đồng bộ login/logout Spring Security, CSRF và thu hồi phiên; đổi/reset mật khẩu yêu cầu đăng nhập lại, reset Staff theo BR-07, giới hạn BCrypt và bỏ demo/mock |
| 0.6 | 14/10/2026 | Keycloak OIDC/PKCE, Bearer JWT, /me và logout thu hồi version; tạo/reset/khóa tài khoản qua Admin REST |
| 0.7 | 14/10/2026 | ADMIN toàn quyền nghiệp vụ; permissions trong /me, quyền CRUD theo role, PATCH role tài khoản và tạo đơn hộ sinh viên |
| 0.8 | 15/10/2026 | Hoàn thiện luồng chung: hồ sơ bốn cổng, lọc tài khoản managementUnitId/locked, lọc audit actorId/action/entityType/from/to và kiểm tra khoảng thời gian; giữ phạm vi khung CRUD |
| 0.9 | 15/10/2026 | GET/PUT ma trận quyền theo role; catalog có 105 quyền, kiểm giới hạn vai trò/quyền hồ sơ/READ, version và audit |
| 0.10 | 15/10/2026 | Theo code review: bổ sung mã `RESOURCE_IN_USE`, `DUPLICATE_VALUE`, `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE`, `STUDENT_HAS_ACTIVE_CONTRACT`, `STUDENT_CODE_EXISTS`, `BED_CODE_EXISTS`, `LEADER_ALREADY_ASSIGNED`, `APPLICATION_HAS_CONTRACT`; ràng buộc CSDL ngoài danh sách ánh xạ theo SQLState thay vì luôn là `CONCURRENT_UPDATE`; hủy đơn APPROVED đã có hợp đồng bị chặn; PATCH sinh viên giữ trường không gửi |
| 0.11 | 15/10/2026 | Đồng bộ toàn diện theo SRS v0.11, SAD v1.4 và DB-Design v0.7: cập nhật bảng endpoint mục 3.3 và bảng `allowedActions` mục 6 ghi rõ điều kiện `cancel` của đơn APPROVED (khi chưa sinh hợp đồng PENDING/ACTIVE, có hợp đồng trả 409 `APPLICATION_HAS_CONTRACT`); ghi chú chặn đổi `bedCount` của loại phòng đang gán cho phòng tồn tại tại PATCH `/api/room-types/{id}` (409 `RESOURCE_IN_USE`); làm rõ phạm vi hóa đơn của Staff theo học kỳ và ràng buộc xác nhận thanh toán qua `isInStaffUnit` (404 khi ngoài scope). |
| 0.12 | 15/10/2026 | Thống nhất POST search-by-page và save-or-update theo V5; body tìm kiếm có kiểu, phân trang từ 0, ID trong body ghi phẳng, HTTP 200 cho tạo/sửa; giữ phân quyền theo nhánh, dữ liệu cá nhân, multipart, chi tiết/xóa/hành động và ma trận quyền chuyên biệt |
| 0.13 | 15/10/2026 | Chiếm/trả giường & chuyển phòng (dev/nguyennp): Bổ sung API duyệt/từ chối/hủy chuyển phòng (mục 3.4, 4.7, quyền `ROOM_TRANSFER_APPROVE`/`ROOM_TRANSFER_DELETE`, response `TransferDetail`); API giường trống `GET /api/beds/available` phục vụ split view (mục 4.4); thông tin trưởng phòng, cảnh báo `missingLeader` và lịch sử trưởng phòng (mục 3.2); cập nhật catalogue quyền lên 106 mã (STAFF 73 quyền), `allowedActions` và mã lỗi (mục 5, 6). |
| 0.14 | 15/10/2026 | Theo code review: khóa ngoại (SQLState 23503) phân biệt theo phương thức — `DELETE` trả 409 `RESOURCE_IN_USE`, ghi tham chiếu không tồn tại trả 400 `VALIDATION_FAILED`; ticket của người khác khi sửa/hủy trả 404, ticket không còn `OPEN` trả 409 `INVALID_STATE_TRANSITION`; đổi loại phòng chuyển giường dư đã có lịch sử sang `RETIRED` thay vì báo `BED_OCCUPIED`; bổ sung mã `IDENTITY_ALREADY_LINKED`, `BOOTSTRAP_USERNAME_IN_USE` |
| 0.15 | 27/10/2026 | Hoàn thiện phần TV3/TV4: `GET /api/contracts/{id}` trả đủ các thành phần mục 4.5 (`student`, `deposit`, `activatedBy`, `assignments`, `pendingRequests`, `openStorageRecordId`, `moveOut`) và thêm `create-transfer-request`, `deposit-topup` vào `allowedActions` theo mục 6; thống nhất một mã hành động bù cọc `deposit-topup` (trước đây mục 6 ghi `top-up`) khớp `BusinessAction.DEPOSIT_TOPUP` và endpoint `POST /api/contracts/{id}/deposit-topup` đã phát hành ở PR #13; `GET /api/summer-choices/{id}` bỏ `SELECT *`, trả tường minh `contractCode`, `contractStatus`, `contractStartDate`, `contractEndDate`, `studentCode`, `studentName`, `semesterName`, `decisionReason` (bảng `summer_choice` không có cột lý do/ngày gửi nên `createdAt` là ngày gửi, trạng thái chỉ `PENDING/APPROVED/REJECTED`); `hold` của đơn trả thêm object `bed` lồng ngoài các trường phẳng. |
| 0.16 | 27/10/2026 | Rà đồng bộ tài liệu ↔ mã (audit toàn project): `POST /api/contracts/{id}/deposit-topup` chặn hai trường hợp bằng mã đã có ở mục 5.7 — `409 NO_TOPUP_REQUIRED` khi `topupNeeded = 0` và `409 TOPUP_EXCEEDS_REQUIRED` khi `amount > topupNeeded`; bỏ endpoint `POST /api/deposits/overdue-top-ups/search-by-page` (không tồn tại trong mã) và thay bằng `POST /api/deposit-balances/search-by-page` với `sort=topupOverdue,desc` cộng job `deposit.topup_due_days`; sửa `POST /api/deposits/search-by-page` → `POST /api/deposit-balances/search-by-page` và `POST /api/me/deposits/search-by-page` → `POST /api/me/deposit-balances/search-by-page` theo đúng Controller; thêm cột "chưa phát hành" cho `/api/utility-readings/{id}/meter-replacement`, `/api/invoices/room-fee/preview`, `/api/invoices/utility/preview`, `/api/invoices/{id}/adjustments` (kèm hành động `add-adjustment`) và nhóm `/api/debts/*`, `/api/me/debts`; bổ sung vào mục 5 các mã backend đang thực sự phát hành `ADMIN_PERMISSIONS_IMMUTABLE`, `PERMISSION_MATRIX_STALE`, `PERMISSION_MATRIX_UNAVAILABLE`, `APPLICATION_NOT_APPROVED`, `NO_HOLD_ASSIGNMENT`; ghi rõ nhóm `INVALID_CREDENTIALS`, `PASSWORD_POLICY`, `CSRF_TOKEN_INVALID` chỉ thuộc luồng session cũ; sửa hành động phiếu gửi đồ ở mục 6 từ `return` thành `return-storage` khớp `BusinessAction.RETURN_STORAGE` và thêm dòng `EXPIRED/TERMINATED → deposit-refund`; `/api/technicians/search-by-page` đòi thêm vai trò STAFF/ADMIN ở tầng service vì sinh viên cũng giữ `MAINTENANCE_UPDATE`. |
| 0.17 | 27/10/2026 | Kiểm thử E2E TV3 trên PostgreSQL + Keycloak local và sửa lỗ hổng phân quyền còn lại: `priorities[].note` trong `GET /api/applications/{id}` (mục 4.3) lấy từ cột `application_priority.note` do Flyway V7 thêm vào — trước đây ghi chú xác nhận chỉ vào `audit_log` nên bảng "Diện ưu tiên" trên màn chi tiết luôn trống; `POST /api/transfer-requests/{id}/approve` và `/reject` bổ sung khóa vai trò STAFF ở tầng service (ADMIN vẫn đi qua) vì ma trận quyền là jsonb chỉnh được, giống các endpoint duyệt khác; `GET /api/beds/available` bắt buộc người gọi là STUDENT chỉ dò giường cho đơn/yêu cầu/hợp đồng của chính mình (404 khi không thuộc về). Frontend: cổng Admin dùng lại màn Staff nên vai trò điều hướng suy từ tiền tố đường dẫn (`usePortalRole`), sửa breadcrumb và nút "Quay lại danh sách" trỏ về `/staff/*`; bỏ `rowKey` dùng tham số `index` và các prop antd v6 đã deprecated (`maskClosable` → `mask.closable`, `Alert.message` → `title`). |

---

### Hợp đồng danh mục dùng chung (04/11/2026)

Các thay đổi dưới đây thay thế trường chuỗi tương ứng trong mô tả phiên bản trước; không bổ sung đường ghi legacy.

| Nguồn | Endpoint/kiểu dữ liệu |
|---|---|
| Danh mục | `/api/catalogs/{kind}` với kind `schools`, `faculties`, `cohorts`, `hometowns`, `academic-years`, `amenities`, `maintenance-categories`. POST `/search-by-page` nhận `{page,size,q,sort,active,schoolId,parentId,code,name}`, POST `/save-or-update` nhận `{id,code,name,active,schoolId,parentId}` cùng nhóm trường riêng theo kind, GET/DELETE `/{id}`. Chỉ khoa nhận `schoolId`, chỉ địa giới nhận `parentId`. Trường riêng (V18): `schools` `{shortName, moetCode, address, homeSchool}` (tối đa một trường chủ quản → 409 `DUPLICATE_VALUE`); `faculties` `{shortName, phone, email}`; `cohorts` `{enrollmentYear (bắt buộc khi tạo, 2000–2100), expectedGraduationYear (> năm nhập học)}`; `hometowns` `{adminLevel (PROVINCE\|COMMUNE, mặc định suy từ cấp cha), gsoCode, priorityArea (KV1\|KV2NT\|KV2\|KV3), hardshipArea}` — tỉnh không có cấp cha, xã phải có cấp cha là tỉnh; `academic-years` `{startDate, endDate}` (bắt buộc khi tạo, năm bắt đầu bằng năm đầu của mã, chồng lấn năm khác → 409 `ACADEMIC_YEAR_OVERLAP`); `amenities` `{appliesTo (ROOM\|BUILDING\|BOTH, mặc định ROOM), icon, description}`; `maintenance-categories` `{defaultSeverity (LOW\|MEDIUM\|HIGH), slaHours (1–720), skill (ELECTRIC\|PLUMBING\|CARPENTRY\|HVAC\|NETWORK\|GENERAL), description}`. Mọi kind nhận `note`. Gửi trường của kind khác → 400 `VALIDATION_FAILED`. Null giữ giá trị cũ, chuỗi rỗng xóa trường văn bản tùy chọn; response trả cùng tên trường. |
| Tầng | `/api/floors` có cùng bốn thao tác; tìm kiếm nhận `buildingId/floor/name/active`, lưu `{id,buildingId,floor,name,active}`. `floor` là số nguyên từ 0; không đổi tòa hoặc số tầng khi sửa. |
| Vị trí kho | `/api/storage-locations` có cùng bốn thao tác; tìm kiếm nhận `managementUnitId/code/name/active`, lưu `{id,managementUnitId,code,name,active,buildingId,place,capacity,keeperUserId,note}`. Tòa và cán bộ phụ trách phải thuộc cùng đơn vị (400 `VALIDATION_FAILED` / `USER_UNIT_MISMATCH`), `capacity` > 0. Response thêm `managementUnitName`, `buildingName`, `keeperUserName` và `heldPackages` (tổng số kiện chưa trả, tính khi đọc). Không đổi đơn vị/mã khi sửa. Đọc tổng hợp không mở quyền ghi ngoài đơn vị. |
| Quyền | Đọc danh mục cần `CATALOG_READ`; lưu kiểm riêng `CATALOG_CREATE` hoặc `CATALOG_UPDATE`, xóa cần `CATALOG_DELETE`. ADMIN có toàn quyền; STAFF mặc định chỉ đọc, quyền ghi cần cấp qua ma trận và vẫn giữ phạm vi tòa/kho. |
| Hồ sơ | Lưu và lọc sinh viên dùng `schoolId/facultyId/cohortId/hometownId` kiểu Long, không ghi `faculty/cohort/hometown` dạng chuỗi. Response vẫn có các nhãn suy từ danh mục và `schoolName`. Hồ sơ cá nhân chỉ nhận `phone/hometownId/emergencyContact`; backend ép chủ sở hữu. |
| Nghiệp vụ | `room.floor` giữ số theo tòa; `semester.academicYear` giữ mã năm học; ticket `category` giữ mã hạng mục; `roomType.amenityIds` là mảng Long, `amenities` response là nhãn tổng hợp; tạo phiếu gửi đồ dùng `locationId` thay `location`, response trả cả ID và tên vị trí. |
| Bộ lọc nhật ký | POST `/api/admin/audit-logs/actions/search-by-page` và `/api/admin/audit-logs/entity-types/search-by-page` trả `PageResponse<{code,name}>` từ mã đã ghi, cần `AUDIT_READ`; đây là lookup chỉ đọc, không phải CRUD mã nghiệp vụ. |

Các bộ lọc bổ sung: đơn vị `code` (chính xác), `name`; tòa `managementUnitId`, `code`, `name`, `depositAmount` (số nguyên không âm, chính xác); tầng `buildingId`, `floor` (chính xác), `name`, `active`; kho `managementUnitId`, `code`, `name`, `active`; loại phòng `name` và các bộ lọc hiện có; học kỳ `name`, `type`, `academicYear`, `startDateFrom/To`, `endDateFrom/To`; đợt đăng ký `name`, `semesterId`, `kind`, `open`, `openAtFrom/To`, `closeAtFrom/To` (cả lookup đợt mở). Tên và mã lọc dạng chứa, không phân biệt hoa thường, trừ mã đơn vị chính xác. Khoảng ngày ISO và thời điểm ISO có múi giờ lấy cả hai đầu, từ không được sau đến. Các bộ lọc kết hợp AND với `q` và phạm vi người dùng trước phân trang/đếm; null hoặc chuỗi rỗng được bỏ qua.

Không gửi/null khi sửa giữ tham chiếu cũ; mảng `amenityIds: []` xóa các liên kết tiện nghi. Mục ngừng dùng được giữ khi không đổi và vẫn tra cứu lịch sử, nhưng không được gán mới; tham chiếu sai loại hoặc sai quan hệ trường/khoa/tòa/tầng/đơn vị/kho trả `400 VALIDATION_FAILED`. Xóa mục đang dùng trả `409 RESOURCE_IN_USE`, ID sửa không tồn tại trả 404. Import sinh viên khớp chính xác mã/tên khoa và khóa đang hoạt động, không tự tạo danh mục; file CRUD Excel dùng ID, riêng tầng/năm học/hạng mục giữ kiểu số/mã tương ứng. Giới tính M/F, trạng thái và các enum điều khiển quy trình không mở CRUD tùy ý.

## 1. Phạm vi và cách đọc

Bổ sung triển khai 13/10/2026: khung backend trên nhánh `develop-quyennnv` có thêm GET chi tiết và DELETE cho danh mục `management-units`, `buildings`, `room-types`, `semesters`, `priority-categories`; đọc dùng `/api/<resource>/{id}`, xóa dùng đường dẫn ghi gốc kèm `/{id}` (không có hậu tố `/save-or-update`). DELETE chỉ áp dụng dữ liệu chưa bị tham chiếu; FK từ chối thì trả 409 `RESOURCE_IN_USE`.

Có thêm DELETE `/api/rooms/{id}` và `/api/beds/{id}` cho dữ liệu chưa từng có phân phòng. Phòng/giường đã có lịch sử không được xóa, trả 409 `ROOM_OCCUPIED` hoặc `BED_OCCUPIED`. Thay đổi này phục vụ khung CRUD. Hợp đồng/hóa đơn chỉ ghi/xóa hồ sơ chờ chưa phát sinh theo mục 1.1; sổ cọc luôn chỉ đọc.

Danh sách endpoint và mức hoàn thiện thực tế của khung: [README backend](../../../DMS/backend/README.md). Các hành động nghiệp vụ còn lại trong tài liệu là hợp đồng API đích của toàn bộ MVP, không đồng nghĩa đã triển khai. Mục 1.1 và 2.5/2.9 mô tả contract CRUD hiện hành; các endpoint phân giường, kích hoạt, xét duyệt hè, tài chính và báo cáo chưa được bổ sung chỉ vì đổi quy ước API.

Tài liệu đặc tả giao diện REST giữa frontend React và backend Spring Boot. Nó là hợp đồng giữa hai phía: frontend chỉ dựa vào những gì ghi ở đây, backend không đổi tên trường, mã lỗi hay hành vi mà không cập nhật tài liệu.

- Mục 2: quy ước áp dụng cho **mọi** endpoint. Mục 3 không nhắc lại.
- Mục 3: danh mục endpoint theo module của SAD mục 4.1. Mỗi dòng ghi vai trò được gọi và FR tương ứng.
- Mục 4: schema request / response chi tiết cho các nghiệp vụ khó hoặc dùng chung.
- Mục 5: danh mục `errorCode`. Mục 6: `allowedActions` theo đối tượng.
- Mục 7: định dạng file Excel import / export. Mục 8: truy vết FR → endpoint.

Ký hiệu vai trò: **S** Student, **St** Staff, **T** Technician, **A** Admin, **\*** mọi người đã đăng nhập.

Sau khi bản này được duyệt, backend sinh tài liệu OpenAPI tự động bằng springdoc (`/v3/api-docs`, chỉ bật ở profile `dev`). Khi hai nguồn lệch nhau, **tài liệu này là chuẩn** và phải sửa code hoặc sửa tài liệu cho khớp.

---


### 1.1. Khung CRUD và contract thống nhất (15/10/2026)

Phạm vi vẫn là khung CRUD và React đơn giản. Từ phiên bản 0.10, mọi API nạp danh sách của khung, kể cả danh mục và lookup cho ô chọn, dùng `POST <readBase>/search-by-page` với body tìm kiếm; trả `PageResponse`. API tạo và sửa dùng chung `POST <writeBase>/save-or-update`, hàm Controller/Service là `saveOrUpdate`. Body ghi phẳng: `id` trống để tạo, có `id` để sửa. Không còn dùng GET danh sách hoặc cặp POST/PATCH tạo/sửa cũ. Chi tiết, DELETE và các hành động chuyên biệt được giữ.

- Sinh viên: danh sách qua `/api/students/search-by-page` hoặc `/api/admin/students/search-by-page`; chi tiết GET `/{id}`. Admin dùng `/api/admin/students/save-or-update` để tạo/sửa; Staff dùng `/api/students/save-or-update` để sửa trong phạm vi, không được tạo. Nhánh tạo trả mật khẩu tạm một lần; sửa trả hồ sơ. DELETE `/api/admin/students/{id}` chỉ khi chưa có dữ liệu liên quan. Reset mật khẩu vẫn là POST `/api/students/{id}/reset-password`.
- Danh mục đơn vị, tòa nhà, loại phòng, học kỳ và diện ưu tiên đều phân trang ở CSDL. `readBase` và `writeBase` có thể khác nhau: ba danh mục đơn vị/tòa/diện ưu tiên đọc ở `/api/...`, ghi ở `/api/admin/...`; xem mục 3.
- Phòng: `/api/rooms/save-or-update`; tạo tự sinh giường theo loại phòng, sửa giữ ràng buộc khi có người ở. Giường dùng `/api/beds/save-or-update` với `{id, roomId, code}`: tạo cần `roomId`, sửa chỉ đổi mã giường, không chuyển phòng nguồn.
- Đợt đăng ký: `/api/registration-periods/save-or-update`; DELETE `/{id}` chỉ khi chưa mở/chưa có đơn. Lookup đợt mở cho sinh viên là `/api/me/registration-periods/open/search-by-page`.
- Đơn đăng ký: `/api/applications/save-or-update` chỉ tạo/sửa bản DRAFT. Nộp, duyệt, từ chối và hủy giữ endpoint hành động. `/api/me/applications/search-by-page` luôn lấy sinh viên hiện tại phía server.
- Hợp đồng: `/api/contracts/save-or-update`, tạo nhận `applicationId`, `startDate`, `endDate`; chỉ tạo PENDING từ đơn APPROVED, chưa phân giường hay thu cọc. Khi sửa chỉ đổi ngày; DELETE `/{id}` chỉ khi PENDING chưa có phân phòng, tiền cọc hoặc lịch sử. Không nhận trạng thái từ client.
- Gia hạn/chuyển phòng: `/api/extension-requests/save-or-update`, `/api/transfer-requests/save-or-update`; tạo nhận `contractId` và nội dung yêu cầu, sửa giữ hợp đồng nguồn. Sinh viên sở hữu chỉ CRUD yêu cầu PENDING; Staff chỉ đọc. Nhánh `/api/me/.../search-by-page` giữ scope cá nhân. Chưa tự xét duyệt hay chuyển giường.
- Lựa chọn hè: `/api/summer-choices/save-or-update`, body có `contractId`, `semesterId`, `choice` (STAY/TEMP_LEAVE/LEAVE). Chỉ sinh viên sở hữu tạo/sửa khi đợt hè của học kỳ đang mở cho đơn vị của mình; sửa bản PENDING hoặc REJECTED (REJECTED → PENDING là gửi lại); sửa không đổi hợp đồng/học kỳ nguồn. Xóa là rút: PENDING → CANCELLED, giữ bản ghi và lịch sử. Chưa cập nhật chỗ ở/hợp đồng.
- Chỉ số: `/api/utility-readings/save-or-update`, lưu một bản ghi gồm `roomId`, `meterType`, `billingMonth`, `startReading`, `endReading`. `billingMonth` là ngày đầu tháng. Chỉ số đã dùng trong hóa đơn hoặc có kỳ sau bị khóa sửa/xóa; khi sửa không đổi phòng/loại/kỳ. Khi sửa, `replacementReason` là chuỗi rỗng sẽ xóa cả nhóm thay đồng hồ (`oldMeterFinal`, `newMeterStart`, `replacementReason`); gửi null hoặc bỏ qua thì giữ nguyên.
- Đơn giá: `/api/utility-rates/save-or-update`; bản mới phải có `effectiveFrom` từ hôm nay trở đi (lùi ngày trả 400 VALIDATION_FAILED, trường `effectiveFrom`) để không đổi giá của kỳ đã qua. Chỉ sửa/xóa bản giá tương lai đủ điều kiện theo người tạo/phạm vi. Giá đã có hiệu lực được giữ nguyên, thay giá bằng bản mới.
- Hóa đơn: `/api/invoices/save-or-update`; tạo nhận `type`, `totalAmount`, `dueDate` và `studentId`/`semesterId` cho ROOM_FEE hoặc `roomId`/`billingMonth` cho UTILITY. Chỉ tạo UNPAID, chưa có dòng chi tiết/tự tính tiền. Sửa tổng tiền/hạn đóng; DELETE `/{id}` chỉ khi chưa có dòng/lịch sử và chưa thanh toán.
- Sửa chữa: `/api/maintenance-requests/save-or-update`, giữ upload `multipart/form-data` với phần JSON `data` và phần `photos`. Tạo xử lý vị trí/ảnh; sửa ticket OPEN chỉ `category`, `severity`, `description`, giữ vị trí và ảnh đã có. DELETE `/{id}` chuyển CANCELLED và giữ lịch sử; action xử lý có sẵn giữ nguyên.
- Thông báo: danh sách quản trị là `/api/notifications/published/search-by-page`, chi tiết GET `/api/notifications/published/{id}`. `/api/notifications/save-or-update` tạo/sửa thông báo thủ công của mình; sửa nội dung giữ phạm vi. DELETE `/api/notifications/{id}` giữ nguyên. Hộp thư là `/api/notifications/search-by-page`; đánh dấu đã đọc và đếm chưa đọc là endpoint chuyên biệt.
- Hồ sơ và cấu hình chỉ sửa: GET `/api/me/profile`, POST `/api/me/profile/save-or-update`; cấu hình POST `/api/admin/configs/search-by-page`, POST `/api/admin/configs/save-or-update` với `{key,value}`, không tạo khóa mới. Sở thích giao diện dùng GET `/api/me/preferences` và POST `/api/me/preferences/save-or-update` (mục 4.19), thuộc đúng tài khoản đang đăng nhập.
- Các trang audit, tiền cọc, kho gửi đồ và phòng của tôi không có CRUD ghi qua `search-by-page`; trang tiền cọc của Staff chỉ mở nộp bù/hoàn cọc theo `allowedActions` của `GET /api/contracts/{id}/deposit-balance` (mục 4.16); `/api/me/room/search-by-page` trả trang có `content: []` nếu chưa có chỗ ở. GET `/api/contracts/{id}/deposit` vẫn là chi tiết sổ cọc. Không thêm chức năng ghi/xóa sổ tài chính, audit hay lịch sử.

Tìm kiếm và tính tổng đều áp dụng phạm vi trước khi phân trang. Ghi giữ nguyên trường không gửi/null như trước; chuỗi rỗng chỉ xóa nội dung text tùy chọn nếu DTO hỗ trợ. Field ngoài danh sách cho phép trả 400. Điều kiện đang sử dụng/hết quyền sửa vẫn trả 409 như RESOURCE_IN_USE, INVALID_STATE_TRANSITION, READING_LOCKED, READING_HAS_FOLLOWING_MONTH, RATE_ALREADY_EFFECTIVE; không xóa lịch sử để vượt kiểm tra.

ADMIN vẫn có mọi quyền đã đăng ký, nhưng chịu ràng buộc trạng thái/lịch sử/dữ liệu. Tài khoản cán bộ dùng khóa, đơn đăng ký/ticket dùng hủy. Endpoint cá nhân luôn là hồ sơ của người đăng nhập; không cho gửi ID người khác để mở rộng quyền. Hướng dẫn chạy và mức hoàn thiện: [README backend](../../../DMS/backend/README.md), [README chung](../../../README.md).

---

## 2. Quy ước chung

### 2.1. Giao thức, định dạng

| Hạng mục | Quy ước |
|---|---|
| Tiền tố | `/api`. Không đánh số phiên bản trong URL (một client duy nhất) |
| Định dạng | `application/json; charset=utf-8`; upload dùng `multipart/form-data`; file Excel trả `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` |
| Tên trường JSON | `camelCase` (`studentCode`, `depositAmount`). Cột CSDL `snake_case` được map ở DTO |
| Tên tài nguyên trong URL | danh từ số nhiều, `kebab-case` (`/registration-periods`, `/maintenance-requests`) |
| Giá trị liệt kê | Chuỗi in hoa, **trùng giá trị trong CSDL** (`SUBMITTED`, `ROOM_FEE`, `MISUSE`). Nhãn tiếng Việt do frontend dịch (`statusConfig.ts`) |
| Thời điểm | ISO 8601 có múi giờ: `"2026-10-10T08:30:00+07:00"` |
| Ngày | `"2026-10-10"`. Kỳ điện nước dùng ngày đầu tháng: `"2026-10-01"` (`billingMonth`) |
| Tiền | Số nguyên, đơn vị đồng: `1000000`. Không gửi số thập phân, không gửi chuỗi có dấu chấm |
| ID | `id` là số nguyên dương, nằm trong URL chi tiết/xóa/hành động hoặc trong body `save-or-update`. Mã hiển thị (`HD-2026-0012`, `TK-1024`, `HP-2026-0001`) là trường `code`, chỉ để hiển thị và tìm kiếm |
| Trường rỗng | Có trong response với giá trị `null`, không bỏ trường |
| Mã ký tự | UTF-8; tên tiếng Việt có dấu giữ nguyên |

### 2.2. Xác thực Keycloak

Frontend đăng nhập qua Keycloak `dms-web`, PKCE S256; gửi `Authorization: Bearer <access_token>` khi gọi DMS. JWT chỉ giữ trong bộ nhớ. Backend kiểm tra chữ ký, issuer, audience `dms-api` và expiry; subject phải liên kết vào DMS, role/version phải khớp. API không dùng cookie session/CSRF trong chế độ Keycloak.

GET /api/auth/me trả hồ sơ DMS. POST /api/auth/logout cần Bearer hợp lệ, thu hồi version/phiên của tài khoản và trả 204; gọi bằng token cũ trả 401. Sau đó frontend gọi logout Keycloak. Đăng nhập và đổi mật khẩu dùng endpoint/trang Keycloak, không gửi mật khẩu vào API DMS.

Tạo/reset trả mật khẩu tạm một lần; mật khẩu/hash không được ghi audit. Required action UPDATE_PASSWORD bắt buộc hoàn tất trước khi được cấp token. Login/CSRF/change-password của session cũ đã được bỏ; chỉ dùng endpoint/trang Keycloak.


### 2.3. Mã HTTP

| Mã | Khi nào | Body |
|---|---|---|
| 200 | Đọc, search-by-page, tạo hoặc sửa qua save-or-update, hành động trả đối tượng sau đổi | Đối tượng hoặc PageResponse; save-or-update không bắt buộc header Location |
| 201 | Chỉ hành động chuyên biệt đã quy định, ví dụ thêm ghi chú tiến độ; không dùng cho save-or-update | Theo schema của hành động |
| 204 | Thành công, không có gì để trả | Rỗng |
| 400 | Dữ liệu không hợp lệ (thiếu trường, sai định dạng, vi phạm quy tắc đầu vào) | Lỗi (mục 2.4) |
| 401 | Chưa đăng nhập, phiên hết hạn, sai mật khẩu khi đăng nhập | Lỗi |
| 403 | Đúng là có đối tượng nhưng vai trò không được làm; tài khoản bị khóa; phải đổi mật khẩu | Lỗi |
| 404 | Không tồn tại **hoặc ngoài phạm vi đọc** (Staff đơn vị khác, sinh viên xem đồ của người khác) | Lỗi `NOT_FOUND` |
| 409 | Xung đột trạng thái hoặc ràng buộc (giường đã bị chiếm, hành động không hợp lệ ở trạng thái hiện tại, gửi trùng) | Lỗi |
| 413 | File vượt giới hạn | Lỗi `FILE_TOO_LARGE` |
| 500 | Lỗi không lường trước | Lỗi `INTERNAL_ERROR` |

Quy tắc chọn giữa 403 và 404: nếu người gọi **không được biết** đối tượng tồn tại (ngoài phạm vi) thì 404; nếu đối tượng nằm trong phạm vi nhưng vai trò không có quyền làm hành động đó thì 403 `FORBIDDEN`.

### 2.4. Định dạng lỗi

```json
{
  "errorCode": "BED_TAKEN",
  "message": "Bed 1532 already has an open assignment",
  "details": { "bedId": 1532, "bedCode": "K1-A101-03" },
  "fieldErrors": [],
  "requestId": "b7e1c0d2-5f1a-4c55-9a0e-1f2d7c3e9a10"
}
```

| Trường | Ý nghĩa |
|---|---|
| `errorCode` | Mã ổn định (mục 5). Frontend **chỉ** dựa vào trường này để dựng câu tiếng Việt (`errorMessages.ts`) |
| `message` | Mô tả kỹ thuật tiếng Anh cho lập trình viên. Frontend không hiển thị, không parse |
| `details` | Dữ liệu cần để dựng câu thông báo (mã giường, hợp đồng bị chồng…). Khóa trong `details` của từng mã ghi ở mục 5 |
| `fieldErrors` | Với `VALIDATION_FAILED`: `[{ "field": "phone", "code": "PATTERN" }]`. `field` dùng đường dẫn JSON (`quotas[1].quota`). `code` thuộc: `REQUIRED`, `PATTERN`, `MIN`, `MAX`, `SIZE`, `PAST`, `FUTURE`, `INVALID` |
| `requestId` | Trùng header `X-Request-Id` và log máy chủ; hiển thị nhỏ ở hộp lỗi 500 để báo lỗi |

### 2.5. Danh sách: search-by-page, sắp xếp và lọc

Request: `POST /api/applications/search-by-page`, `Content-Type: application/json`:

```json
{
  "page": 0,
  "size": 20,
  "q": "nguyen",
  "sort": ["priorityScore,desc", "submittedAt,asc"],
  "periodId": 12,
  "status": ["SUBMITTED", "APPROVED"]
}
```

`page`, `size`, `q` và các bộ lọc nằm cùng cấp trong body; không bọc thêm đối tượng `filters`. Mỗi endpoint chỉ áp dụng các bộ lọc được mô tả ở mục 3 và hỗ trợ trong Service. Mặc định gửi `{}` tương đương trang 0, 20 bản ghi, không có từ khóa/bộ lọc.

| Trường | Quy ước |
|---|---|
| `page` | Số nguyên từ **0**, mặc định 0; không đổi thành chỉ số trang từ 1 của V5 |
| `size` | Số nguyên 1–100, mặc định 20 |
| `sort` | Mảng tối đa 10 chuỗi `field,asc`/`field,desc`; chỉ dùng thuộc tính được Service cho phép |
| `q` | Từ khóa tối đa 500 ký tự; server chuẩn hóa khoảng trắng và áp dụng trước phân trang |
| Bộ lọc | Giá trị có kiểu JSON: `managementUnitId: 1`, `locked: false`, `billingMonth: "2026-10-01"`, `from: "2026-10-01T00:00:00+07:00"`; không gửi số/boolean dưới dạng chuỗi |
| `status` | Mảng chuỗi nếu màn hỗ trợ nhiều trạng thái; một giá trị dạng chuỗi cũng được bind thành mảng. Màn chỉ hỗ trợ một trạng thái dùng một phần tử |

Response HTTP 200:

```json
{
  "content": [ { "id": 12, "code": null, "status": "SUBMITTED" } ],
  "page": 0,
  "size": 20,
  "totalElements": 134,
  "totalPages": 7
}
```

- Tất cả danh mục, danh sách nghiệp vụ và lookup nạp cho ô chọn dùng cùng `PageResponse`; không còn trả mảng cho React tự phân trang/tìm kiếm. Lookup có hơn một trang phải tìm kiếm hoặc nạp thêm trang theo API.
- Phạm vi đơn vị/chủ sở hữu/người được giao áp dụng trong truy vấn dữ liệu và truy vấn đếm. Client không được gửi `mine`, owner/actor đang đăng nhập để thay danh tính. Các alias `/api/me/.../search-by-page` vẫn do server ép scope cá nhân.
- Item danh sách là DTO của resource; muốn dữ liệu chi tiết đầy đủ/`allowedActions`/timeline dùng endpoint chi tiết sẵn có. Frontend không suy ra quyền ghi chỉ từ việc đọc được item.
- `{content: [], totalElements: 0, totalPages: 0}` là danh sách rỗng hợp lệ. `/api/me/room/search-by-page` cũng theo quy ước này.
- `/api/auth/me`, `/api/me/profile`, `/api/me/contract`, `/api/contracts/{id}/deposit`, `/api/notifications/unread-count` và GET ma trận role là singleton/chi tiết; giữ endpoint chuyên biệt.

### 2.6. Đối tượng chi tiết, `allowedActions`, timeline

API chi tiết của đơn, hợp đồng, yêu cầu gia hạn, yêu cầu chuyển phòng, lựa chọn hè, ticket, hóa đơn trả về:

```json
{
  "id": 12,
  "status": "SUBMITTED",
  "allowedActions": ["approve", "reject"],
  "timeline": [
    { "fromStatus": "DRAFT", "toStatus": "SUBMITTED", "actor": { "id": 501, "fullName": "Nguyễn Văn A" },
      "reason": null, "at": "2026-10-08T09:32:00+07:00" }
  ]
}
```

- `allowedActions` tính theo **người gọi hiện tại** và trạng thái hiện tại (mục 6). Frontend chỉ hiện nút có trong danh sách. Quy ước tên:
  - Hành động chuyển trạng thái: **trùng đoạn cuối URL** (`POST /api/applications/12/approve` ↔ `"approve"`).
  - Thao tác trên tài nguyên con hoặc không đổi trạng thái (tạo yêu cầu, thêm ghi chú, xác nhận diện ưu tiên, nộp bù cọc…): dùng **mã hành động quy ước ở mục 6** (`create-extension-request` ↔ `POST /api/extension-requests/save-or-update`). Mục 6 ghi endpoint tương ứng của từng mã.
- Backend vẫn kiểm tra lại khi nhận request; hành động không hợp lệ trả `409 INVALID_STATE_TRANSITION` kèm `details.currentStatus`.
- `timeline` lấy từ `status_history`, xếp theo thời gian tăng dần. Người thao tác tự động có `actor.fullName = "SYSTEM"`.

### 2.7. Hành động chuyển trạng thái

- Dạng `POST /api/<tài nguyên>/{id}/<hành động>`; không dùng `PUT` / `PATCH` để đổi `status`.
- Hành động cần lý do nhận body `{ "reason": "..." }`; `reason` bắt buộc, 5–500 ký tự sau khi bỏ khoảng trắng → nếu thiếu: `400 VALIDATION_FAILED` với `fieldErrors[0].field = "reason"`.
- Hành động trả `200` với đối tượng chi tiết **sau** khi đổi (có `allowedActions` mới), để frontend cập nhật ngay không cần gọi lại.
- Gửi lặp cùng hành động: lần sau gặp trạng thái mới nên trả `409 INVALID_STATE_TRANSITION` hoặc mã cụ thể hơn (`DUPLICATE_INVOICE`…). Không tạo dữ liệu thừa (SAD 6.3).

### 2.8. Tham chiếu lồng nhau

Đối tượng liên quan trả dạng tóm tắt để frontend hiển thị không cần gọi thêm:

| Kiểu | Trường |
|---|---|
| `UserRef` | `id`, `fullName`, `username` |
| `StudentRef` | `id`, `studentCode`, `fullName`, `gender` |
| `BedRef` | `id`, `code` (`K1-A101-03`), `roomId`, `roomCode`, `buildingId`, `buildingCode`, `floor`, `unitId` |
| `UnitRef` | `id`, `code`, `name` |

### 2.9. Tạo và sửa chung: save-or-update

Ví dụ `POST /api/room-types/save-or-update`:

```json
{
  "id": null,
  "name": "Phòng 6 người",
  "bedCount": 6,
  "priceMain": 2500000,
  "priceSummer": 700000,
  "active": true
}
```

Body phẳng, không bọc `data`/`payload` (ngoại lệ JSON trong multipart sửa chữa được nêu ở mục 4.11). Muốn sửa gửi cùng endpoint với `{"id": 15, "name": "Phòng 6 người có ban công"}`; Service giữ các trường không gửi và kiểm tra ràng buộc theo trạng thái hiện tại.

- Bỏ `id` hoặc gửi `id: null`: nhánh tạo, bắt buộc quyền `<RESOURCE>_CREATE` và các trường tạo mới. Có `id`: nhánh sửa, bắt buộc `<RESOURCE>_UPDATE`; ID phải dương. `id <= 0` trả 400; ID không tồn tại hoặc ngoài phạm vi trả 404 `NOT_FOUND`, không tự tạo bản ghi mới.
- Controller có thể khai `@RequirePrivilege({CREATE, UPDATE})` theo OR để vào chung endpoint; Impl phải kiểm tra đúng quyền của nhánh. Có CREATE không cho phép sửa và ngược lại. Giao dịch ghi/audit, khóa, kiểm tra phiên và ràng buộc lịch sử vẫn giữ nguyên.
- Cả tạo và sửa thành công trả **HTTP 200**. Thường trả DTO sau khi lưu; tài khoản/sinh viên giữ schema khác nhau theo nhánh: tạo trả `{userId, temporaryPassword}` một lần, sửa trả Profile/StudentMap. Không lưu mật khẩu tạm vào cache hồ sơ hoặc nhật ký.
- `readBase` và `writeBase` độc lập: ví dụ đọc `/api/buildings/search-by-page`, ghi `/api/admin/buildings/save-or-update`; không tự thêm/bỏ `/admin` phía client. Chi tiết/xóa tiếp tục dùng đường dẫn gốc quy định ở mục 3.
- `saveOrUpdate` là hàm chung trong Controller/Service; logic ở Impl, interface chỉ chữ ký và JavaDoc. Không giữ API tạo/sửa cũ làm đường vòng vượt quyền.
- Hồ sơ cá nhân và cấu hình dùng hậu tố `save-or-update` để thống nhất lưu, nhưng vẫn **chỉ sửa**: hồ sơ lấy ID hiện tại phía server; cấu hình dùng `{key,value}`, khóa phải có sẵn. Ma trận quyền có version và vai trò đích giữ GET/PUT `/api/admin/role-permissions/{role}` chuyên biệt; ADMIN luôn đủ quyền và bất biến.
- Xóa/hủy, thay trạng thái, reset mật khẩu, khóa/mở khóa, giao KTV, xác nhận thanh toán, đánh dấu đã đọc không gộp vào save-or-update. Không nhận `status`, actor hoặc trường sở hữu tùy ý để thực hiện hành động ngầm.

---

## 3. Danh mục endpoint

Các endpoint CRUD/search bên dưới theo contract 0.10. Những dòng phân giường, kích hoạt/chuyển/trả phòng, xét duyệt hè, kết luận tài chính, import/export, dashboard/công nợ vẫn là kế hoạch MVP nếu chưa nêu trong mục 1.1. Mỗi bảng tương ứng một module của SAD. "Phạm vi" nhắc lại cách lọc nếu khác quy tắc chung (Staff: đơn vị mình; Student: của chính mình).

### 3.1. `account`: xác thực, tài khoản, hồ sơ, nhật ký

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| GET | `/api/auth/csrf` | legacy-session | Chỉ có ở chế độ session cũ; không dùng với Keycloak | NFR-SEC |
| POST | `/api/auth/login` | legacy-session | Không tồn tại ở chế độ Keycloak; đăng nhập bằng OIDC tại Keycloak | FR-ACC-01, 02 |
| POST | `/api/auth/logout` | Bearer hợp lệ | Thu hồi version và phiên của tài khoản; 204. Sau đó FE logout Keycloak | FR-ACC-01 |
| GET | `/api/auth/me` | \* | Người dùng hiện tại (mục 4.1) | FR-ACC-01 |
| POST | `/api/auth/change-password` | legacy-session | Không dùng với Keycloak; React gọi action UPDATE_PASSWORD tại Keycloak | FR-ACC-03 |
| GET | `/api/me/profile` | \* | Hồ sơ của tôi (kèm `studentProfile` nếu là sinh viên) | FR-ACC-04 |
| POST | `/api/me/profile/save-or-update` | \* | Sinh viên sửa `phone`, `hometown`, `emergencyContact`; cán bộ chỉ sửa `phone`; trường ngoài DTO trả 400; chỉ sửa hồ sơ người đăng nhập, không nhận ID người khác | FR-ACC-04 |
| GET | `/api/me/preferences` | \* | Sở thích giao diện của chính người đăng nhập (mục 4.19); chưa có dòng trả `light`/`blue`/`false`/`0`, không tạo dữ liệu | DMS-PREF-01 |
| POST | `/api/me/preferences/save-or-update` | \* | Lưu sở thích giao diện của chính người đăng nhập (mục 4.19); body không có ID người dùng, version lệch trả 409 `CONCURRENT_UPDATE` | DMS-PREF-01 |
| POST | `/api/students/search-by-page` | St | Sinh viên trong phạm vi đơn vị (BR-07), khung hỗ trợ `q`. Bộ lọc cohort/faculty/hasActiveContract thuộc kế hoạch mở rộng | UC-14 |
| GET | `/api/students/{id}` | St | Hồ sơ + chỗ ở hiện tại + danh sách hợp đồng | UC-14 |
| POST | `/api/students/{id}/reset-password` | St | Sinh viên có đơn trong đợt đang mở hoặc phân phòng hiệu lực đúng đơn vị; trả mật khẩu tạm và thu hồi phiên (mục 4.1) | FR-ACC-07 |
| POST | `/api/technicians/search-by-page` | St | KTV cùng đơn vị, kèm số ticket đang xử lý (để giao việc) | FR-MNT-03 |
| POST | `/api/admin/users/search-by-page` | A | Lọc `role`, `managementUnitId`, `locked`, `q`; kết hợp bằng AND, phân trang sau lọc | FR-ACC-06 |
| POST | `/api/admin/users/save-or-update` | A | Tạo/sửa Staff, Technician hoặc Admin bằng body phẳng `{id, username, fullName, phone, role, managementUnitId}`; `username` bắt buộc khi tạo. Tạo trả mật khẩu tạm một lần; sửa trả Profile. Đổi role/đơn vị thu hồi token cũ; hồ sơ STUDENT không được đổi sang role cán bộ | FR-ACC-06 |
| GET | `/api/admin/users/{id}` | A | Chi tiết | FR-ACC-06 |
| POST | `/api/admin/users/{id}/lock` | A | `{ reason }`; thu hồi phiên, không tự khóa tài khoản đang dùng | FR-ACC-06 |
| POST | `/api/admin/users/{id}/unlock` | A | Mở khóa, xóa đếm đăng nhập sai/khóa tạm; không phục hồi phiên cũ | FR-ACC-02, 06 |
| POST | `/api/admin/users/{id}/reset-password` | A | Như Staff nhưng cho mọi tài khoản; cả hai endpoint reset đều gỡ liên kết Google/Microsoft | FR-ACC-07 |
| PUT | `/api/admin/users/{id}/cross-unit-access` | A | `{ enabled: true }`; chỉ cho Staff; giá trị thay đổi thu hồi phiên để đăng nhập lại nhận quyền mới | FR-ACC-08 |
| POST | `/api/admin/student-imports` | A | Import Excel, hai bước (mục 4.10) | FR-ACC-05 |
| GET | `/api/admin/student-imports/template` | A | Tải file mẫu `.xlsx` | FR-ACC-05 |
| POST | `/api/admin/audit-logs/search-by-page` | A | Lọc `actorId`, `action`, `entityType`, `from`, `to`, `q`; thời gian ISO có múi giờ, hai biên inclusive, từ > đến trả 400. Khung phân trang theo `id,desc` | FR-ACC-09 |
| GET | `/api/admin/audit-logs/{id}` | A | Dữ liệu trước/sau (`oldValue`, `newValue` dạng chuỗi JSON), lý do, requestId; actor trống hiển thị SYSTEM; thiếu bản ghi trả 404 | FR-ACC-09 |
| POST | `/api/admin/configs/search-by-page` | A | Tham số cấu hình (`system_config`) | SRS 2.6 |
| POST | `/api/admin/configs/save-or-update` | A | `{ key, value }`; kiểm tra kiểu theo khóa; chỉ sửa khóa hiện có, không tạo cấu hình mới | SRS 2.6 |

Các alias sinh viên và endpoint chỉ sửa vẫn kiểm tra quyền tại Service, không suy ra quyền từ tiền tố URL.

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/admin/students/search-by-page` | A | Cùng schema phân trang sinh viên; không làm mất scope của alias thường | UC-14 |
| GET | `/api/admin/students/{id}` | A | Chi tiết sinh viên | UC-14 |
| POST | `/api/admin/students/save-or-update` | A | Tạo/sửa `{id, studentCode, fullName, gender, dateOfBirth, faculty, cohort, phone, hometown, emergencyContact}`; tạo trả TemporaryPassword, sửa trả hồ sơ | FR-ACC-05, UC-14 |
| POST | `/api/students/save-or-update` | St | Chỉ sửa sinh viên trong phạm vi, bắt buộc ID và STUDENT_UPDATE; có đường dẫn này không cấp quyền STUDENT_CREATE | UC-14 |
| DELETE | `/api/admin/students/{id}` | A | Chỉ xóa hồ sơ chưa bị tham chiếu; nếu có lịch sử trả xung đột, giữ danh tính/audit | UC-14 |

### 3.2. `room`: đơn vị, tòa, loại phòng, phòng, giường, học kỳ

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/management-units/search-by-page` | \* | Danh sách đơn vị (PageResponse) | FR-ROOM-01 |
| POST | `/api/admin/management-units/save-or-update` | A | Tạo/sửa bằng ID trong body. `{ id, code, name, shortName, address, hotline, email, headUserId, workingHours, active, note }`. `headUserId` chỉ khi sửa, phải là STAFF cùng đơn vị (400 `USER_UNIT_MISMATCH`); response thêm `headUserName`. Lọc thêm `active` | FR-ROOM-01 |
| POST | `/api/buildings/search-by-page` | \* | Tòa (PageResponse); Staff chỉ thấy tòa đơn vị mình, trừ khi có quyền tổng hợp | FR-ROOM-01 |
| POST | `/api/admin/buildings/save-or-update` | A | Tạo/sửa bằng ID trong body. `{ id, code, name, managementUnitId, depositAmount, floorCount (1–30), hasGroundFloor, genderPolicy (M\|F\|MIXED), address, commissionedYear, floorAreaM2, managerUserId, hotline, openTime, closeTime (HH:mm), note }`. Đổi mức cọc chỉ áp dụng cho hợp đồng kích hoạt sau đó. Giảm số tầng dưới tầng đang dùng → 409 `FLOOR_IN_USE`; đối tượng không khớp phòng hiện có → 409 `GENDER_MISMATCH`; đổi đơn vị khi còn giường giữ/ở → 409 `ROOM_OCCUPIED`; cán bộ quản lý khác đơn vị → 400 `USER_UNIT_MISMATCH`. Response thêm `managementUnitName`, `managerUserName` và số tính khi đọc `roomCount`, `capacity`, `occupied`; lọc thêm `gender` | FR-ROOM-01 |
| POST | `/api/room-types/search-by-page` | St | Loại phòng (PageResponse); bộ lọc tùy chọn `active` (boolean), `bedCount` (số nguyên 16 bit không âm), `priceMain`, `priceSummer` (số nguyên 64 bit không âm). So khớp chính xác, kết hợp AND với nhau và `q` trước phân trang và đếm; bỏ qua trường thiếu hoặc null, giá trị 0 vẫn được lọc. | FR-ROOM-02 |
| POST | `/api/room-types/save-or-update` | St | Tạo/sửa bằng ID trong body. `{ id, code, name, bedCount, bedStyle (BUNK\|SINGLE), privateBathroom, hasBalcony, hasKitchen, priceMain, priceSummer, areaM2, amenityIds, active, description }`; `code` bắt buộc khi tạo, duy nhất (409 `DUPLICATE_VALUE`), không đổi khi đã có phòng dùng (409 `RESOURCE_IN_USE`); response thêm `roomCount`. Đổi giá không ảnh hưởng phân phòng đang hiệu lực; đổi `bedCount` của loại phòng đang được gán cho phòng tồn tại bị từ chối 409 `RESOURCE_IN_USE` để bảo toàn số giường vật lý | FR-ROOM-02 |
| POST | `/api/semesters/search-by-page` | \* | Học kỳ (PageResponse), hỗ trợ `q`, `type` và sort theo trường được phép như startDate | FR-ROOM-11 |
| POST | `/api/semesters/save-or-update` | St | Tạo/sửa bằng ID trong body. `{ id, name, academicYear, type, startDate, endDate, roomFeeDueDate, note }`; chồng thời gian → `409 SEMESTER_OVERLAP`; ngày nằm ngoài năm học (khi năm học có ngày) hoặc hạn nộp tiền phòng trước ngày bắt đầu → 400 `VALIDATION_FAILED`. Response thêm `code` chỉ đọc, sinh từ loại và năm đầu (ví dụ `HK1-2026`, `HE-2026`) | FR-ROOM-11 |
| POST | `/api/rooms/search-by-page` | St | Lọc `buildingId`, `floor`, `roomTypeId`, `gender`, `status`, `hasFreeBed`, `noLeader`; mỗi phòng kèm số giường trống / đang giữ / đang ở (từ `v_room_occupancy`), `missingLeader` (cảnh báo phòng chưa có trưởng phòng dù có người đang ở) | FR-ROOM-07, 10 |
| POST | `/api/rooms/save-or-update` | St | Tạo/sửa phòng bằng `{id, buildingId, floor, code, roomTypeId, gender, displayName, areaM2, orientation (N\|S\|E\|W\|NE\|NW\|SE\|SW), electricMeterNo, waterMeterNo, commissionedOn, note}`; giới tính phải khớp đối tượng tòa và giới tính tầng (409 `GENDER_MISMATCH`); số công tơ/đồng hồ trùng → 409 `DUPLICATE_VALUE`. Response thêm `buildingCode`, `buildingName`, `roomTypeName`, `statusReason`; tạo tự sinh giường theo bedCount. Sửa chỉ các trường được phép; đổi giới tính/loại phòng khi còn phân phòng hiệu lực trả 409 ROOM_OCCUPIED | FR-ROOM-03, 04 |
| GET | `/api/rooms/{id}` | St | Chi tiết: giường, người đang ở / đang giữ từng giường, `missingLeader`, `leader {id, fullName, studentCode}` và `leaderHistory[]` (`from`, `to`, `actorId`, `actorName`, `reason`, `at`; `actorId = null` là hệ thống tự gỡ) | FR-ROOM-07, 09 |
| POST | `/api/rooms/{id}/status` | St | `{ status: ACTIVE \| MAINTENANCE \| CLOSED, reason }`; còn phân phòng hiệu lực → `409 ROOM_OCCUPIED` | FR-ROOM-05, 06 |
| POST | `/api/beds/save-or-update` | St | Tạo/sửa giường `{id, roomId, code, position (UPPER\|LOWER\|SINGLE), assetCode, note}`; khi tạo cần roomId, khi sửa không đổi phòng nguồn | FR-ROOM-04 |
| POST | `/api/beds/{id}/status` | St | `{ status: ACTIVE \| BROKEN \| RETIRED, reason }`; còn phân phòng hiệu lực → `409 BED_OCCUPIED` | FR-ROOM-04, 05, 06 |
| GET | `/api/beds/available` | St | Giường trống cho split view (mục 4.4). Tham số `applicationId` **hoặc** `transferRequestId` **hoặc** `storageRecordId` | FR-REG-08, FR-CON-07, 12 |
| PUT | `/api/rooms/{id}/leader` | St | `{ studentId }`; phải đang ở trong phòng (BR-11); chỉ định lại đúng người đang là trưởng phòng thì không làm gì (idempotent, không ghi audit) | FR-ROOM-09 |
| DELETE | `/api/rooms/{id}/leader` | St | Gỡ trưởng phòng `{ reason }` (lý do 5–500 ký tự); khi phòng không có trưởng phòng cũng không làm gì; 204 | FR-ROOM-09 |
| POST | `/api/me/room/search-by-page` | S | Phòng, giường của tôi; `leaderName` (chuỗi hoặc null) và `roommateNames` (mảng họ tên, không gồm mình). Hai trường này chỉ có dữ liệu khi `assignmentKind=STAY`, và chỉ liệt kê người đang ở; không trả ID hay thông tin liên hệ. Trang rỗng nếu không ở | FR-ROOM-08 |

Khung có DELETE phòng/giường chưa từng sử dụng; khi đã có lịch sử chỉ chuyển trạng thái CLOSED/RETIRED theo Policy. Không xóa lịch sử để cho phép xóa dữ liệu.

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| GET | `/api/management-units/{id}` | * | Chi tiết đơn vị | FR-ROOM-01 |
| DELETE | `/api/admin/management-units/{id}` | A | Chỉ xóa đơn vị chưa bị tham chiếu | FR-ROOM-01 |
| GET | `/api/buildings/{id}` | * | Chi tiết tòa trong phạm vi đọc | FR-ROOM-01 |
| DELETE | `/api/admin/buildings/{id}` | A | Chỉ xóa tòa chưa được sử dụng | FR-ROOM-01 |
| GET | `/api/room-types/{id}` | St | Chi tiết loại phòng | FR-ROOM-02 |
| DELETE | `/api/room-types/{id}` | St | Chỉ xóa loại phòng chưa bị tham chiếu | FR-ROOM-02 |
| GET | `/api/semesters/{id}` | * | Chi tiết học kỳ | FR-ROOM-11 |
| DELETE | `/api/semesters/{id}` | St | Chỉ xóa học kỳ chưa bị tham chiếu | FR-ROOM-11 |
| DELETE | `/api/rooms/{id}` | St | Chỉ xóa phòng chưa có lịch sử phân phòng | FR-ROOM-06 |
| DELETE | `/api/beds/{id}` | St | Chỉ xóa giường chưa có lịch sử phân phòng | FR-ROOM-06 |

### 3.3. `registration`: đợt đăng ký, đơn, kỳ hè

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/priority-categories/search-by-page` | \* | Lọc `q`, `code`, `name`, `active`; Staff và Admin có thể lọc `weight` và xem trọng số | FR-REG-05 |
| POST | `/api/admin/priority-categories/save-or-update` | A | Tạo/sửa bằng ID trong body. `{ id, code, name, weight, active, description (bắt buộc khi tạo), evidenceRequired, evidenceMandatory, legalBasis, sortOrder (≥ 0), autoRule (ETHNIC_MINORITY\|HARDSHIP_AREA\|NONE), note }`; response trả cùng các trường, sort thêm `sortOrder` | FR-REG-05 |
| POST | `/api/registration-periods/search-by-page` | St, T | Đợt áp dụng cho đơn vị mình (KTV chỉ đọc); lọc `semesterId`, `kind`, `open` | FR-REG-01 |
| POST | `/api/registration-periods/save-or-update` | St | Tạo/sửa đợt bằng ID trong body (mục 4.2); đã mở chỉ được lùi closeAt. Đợt SUMMER mới tạo thông báo sau commit. Staff chỉ ghi đợt mà đơn vị mình là đơn vị duy nhất; đợt dùng chung trả 404 | FR-REG-01, 13 |
| GET | `/api/registration-periods/{id}` | St, T | Chi tiết + chỉ tiêu + thống kê số đơn theo trạng thái | FR-REG-01 |
| POST | `/api/me/registration-periods/open/search-by-page` | S | Đợt đang mở mà tôi được nộp, kèm `myApplicationId` nếu đã có đơn | FR-REG-02 |
| POST | `/api/applications/save-or-update` | S | Tạo/sửa đơn DRAFT bằng ID trong body (mục 4.3). ADMIN có thể tạo hộ với studentId rõ ràng; STUDENT không được chọn người sở hữu khác | FR-REG-02, 03 |
| POST | `/api/applications/{id}/submit` | S | DRAFT → SUBMITTED; tính điểm ưu tiên | FR-REG-04, 05 |
| POST | `/api/applications/{id}/cancel` | S | DRAFT / SUBMITTED / APPROVED (chưa có hợp đồng PENDING/ACTIVE, có hợp đồng trả 409 `APPLICATION_HAS_CONTRACT`) / ASSIGNED → CANCELLED. Đang ASSIGNED thì đóng giữ chỗ và hủy hợp đồng PENDING cùng lúc | FR-REG-04, 11 |
| POST | `/api/me/applications/search-by-page` | S | Đơn của tôi, mới nhất trước | FR-REG-12 |
| POST | `/api/applications/search-by-page` | St | Đơn thuộc đơn vị nguyện vọng = đơn vị mình. Khung lọc `periodId`, `status`, `q`; sắp priorityScore/submittedAt theo whitelist, mặc định `priorityScore,desc` rồi `submittedAt,asc`. Bộ lọc loại phòng/giới tính là kế hoạch mở rộng | FR-REG-05 |
| GET | `/api/applications/{id}` | S, St | Chi tiết (mục 4.3); sinh viên thấy lý do từ chối, giường đang giữ, hạn kích hoạt | FR-REG-12 |
| POST | `/api/applications/{id}/priorities/{categoryId}/verify` | St | `{ verified: true \| false, note }`; `note` tùy chọn ≤500 ký tự, lưu trên dòng `application_priority` và trả lại ở `priorities[].note`; tính lại điểm | FR-REG-06 |
| POST | `/api/applications/{id}/approve` | St | SUBMITTED → APPROVED | FR-REG-07 |
| POST | `/api/applications/{id}/reject` | St | SUBMITTED → REJECTED, `{ reason }` | FR-REG-07 |
| POST | `/api/applications/{id}/assign` | St | APPROVED → ASSIGNED: phân giường (mục 4.4) | FR-REG-08, 09, 10 |
| POST | `/api/applications/{id}/assign-contract` | St | APPROVED → ASSIGNED (và ACTIVE nếu `activate`): phân giường, chốt giá/cọc riêng, kích hoạt trong một lần (mục 4.4) | FR-REG-08, FR-CON-02 |
| POST | `/api/applications/{id}/release-hold` | St | ASSIGNED → APPROVED, `{ reason }`: hủy giữ chỗ để phân lại | FR-REG-11 |
| POST | `/api/summer-choices/save-or-update` | S | Tạo/sửa hồ sơ hè: `{id, contractId, semesterId, choice}`. Cần hợp đồng ACTIVE và đợt hè đang mở, nếu không `409 PERIOD_NOT_OPEN`. Tạo trùng bản PENDING/APPROVED → `409 SUMMER_CHOICE_EXISTS`; bản CANCELLED/REJECTED cùng học kỳ được mở lại về PENDING. Sửa PENDING hoặc REJECTED (gửi lại), không đổi hợp đồng/học kỳ nguồn. Chưa tự gia hạn, trả phòng hay phân giường | FR-REG-14, FR-CON-11 |
| GET | `/api/me/summer-choice` | S | Lựa chọn hè hiện tại của tôi (`null` nếu chưa chọn) | FR-REG-14 |
| POST | `/api/summer-choices/search-by-page` | St | Lọc `q` theo họ tên, tài khoản, mã sinh viên hoặc mã hợp đồng; lọc `status`, `choice`, `contractId`, `studentId` trong phạm vi được phép | FR-REG-14 |
| GET | `/api/summer-choices/{id}` | S, St | Chi tiết | FR-REG-14 |
| POST | `/api/summer-choices/{id}/approve` | St | `STAY`: gia hạn hợp đồng qua hè (ghi như một gia hạn, `source = SUMMER_STAY`). `TEMP_LEAVE`: chỉ duyệt, việc gửi đồ làm ở `/storage-records`. `LEAVE`: chỉ duyệt, trả phòng làm ở `/move-out` | FR-REG-15, FR-CON-11, 13 |
| POST | `/api/summer-choices/{id}/reject` | St | `{ reason }` | FR-REG-14 |

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| GET | `/api/priority-categories/{id}` | * | Chi tiết diện ưu tiên theo quyền | FR-REG-05 |
| DELETE | `/api/admin/priority-categories/{id}` | A | Chỉ xóa diện chưa được dùng | FR-REG-05 |
| DELETE | `/api/registration-periods/{id}` | St | Chỉ xóa đợt chưa mở, chưa có đơn | FR-REG-01 |
| POST | `/api/me/summer-choices/search-by-page` | S | Lựa chọn hè của người đăng nhập, không nhận chủ sở hữu tùy ý | FR-REG-14 |
| DELETE | `/api/summer-choices/{id}` | S | Rút hồ sơ PENDING: chuyển CANCELLED, ghi lịch sử và audit, không xóa cứng | FR-REG-14 |

### 3.4. `contract`: hợp đồng, gia hạn, chuyển phòng, trả phòng, gửi đồ

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/contracts/search-by-page` | St | Lọc `status`, `q`, `studentId`, khoảng ngày bắt đầu/kết thúc trong phạm vi; nhãn suy diễn/buildingId/semesterId là kế hoạch mở rộng | FR-CON-03, 04, 05 |
| GET | `/api/contracts/{id}` | S, St | Chi tiết (mục 4.5): thời hạn, cọc, nhãn, lịch sử phân phòng, yêu cầu đang chờ | FR-CON-05 |
| GET | `/api/me/contract` | S | Hợp đồng PENDING / ACTIVE hiện tại (`null` nếu không có) | FR-CON-05 |
| POST | `/api/me/contracts/search-by-page` | S | Hợp đồng của tôi; hỗ trợ cùng bộ lọc như danh sách hợp đồng | FR-CON-05 |
| POST | `/api/contracts/{id}/activate` | St | PENDING → ACTIVE, thu cọc (mục 4.6) | FR-CON-01 |
| POST | `/api/extension-requests/save-or-update` | S | Tạo/sửa yêu cầu PENDING `{id, contractId, newEndDate, reason}`; ≤ 1 yêu cầu chờ mỗi hợp đồng; sửa giữ contractId nguồn | FR-CON-06 |
| POST | `/api/extension-requests/search-by-page` | St | Khung tìm `q` trong phạm vi; lọc trạng thái nâng cao thuộc kế hoạch MVP | FR-CON-06 |
| GET | `/api/extension-requests/{id}` | S, St | Chi tiết: ngày cũ / mới, hợp đồng bị chồng (nếu có) | FR-CON-06 |
| POST | `/api/extension-requests/{id}/approve` | St | Cập nhật `endDate`; chồng hợp đồng khác → `409 CONTRACT_PERIOD_OVERLAP` | FR-CON-06 |
| POST | `/api/extension-requests/{id}/reject` | St | `{ reason }` | FR-CON-06 |
| POST | `/api/extension-requests/{id}/cancel` | S | Hủy khi còn PENDING | FR-CON-06 |
| POST | `/api/transfer-requests/save-or-update` | S | Tạo/sửa yêu cầu PENDING `{id, contractId, reason}`; cần đang ở STAY; sửa giữ contractId nguồn | FR-CON-07 |
| POST | `/api/transfer-requests/search-by-page` | St | Khung tìm `q` trong phạm vi; lọc trạng thái nâng cao thuộc kế hoạch MVP | FR-CON-07 |
| GET | `/api/transfer-requests/{id}` | S, St | Chi tiết: giường hiện tại, lý do, timeline, `allowedActions` (mục 4.7; quyền `ROOM_TRANSFER_READ`) | FR-CON-07 |
| POST | `/api/transfer-requests/{id}/approve` | St | `{ targetBedId }`: duyệt chuyển phòng (mục 4.7; quyền `ROOM_TRANSFER_APPROVE`) | FR-CON-07, 08 |
| POST | `/api/transfer-requests/{id}/reject` | St | `{ reason }`: từ chối chuyển phòng (lý do bắt buộc; quyền `ROOM_TRANSFER_APPROVE`) | FR-CON-07 |
| POST | `/api/transfer-requests/{id}/cancel` | S | Hủy khi còn PENDING (quyền `ROOM_TRANSFER_DELETE`, chỉ sinh viên chủ yêu cầu; `DELETE /api/transfer-requests/{id}` vẫn còn nhưng giao diện không dùng) | FR-CON-07 |
| GET | `/api/contracts/{id}/move-out/preview` | St | Xem trước trả phòng: công nợ, số dư cọc, tiền hoàn, kiểu kết thúc (mục 4.8) | FR-CON-09 |
| POST | `/api/contracts/{id}/move-out` | St | Làm thủ tục trả phòng (mục 4.8) | FR-CON-09, 10, 13 |
| POST | `/api/contracts/{id}/storage-records` | St | Tạm rời hè: ghi phiếu gửi đồ, đóng phân phòng (mục 4.9) | FR-CON-11 |
| POST | `/api/storage-records/search-by-page` | St | Tra cứu phiếu gửi đồ trong phạm vi được phép; lọc `q`, `returned`, `contractId`, `id`, `packageCount`, `location`, `description`, `depositedFrom`, `depositedTo`, `returnedFrom`, `returnedTo`. Các mốc ngày dùng `yyyy-MM-dd`, gồm cả hai đầu khoảng. | FR-CON-12 |
| POST | `/api/storage-records/{id}/return` | St | Đầu HK1: phân lại giường + ghi ngày nhận lại đồ (mục 4.9) | FR-CON-12 |

Cả hai danh sách hợp đồng nhận `studentId` là ID tài khoản sinh viên nguyên dương, cùng `startDateFrom`, `startDateTo`, `endDateFrom`, `endDateTo` dạng ngày ISO `yyyy-MM-dd`. Mỗi cận là tùy chọn và được tính cả ngày biên; cận dưới không được sau cận trên, nếu không trả `400 VALIDATION_FAILED`. Các bộ lọc kết hợp với `status`, `q` và phạm vi truy cập trước phân trang/đếm. Với `/me`, `studentId` không thay thế danh tính hiện tại; ID khác chỉ cho kết quả rỗng.

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/contracts/save-or-update` | St | Hồ sơ khung PENDING; tạo `{applicationId,startDate,endDate}`, sửa `{id,startDate,endDate}` | FR-CON-01 |
| DELETE | `/api/contracts/{id}` | St | Chỉ xóa PENDING chưa có phân phòng/cọc/lịch sử | FR-CON-01 |
| POST | `/api/me/extension-requests/search-by-page` | S | Yêu cầu gia hạn của tôi | FR-CON-06 |
| POST | `/api/me/transfer-requests/search-by-page` | S | Yêu cầu chuyển phòng của tôi | FR-CON-07 |
| DELETE | `/api/extension-requests/{id}` | S | Chỉ xóa yêu cầu PENDING đủ điều kiện | FR-CON-06 |
| DELETE | `/api/transfer-requests/{id}` | S | Chỉ xóa yêu cầu PENDING đủ điều kiện | FR-CON-07 |
| POST | `/api/me/storage-records/search-by-page` | S | Phiếu gửi đồ của tôi, chỉ đọc | FR-CON-12 |

### 3.5. `maintenance`: yêu cầu sửa chữa

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/maintenance-requests/save-or-update` | S, St | Tạo/sửa ticket qua multipart data/photos (mục 4.11); ID trong data. Sửa chỉ nội dung khi OPEN, giữ vị trí và ảnh | FR-MNT-01, 02 |
| POST | `/api/maintenance-requests/search-by-page` | S, St, T | Sinh viên: ticket được phép theo người tạo/phòng hiện tại. Staff: đơn vị mình. KTV: ticket được giao. Lọc `q`, `code`, `description`, `status`, `severity`, `category` trong phạm vi được phép | FR-MNT-04, 08 |
| GET | `/api/maintenance-requests/{id}` | S, St, T | Chi tiết, ảnh, ghi chú tiến độ, timeline, `allowedActions` | FR-MNT-08 |
| GET | `/api/maintenance-requests/{id}/photos/{photoId}` | S, St, T | Ảnh (kiểm tra quyền như chi tiết) | FR-MNT-01 |
| POST | `/api/maintenance-requests/{id}/assign` | St | OPEN → ASSIGNED, `{ technicianId }`; KTV phải cùng đơn vị → nếu không: `409 TECHNICIAN_OUT_OF_UNIT` | FR-MNT-03 |
| POST | `/api/maintenance-requests/{id}/reject` | St | OPEN → REJECTED, `{ reason }` | FR-MNT-03 |
| POST | `/api/maintenance-requests/{id}/cancel` | S | OPEN → CANCELLED (người tạo) | FR-MNT-03 |
| POST | `/api/maintenance-requests/{id}/start` | T | ASSIGNED → IN_PROGRESS | FR-MNT-04 |
| POST | `/api/maintenance-requests/{id}/notes` | T | Ghi chú tiến độ `{ note }`; 201 | FR-MNT-04 |
| POST | `/api/maintenance-requests/{id}/resolve` | T | IN_PROGRESS → RESOLVED, `{ note }` | FR-MNT-04 |
| POST | `/api/maintenance-requests/{id}/accept` | S, St | RESOLVED → CLOSED. Sinh viên: người tạo. Staff: ticket do Staff tạo (khu vực chung hoặc phòng), hoặc nghiệm thu thay khi sinh viên tạo đã trả phòng (khi đó bắt buộc `{ reason }`) | FR-MNT-05, 07 |
| POST | `/api/maintenance-requests/{id}/reopen` | S, St | RESOLVED → IN_PROGRESS, `{ reason }` (không chấp nhận nghiệm thu) | FR-MNT-05 |
| GET | `/api/maintenance-requests/{id}/chargeable-students` | St | Sinh viên đang ở trong phòng lúc tạo ticket (ứng viên chịu trừ cọc), mục 4.12 | FR-MNT-10 |
| POST | `/api/maintenance-requests/{id}/conclude` | St | Ticket của phòng đã CLOSED: kết luận nguyên nhân, chi phí; `MISUSE` thì trừ cọc (mục 4.12) | FR-MNT-09, 10 |

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| DELETE | `/api/maintenance-requests/{id}` | S, St | Hủy ticket OPEN theo quyền/người tạo; giữ ảnh và lịch sử | FR-MNT-03 |

### 3.6. `billing`: điện nước, hóa đơn, tiền cọc, công nợ

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/utility-rates/search-by-page` | St | Lọc `meterType`, `unitPrice`, `effectiveFromFrom`, `effectiveFromTo`; các cận ngày bao gồm | FR-BIL-01 |
| POST | `/api/utility-rates/save-or-update` | St | Tạo/sửa đơn giá: `{id, meterType, unitPrice, effectiveFrom}`; trùng loại/ngày trả 409 RATE_EXISTS. Tạo mới cần `effectiveFrom` ≥ hôm nay (400 VALIDATION_FAILED). Chỉ sửa bản tương lai đủ điều kiện; không ghi đè giá đã hiệu lực | FR-BIL-01 |
| POST | `/api/utility-readings/search-by-page` | St | Khung tra cứu `q`, `billingMonth` tùy chọn, có startReading/endReading và trạng thái đã lập hóa đơn; bảng nhập hàng loạt theo tòa thuộc kế hoạch MVP | FR-BIL-02 |
| POST | `/api/utility-readings/save-or-update` | St | Lưu một bản ghi bằng ID trong body (mục 4.13); không phải import hàng loạt. Khi sửa giữ phòng/loại/kỳ | FR-BIL-02 |
| POST | `/api/utility-readings/{id}/meter-replacement` | St | **Chưa phát hành.** Endpoint riêng theo thiết kế dùng `{ oldMeterFinalReading, newMeterStartReading, reason }`. Hiện `save-or-update` ghi thay công tơ trong một bản chỉ số với `oldMeterFinal`, `newMeterStart`, `replacementReason` | FR-BIL-03 |
| GET | `/api/invoices/room-fee/preview` | St | **Chưa phát hành.** `semesterId`, `buildingId?`: số sinh viên sẽ phát hành, số đã có hóa đơn, tổng tiền | FR-BIL-05, 06 |
| POST | `/api/invoices/issue-room-fee` | St | Phát hành phí phòng theo học kỳ | FR-BIL-05, 06, 07 |
| GET | `/api/invoices/utility/preview` | St | **Chưa phát hành.** `billingMonth`, `buildingId?`: số phòng sẽ phát hành, đã phát hành, tổng tiền; `roomsMissingReading` và `roomsWithoutLeader` dạng `[{ id, code }]` để hiện cảnh báo trước khi phát hành | FR-BIL-04, 06 |
| POST | `/api/invoices/issue-utility` | St | Phát hành điện nước theo phòng cho mọi phòng có người ở trong tháng lập hóa đơn | FR-BIL-04, 06, 07 |
| POST | `/api/invoices/search-by-page` | St | Lọc `type`, `status`, `q`, `billingMonth`, `totalAmountMin`, `totalAmountMax`, `dueDateFrom`, `dueDateTo` trong phạm vi; các cận bao gồm | FR-BIL-08, 11 |
| GET | `/api/invoices/{id}` | S, St | Chi tiết, các dòng, `allowedActions`. Sinh viên: hóa đơn phí phòng của mình, hóa đơn điện nước của phòng mình đang ở hoặc đã ở trong tháng đó. Staff: điện nước theo đơn vị phòng, phí phòng theo học kỳ hóa đơn và lịch sử ở hoặc đơn nguyện vọng APPROVED/ASSIGNED trong đợt của học kỳ (`STAFF_UNIT_SCOPE`; đơn DRAFT/REJECTED/CANCELLED không gắn sinh viên vào đơn vị); ngoài scope trả 404 | FR-BIL-04, 10 |
| POST | `/api/me/invoices/search-by-page` | S | Hóa đơn của tôi và của phòng tôi; lọc `type`, `status`, `q`, `billingMonth`, `totalAmountMin`, `totalAmountMax`, `dueDateFrom`, `dueDateTo` | FR-BIL-10 |
| POST | `/api/invoices/{id}/confirm-payment` | St | UNPAID → PAID (mục 4.15); bắt buộc thuộc đơn vị ghi của Staff (`isInStaffUnit`), quyền tổng hợp không mở rộng ghi tài chính, ngoài scope trả 404 | FR-BIL-08 |
| POST | `/api/invoices/{id}/adjustments` | St | Thêm dòng điều chỉnh vào hóa đơn **UNPAID, nguồn ISSUED** này cho một hóa đơn đã PAID trước đó **cùng loại và cùng sinh viên (phí phòng) / cùng phòng (điện nước)**: `{ adjustsInvoiceId, amount (âm / dương, ≠ 0), reason (≤ 500 ký tự) }`. Cần `INVOICE_UPDATE` và đúng phạm vi ghi (quyền tổng hợp không mở rộng ghi; ngoài phạm vi trả 404). Khóa hai hóa đơn theo id tăng dần rồi ghi dòng `ADJUSTMENT` (`adjusts_invoice_id`, `note` = lý do), cập nhật tổng và ghi `audit_log` (`INVOICE_ADJUST`) trong một transaction; hóa đơn đã thanh toán không bị sửa. Hóa đơn đích đã thanh toán → `409 INVOICE_ALREADY_PAID`; hóa đơn nguồn không PAID, khác loại / chủ, trùng hóa đơn đích hoặc đích là hóa đơn tạo tay → `409 ADJUSTMENT_INVALID`; tổng sau điều chỉnh < 0 → `409 ADJUSTMENT_INVALID`, `details: { totalAfter }`; `amount = 0` hoặc lý do trống → 400. Trả chi tiết hóa đơn sau điều chỉnh | FR-BIL-12 |
| GET | `/api/contracts/{id}/deposit-balance` | S, St | Sổ cọc: mức cọc, số dư, số cần bù, hạn bù, quá hạn (mục 4.16) | FR-BIL-09, 10 |
| GET | `/api/contracts/{id}/deposit-transactions` | S, St | Lịch sử giao dịch sổ cọc của hợp đồng | FR-BIL-09, 10 |
| POST | `/api/contracts/{id}/deposit-topup` | St | Xác nhận sinh viên nộp bù cọc. Chỉ dùng khi hợp đồng ACTIVE **và còn thiếu cọc**: `topupNeeded = 0` → `409 NO_TOPUP_REQUIRED`, `amount > topupNeeded` → `409 TOPUP_EXCEEDS_REQUIRED` (mục 5.7) | FR-BIL-09, 12 |
| POST | `/api/contracts/{id}/deposit-refund` | St | Hoàn trả tiền cọc khi hợp đồng EXPIRED/TERMINATED **đã qua trả phòng**: thiếu `move_out_record` hoặc `refund_amount ≤ 0` → `409 INVALID_STATE_TRANSITION`; `amount` phải bằng số dư và `refund_amount` đã chốt; `amount ≤ balance` (ngược lại `409 REFUND_EXCEEDS_BALANCE`) và mỗi hợp đồng chỉ hoàn một lần | FR-BIL-13 |
| POST | `/api/debts/students/search-by-page` | St | Công nợ theo sinh viên còn nợ: `unpaidRoomFee`, `unpaidInvoiceCount`, `oldestDueDate`, `overdue`, `topupNeeded` (bù cọc khi hợp đồng ACTIVE), `depositDebt` (số dư cọc âm sau trả phòng), `totalDebt`. Lọc `semesterId` (hóa đơn của kỳ và hợp đồng có phân phòng giao với kỳ), `buildingId` (sinh viên có lịch sử ở tòa; kết hợp kỳ thì trong kỳ), `status` (sinh viên có hợp đồng ở trạng thái đã chọn), `q` (mã hoặc họ tên). Sắp xếp `studentCode`, `fullName`, `unpaidRoomFee`, `unpaidInvoiceCount`, `oldestDueDate`, `topupNeeded`, `depositDebt`, `totalDebt`; mặc định `totalDebt,desc`. Cần `INVOICE_READ` và `DEPOSIT_READ`; Staff chỉ thấy đơn vị mình (hóa đơn theo `STAFF_UNIT_SCOPE`, cọc theo đơn vị nguyện vọng), quyền tổng hợp thấy mọi đơn vị | FR-BIL-11, FR-CON-10 |
| POST | `/api/debts/rooms/search-by-page` | St | Công nợ điện nước theo phòng: `buildingCode`, `roomCode`, `unpaidUtility`, `unpaidInvoiceCount`, `oldestDueDate`, `overdue`. Lọc `billingMonth`, `buildingId`, `q` (mã phòng). Sắp xếp `buildingCode`, `roomCode`, `unpaidUtility`, `unpaidInvoiceCount`, `oldestDueDate`; mặc định `unpaidUtility,desc`. Cần `INVOICE_READ`; Staff chỉ thấy phòng thuộc đơn vị mình | FR-BIL-11 |
| POST | `/api/debts/export?kind=STUDENT\|ROOM` | St | Xuất `.xlsx` theo đúng bộ lọc, phạm vi và quyền của hai API trên (body là `SearchRequest`; `kind` sai → 400 `VALIDATION_FAILED`). Tối đa 5.000 dòng, vượt thì 400 và yêu cầu lọc hẹp hơn. Định dạng ở mục 7.2 | FR-BIL-11 |
| POST | `/api/me/debts/search-by-page` | S | **Chưa phát hành.** Công nợ của tôi (kể cả sau khi đã trả phòng) | FR-CON-10 |

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| GET | `/api/utility-readings/{id}` | St | Chi tiết chỉ số trong phạm vi | FR-BIL-02 |
| DELETE | `/api/utility-readings/{id}` | St | Không xóa chỉ số đã khóa hoặc có kỳ sau | FR-BIL-02 |
| DELETE | `/api/utility-rates/{id}` | St | Chỉ xóa bản giá tương lai đủ điều kiện | FR-BIL-01 |
| POST | `/api/invoices/save-or-update` | St | Hồ sơ khung UNPAID; tạo có loại/đối tượng/kỳ, sửa chỉ tổng tiền/hạn đóng | FR-BIL-08 |
| DELETE | `/api/invoices/{id}` | St | Chỉ xóa UNPAID chưa có dòng chi tiết/lịch sử | FR-BIL-08 |
| POST | `/api/deposit-balances/search-by-page` | St | Sổ cọc toàn đơn vị đã lọc phạm vi, chỉ đọc (mục 4.16); sắp xếp `topupOverdue,desc` để lập danh sách cần nhắc bù cọc quá hạn | FR-BIL-09, 13 |
| POST | `/api/me/deposit-balances/search-by-page` | S | Sổ cọc hợp đồng của tôi, chỉ đọc | FR-BIL-10 |

### 3.7. `notification`: thông báo, dashboard, hộp việc chờ

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| POST | `/api/notifications/search-by-page` | \* | Hộp thư của tôi (`v_user_notification`), mới nhất trước; lọc `unread`, `from`, `to` | FR-NOT-03 |
| GET | `/api/notifications/unread-count` | \* | `{ count }`; frontend gọi lại mỗi 60 giây và khi đổi trang | FR-NOT-03 |
| POST | `/api/notifications/{id}/read` | \* | Đánh dấu đã đọc; 204 (gọi lại không lỗi) | FR-NOT-03 |
| POST | `/api/notifications/read-all` | \* | 204 | FR-NOT-03 |
| POST | `/api/notifications/save-or-update` | St | Tạo/sửa thông báo thủ công: `{id, scope, unitId, buildingId, floor, roomId, title, body}`. Khi sửa giữ phạm vi và chỉ cho người tạo đủ quyền; mục 4.17 | FR-NOT-01, 02 |
| POST | `/api/notifications/published/search-by-page` | St | Thông báo do Staff đơn vị mình đăng (cả loại `ROOM`) | FR-NOT-01 |
| GET | `/api/staff/dashboard` | St | Số liệu dashboard KPI cho nhân viên (mục 4.18); `managementUnitId` chỉ dùng khi có quyền tổng hợp, bỏ trống = toàn KTX | FR-NOT-05, 06 |
| POST | `/api/pending-items/search-by-page` | St | Hộp "Yêu cầu chờ xử lý" (UI mục 22A): đơn SUBMITTED, gia hạn, chuyển phòng, lựa chọn hè PENDING, hợp đồng PENDING chờ kích hoạt. Lọc `type`; trả `{ type, entityId, student, submittedAt }` | UI 22A |

| Method | Path | Vai trò | Mô tả | FR |
|---|---|---|---|---|
| GET | `/api/notifications/published/{id}` | St | Chi tiết thông báo đã đăng trong phạm vi | FR-NOT-01 |
| DELETE | `/api/notifications/{id}` | St | Chỉ xóa thông báo thủ công được phép; giữ kiểm tra người tạo/phạm vi | FR-NOT-01 |

---


## 4. Schema chi tiết

Chỉ ghi những endpoint có logic hoặc dữ liệu phức tạp. Các endpoint CRUD đơn giản dùng đúng trường của bảng tương ứng trong CSDL (đổi sang `camelCase`).

### 4.1. Người dùng hiện tại và mật khẩu tạm

**Keycloak là chế độ mặc định:** `/me` giữ schema hồ sơ bên dưới; mật khẩu tạm giữ schema `{ userId, temporaryPassword }`. JSON username/password, CSRF và change-password bên dưới là hợp đồng lịch sử v0.5, không còn endpoint tương ứng trong ứng dụng hiện tại. Đổi mật khẩu ở Keycloak không bị giới hạn 72 byte của BCrypt cũ. JWT phát hành trước thay đổi trực tiếp ngoài DMS có thể còn hiệu lực tối đa 5 phút.

`POST /api/auth/login`

```json
{ "username": "2251060001", "password": "********" }
```

200 trả `Me` (giống `GET /api/auth/me`):

```json
{
  "id": 501,
  "username": "2251060001",
  "fullName": "Nguyễn Văn A",
  "role": "STUDENT",
  "managementUnit": null,
  "crossUnitAccess": false,
  "mustChangePassword": true,
  "student": { "studentCode": "2251060001", "gender": "M", "isRoomLeader": false, "hasActiveContract": false }
}
```

- Sai tên hoặc mật khẩu: `401 INVALID_CREDENTIALS` (không phân biệt sai tên hay sai mật khẩu). `details.remainingAttempts` khi còn ≤ 2 lần.
- Bị khóa tạm: `403 ACCOUNT_TEMP_LOCKED`, `details.lockedUntil`. Bị Admin khóa: `403 ACCOUNT_LOCKED`.
- Với Staff / KTV: `managementUnit` là `UnitRef`, `student` là `null`.
- Request JSON thiếu/sai trường hoặc gửi thêm `role`/trường lạ trả `400 VALIDATION_FAILED`. Filter Spring Security nhận login, chạy strategy đổi session ID/xoay CSRF rồi lưu context; không nhận quyền do client tự khai báo.
- `GET /api/auth/me` trả `401 UNAUTHENTICATED` khi không có/hết phiên, `401 SESSION_REVOKED` khi phiên bản bảo mật thay đổi, `403 ACCOUNT_LOCKED` nếu tài khoản bị khóa. Sau thu hồi vật lý, lỗi có thể là `UNAUTHENTICATED`; client xử lý cả hai bằng đăng nhập lại.

`POST /api/auth/change-password`:

```json
{ "currentPassword": "********", "newPassword": "********" }
```

Thành công trả 204, thu hồi **mọi phiên kể cả phiên hiện tại**, xóa context/cookie CSRF và chuyển về đăng nhập. Mật khẩu mới có 8–64 ký tự, ít nhất một chữ ASCII và một chữ số, khác mật khẩu cũ; tổng mã hóa UTF-8 không quá 72 byte theo BCrypt. Sai mật khẩu hiện tại trả `400 WRONG_CURRENT_PASSWORD`, sai chính sách trả `400 PASSWORD_POLICY`; các lỗi này không thay đổi mật khẩu hoặc version.

`POST /api/auth/logout` không cần phiên hợp lệ nhưng luôn cần token CSRF; dùng `GET /api/auth/csrf` để lấy lại token trước logout. Spring Security dọn phiên và trả 204; việc gọi lặp không khôi phục hoặc tạo phiên đăng nhập.

Đặt lại mật khẩu (`/api/students/{id}/reset-password`, `/api/admin/users/{id}/reset-password`) và tạo tài khoản (`POST /api/admin/users/save-or-update`) trả:

```json
{ "userId": 501, "temporaryPassword": "Kt7mQ2vx" }
```

Mật khẩu tạm sinh ngẫu nhiên, **chỉ trả một lần** trong response này, không lưu dạng rõ, không ghi log; tài khoản bật `mustChangePassword`. Reset xóa khóa tạm/bộ đếm sai, thu hồi mọi phiên cũ, không tự mở khóa do Admin. Staff chỉ reset sinh viên có hồ sơ thật và có đơn trong đợt `openAt <= hiện tại <= closeAt` hoặc phân phòng `endedAt = null` tại đơn vị mình; lịch sử hết hiệu lực/quyền đọc liên đơn vị không đủ quyền reset. Ngoài phạm vi trả 404. Admin reset được mọi tài khoản; người được reset phải đăng nhập bằng mật khẩu tạm rồi đổi.

Quên mật khẩu được xử lý qua người quản lý có quyền; chưa có endpoint tự đăng ký hoặc gửi email reset. Bootstrap Admin mặc định tắt và yêu cầu mật khẩu do người triển khai cung cấp, không có tài khoản/mật khẩu demo tự tạo. FR-ACC-05 đã có import Excel hai bước tại mục 4.10. Staff chỉ sửa thông tin hồ sơ được phép trong đơn vị, không đổi mã SV/họ tên/giới tính của sinh viên.

### 4.2. Tạo đợt đăng ký

`POST /api/registration-periods/save-or-update`

```json
{
  "semesterId": 7,
  "kind": "REGULAR",
  "name": "Đăng ký ở KTX HK1 2026-2027",
  "openAt": "2026-08-01T08:00:00+07:00",
  "closeAt": "2026-08-15T17:00:00+07:00",
  "unitIds": [1, 2],
  "quotas": [ { "buildingId": 1, "quota": 120 }, { "buildingId": 2, "quota": 80 } ]
}
```

- `closeAt > openAt`; `unitIds` khác rỗng; Staff không có quyền tổng hợp chỉ được ghi đơn vị mình → nếu không: `403 FORBIDDEN`. `quotas[].buildingId` phải thuộc các đơn vị trong `unitIds`.
- `kind = SUMMER`: `semesterId` phải là học kỳ hè; không có `quotas`.

### 4.3. Đơn đăng ký

`POST /api/applications/save-or-update` (ID trống tạo mới; có ID sửa DRAFT)

```json
{
  "periodId": 12,
  "preferredUnitId": 1,
  "preferredRoomTypeId": 3,
  "priorityCategoryIds": [2, 5],
  "note": "Ở xa, nhà ở Lào Cai"
}
```

Lỗi: `409 PERIOD_NOT_OPEN`, `409 APPLICATION_EXISTS` (đã có đơn trong đợt), `409 CONTRACT_EXISTS` (đang có hợp đồng PENDING / ACTIVE, FR-REG-03), `400 UNIT_NOT_IN_PERIOD`.

`GET /api/applications/{id}`:

```json
{
  "id": 88,
  "status": "ASSIGNED",
  "student": { "id": 501, "studentCode": "2251060001", "fullName": "Nguyễn Văn A", "gender": "M" },
  "period": { "id": 12, "name": "Đăng ký ở KTX HK1 2026-2027", "semesterId": 7 },
  "preferredUnit": { "id": 1, "code": "K1", "name": "Ký túc xá K1" },
  "preferredRoomType": { "id": 3, "name": "Phòng 6 giường" },
  "priorities": [
    { "categoryId": 2, "name": "Năm nhất", "weight": 30, "verified": true, "verifiedBy": 31, "verifiedByName": "Trần Thị B", "verifiedAt": "2026-08-02T11:00:00+07:00", "note": "Đã đối chiếu giấy xác nhận" },
    { "categoryId": 5, "name": "Ở xa", "weight": 20, "verified": null, "verifiedBy": null, "verifiedByName": null, "verifiedAt": null, "note": null }
  ],
  "priorityScore": 50,
  "note": "Ở xa, nhà ở Lào Cai",
  "rejectReason": null,
  "submittedAt": "2026-08-02T10:15:00+07:00",
  "hold": {
    "assignmentId": 940,
    "bed": { "id": 1532, "code": "K1-A101-03", "roomId": 210, "roomCode": "A101", "buildingId": 1, "buildingCode": "K1", "floor": 1, "unitId": 1 },
    "contractId": 377,
    "contractCode": "HD-2026-0377",
    "activationDeadline": "2026-08-27T10:20:00+07:00"
  },
  "allowedActions": ["release-hold"],
  "timeline": [ ]
}
```

Sinh viên xem đơn của mình nhận `weight: null` ở mọi phần tử `priorities`; Staff/ADMIN nhận trọng số thật.

- `priorityScore`: tổng trọng số các diện chưa bị xác nhận "không đúng" (`verified != false`).
- `hold` chỉ có khi `ASSIGNED`.

### 4.4. Giường trống và phân giường

`GET /api/beds/available` trả danh sách phòng và giường đủ điều kiện cho split view (UI 14.2, 15), gom theo phòng, đã lọc: đơn vị của Staff, giới tính sinh viên, phòng `ACTIVE`, giường `ACTIVE`, không có phân phòng hiệu lực. Phòng đúng loại mong muốn xếp trước.

Tham số query:
- Bắt buộc truyền **đúng một trong** `applicationId` hoặc `transferRequestId`; thiếu cả hai hoặc truyền cả hai trả `400 VALIDATION_FAILED` (thông báo: "Truyền đúng một trong applicationId hoặc transferRequestId").
- Bộ lọc bổ sung tùy chọn: `buildingId`, `roomTypeId`.
- `storageRecordId` chưa làm (FR-CON-12 ngoài phạm vi).

Quy tắc kiểm tra nguồn:
- Nguồn đơn đăng ký (`applicationId`): đơn phải ở trạng thái `APPROVED`; chưa `APPROVED` (hoặc đã phân phòng) trả `409 INVALID_STATE_TRANSITION`. Đơn thuộc đơn vị ngoài phạm vi Staff trả `404 NOT_FOUND`.
- Nguồn chuyển phòng (`transferRequestId`): yêu cầu phải ở trạng thái `PENDING`; đã duyệt hoặc đã hủy trả `409 INVALID_STATE_TRANSITION`. Giường đích chỉ lấy cùng đơn vị với giường hiện tại (BR-05) và tự động loại bỏ giường hiện tại của sinh viên (`freeBeds` không chứa giường hiện tại). Yêu cầu thuộc đơn vị ngoài phạm vi Staff trả `404 NOT_FOUND`.

JSON mẫu:

```json
[
  {
    "room": {
      "id": 210,
      "code": "A101",
      "buildingId": 1,
      "buildingCode": "K1",
      "floor": 1,
      "roomType": { "id": 3, "name": "Phòng 6 giường" },
      "gender": "M",
      "priceMain": 1200000
    },
    "matchesPreferredType": true,
    "freeBeds": [
      { "id": 1532, "code": "03" },
      { "id": 1535, "code": "06" }
    ],
    "activeBeds": 6,
    "occupiedCount": 3,
    "heldCount": 1
  }
]
```

*Ghi chú định dạng:*
- `room` có thêm `buildingId` và `priceMain`; mỗi phòng có thêm `activeBeds` (tổng số giường `ACTIVE` của phòng).
- `freeBeds[].code` chỉ là mã ngắn của giường trong phòng (`"03"`), không phải mã đầy đủ. Mã hiển thị đầy đủ do frontend tự ghép từ `${buildingCode}-${room.code}-${code}` (ví dụ: `K1-A101-03`).

`POST /api/applications/{id}/assign`

```json
{ "bedId": 1532 }
```

Một transaction (SAD 6.2): khóa giường, khóa sinh viên, kiểm tra lại, tạo phân phòng `HOLD` (chụp đơn giá), tạo hợp đồng `PENDING` (`activationDeadline` = bây giờ + cấu hình `contract.activation_days`), đơn → `ASSIGNED`. 200 trả chi tiết đơn như 4.3.

| Lỗi | Khi |
|---|---|
| `409 BED_TAKEN` | Giường vừa bị chiếm (kể cả do request đồng thời, bắt từ `ux_assignment_open_bed`). `details: { bedId, bedCode }` |
| `409 BED_NOT_AVAILABLE` | Giường / phòng không `ACTIVE`. `details: { bedCode, bedStatus, roomStatus }` |
| `409 GENDER_MISMATCH` | Giới tính phòng khác sinh viên |
| `404 NOT_FOUND` | Giường thuộc đơn vị khác (Staff ngoài phạm vi) |
| `409 BED_UNIT_MISMATCH` | Giường không thuộc đơn vị nguyện vọng của đơn, áp dụng cả với ADMIN. `details: { bedId, managementUnitId }` |
| `409 STUDENT_ALREADY_ASSIGNED` | Sinh viên đã có phân phòng hiệu lực (gửi lặp) |
| `409 INVALID_STATE_TRANSITION` | Đơn không còn `APPROVED` |

Frontend gặp `BED_TAKEN` thì refetch danh sách giường và giữ nguyên split view (UI 14.2).

`POST /api/applications/{id}/assign-contract`

Dùng cho màn Hợp đồng (Admin/Staff): nhập một lần rồi các màn Phòng, Tiền cọc, Hóa đơn tự cập nhật theo dữ liệu phân phòng và sổ cọc.

```json
{ "bedId": 1532, "startDate": "2027-01-25", "endDate": "2027-06-13", "priceMain": 1500000, "priceSummer": 750000,
  "activate": true, "depositAmount": 2000000, "paymentMethod": "CASH", "paperContractSigned": true, "note": "Miễn giảm theo quyết định ..." }
```

- Một transaction: giữ giường `HOLD` (như `/assign`), tạo hợp đồng `PENDING`, rồi nếu `activate = true` thì thu cọc và chuyển `HOLD` sang `STAY`, hợp đồng `ACTIVE`. Lỗi ở bước nào cũng hoàn tác toàn bộ.
- `startDate`, `endDate` để trống thì lấy theo học kỳ của đợt (phải gửi cả hai hoặc không gửi). `priceMain`, `priceSummer` để trống thì lấy đơn giá loại phòng; số gửi lên chỉ lưu vào dòng phân phòng của hợp đồng này, bảng giá của loại phòng không đổi.
- Khi `activate = true`: bắt buộc `depositAmount > 0`, `paymentMethod`, `paperContractSigned = true`. `depositAmount` được chốt làm mức cọc riêng (`deposit_required`) của hợp đồng, không bắt buộc bằng mức cọc của tòa; mức của tòa không đổi. Quyền cần cả `ROOM_APPLICATION_UPDATE` và `CONTRACT_UPDATE`.
- Lỗi giống `/assign` và `/contracts/{id}/activate` (trừ `DEPOSIT_AMOUNT_MISMATCH` không áp dụng). Trả chi tiết đơn như `/assign`.

### 4.5. Chi tiết hợp đồng

`GET /api/contracts/{id}`

```json
{
  "id": 377,
  "code": "HD-2026-0377",
  "status": "ACTIVE",
  "labels": ["EXPIRING"],
  "daysRemaining": 12,
  "student": { "id": 501, "studentCode": "2251060001", "fullName": "Nguyễn Văn A", "gender": "M" },
  "startDate": "2026-08-20",
  "endDate": "2027-06-30",
  "activationDeadline": "2026-08-27T10:20:00+07:00",
  "activatedAt": "2026-08-21T09:00:00+07:00",
  "activatedBy": { "id": 31, "fullName": "Trần Thị B", "username": "staff.k1.b" },
  "deposit": { "required": 1000000, "balance": 950000, "topUpRequired": 50000, "topUpOverdue": false },
  "currentAssignment": {
    "id": 940, "kind": "STAY",
    "bed": { "id": 1532, "code": "K1-A101-03", "roomId": 210, "roomCode": "A101", "buildingId": 1, "buildingCode": "K1", "floor": 1, "unitId": 1 },
    "startedAt": "2026-08-18T10:20:00+07:00", "stayStartedAt": "2026-08-21T09:00:00+07:00",
    "priceMain": 1800000, "priceSummer": 900000
  },
  "assignments": [ ],
  "pendingRequests": { "extensionRequestId": null, "transferRequestId": null, "summerChoiceId": null },
  "openStorageRecordId": null,
  "moveOut": null,
  "allowedActions": ["move-out", "create-extension-request", "create-transfer-request"],
  "timeline": [ ]
}
```

- `labels` (tính, không lưu, BR-08): `EXPIRING`, `OVERDUE_MOVE_OUT`, `SUMMER_LEAVE`.
- `deposit` lấy từ `v_deposit_balance`. `topUpRequired` chỉ khác 0 khi `ACTIVE`.
- `assignments`: toàn bộ lịch sử phân phòng (mới nhất trước), mỗi dòng có `bed`, `kind`, `startedAt`, `endedAt`, `endReason`, đơn giá.

### 4.6. Kích hoạt hợp đồng

`POST /api/contracts/{id}/activate`

```json
{ "paperContractSigned": true, "depositAmount": 1000000, "paymentMethod": "CASH", "note": null }
```

- `depositAmount` phải **bằng** mức cọc của tòa (frontend điền sẵn từ `deposit.required` của chi tiết hợp đồng PENDING) → nếu khác: `400 DEPOSIT_AMOUNT_MISMATCH`, `details: { required }`.
- `paperContractSigned` phải `true` → nếu không: `400 VALIDATION_FAILED`.
- Một transaction: ghi giao dịch `DEPOSIT`, hợp đồng → `ACTIVE`, phân phòng `HOLD → STAY` trên cùng dòng.
- Quá hạn kích hoạt (job chưa kịp hủy): `409 CONTRACT_ACTIVATION_EXPIRED`. Đã bị hủy: `409 CONTRACT_AUTO_CANCELLED`.

### 4.7. Chuyển phòng

Chi tiết yêu cầu chuyển phòng được xem qua `GET /api/transfer-requests/{id}` (quyền `ROOM_TRANSFER_READ`). Các endpoint xử lý gồm:
- Duyệt chuyển phòng: `POST /api/transfer-requests/{id}/approve` (quyền `ROOM_TRANSFER_APPROVE`), body `{ targetBedId }`.
- Từ chối chuyển phòng: `POST /api/transfer-requests/{id}/reject` (quyền `ROOM_TRANSFER_APPROVE`), body `{ reason }`.
- Hủy yêu cầu chuyển phòng: `POST /api/transfer-requests/{id}/cancel` (quyền `ROOM_TRANSFER_DELETE`, chỉ sinh viên chủ yêu cầu khi còn `PENDING`).

Response chi tiết `TransferDetail` (trả về khi xem chi tiết hoặc sau khi duyệt/từ chối/hủy):

```json
{
  "id": 12,
  "contractId": 377,
  "contractCode": "HD-2026-0377",
  "studentId": 501,
  "studentCode": "2251060001",
  "studentName": "Nguyễn Văn A",
  "reason": "Muốn chuyển sang tầng 2 gần bạn",
  "status": "APPROVED",
  "targetBedId": 1610,
  "decidedBy": 31,
  "decidedAt": "2026-10-15T14:30:00+07:00",
  "decisionReason": null,
  "createdAt": "2026-10-12T09:00:00+07:00",
  "currentBed": {
    "assignmentId": 940,
    "studentId": 501,
    "contractId": 377,
    "kind": "STAY",
    "bedId": 1532,
    "bedCode": "03",
    "roomId": 210,
    "roomCode": "A101",
    "buildingId": 1,
    "buildingCode": "K1",
    "managementUnitId": 1
  },
  "allowedActions": [],
  "timeline": [
    {
      "fromStatus": null,
      "toStatus": "PENDING",
      "actorId": 501,
      "reason": "Muốn chuyển sang tầng 2 gần bạn",
      "at": "2026-10-12T09:00:00+07:00"
    },
    {
      "fromStatus": "PENDING",
      "toStatus": "APPROVED",
      "actorId": 31,
      "reason": null,
      "at": "2026-10-15T14:30:00+07:00"
    }
  ]
}
```

*Quy trình và cơ chế xử lý (SAD 6.2):*
- Duyệt chuyển phòng thực hiện trong **một transaction**:
  1. Khóa giường nguồn và giường đích theo thứ tự `bed_id` tăng dần trong `BedOccupancyService` (chống deadlock AT-02, AT-03).
  2. Khóa sinh viên (`student_profile`) và kiểm tra lại điều kiện chỗ ở hiện tại (`STAY`).
  3. Kiểm tra tính hợp lệ của giường đích: giường `ACTIVE`, phòng `ACTIVE`, cùng giới tính sinh viên, cùng đơn vị quản lý với giường hiện tại (BR-05); nếu trùng giường hiện tại trả `409 SAME_BED`.
  4. Đóng phân phòng cũ (`endReason = 'TRANSFER'`), mở phân phòng `STAY` mới với đơn giá chụp từ loại phòng mới. Nếu sinh viên đang là trưởng phòng cũ thì tự động gỡ trưởng phòng và ghi audit log (`ROOM_LEADER_CHANGE`, `actorId = null`).
  5. Cập nhật yêu cầu chuyển phòng có điều kiện: `UPDATE room_transfer_request SET status='APPROVED', target_bed_id=?, decided_by=?, decided_at=CURRENT_TIMESTAMP WHERE id=? AND status='PENDING'`.
  6. Ghi lịch sử trạng thái vào `status_history` (`entity_type = 'TRANSFER'`).
- Xử lý lỗi và đồng thời:
  - Nếu yêu cầu đã rời `PENDING` giữa lúc đọc và lúc cập nhật (ví dụ sinh viên đã hủy hoặc một lượt duyệt khác đã xử lý): trả `409 INVALID_STATE_TRANSITION` (`currentStatus`), đồng thời toàn bộ giao dịch chuyển giường bị hoàn tác (rollback).
  - Hai lượt duyệt đồng thời trên cùng yêu cầu hoặc cùng giường đích: lượt sau nhận `409 CONCURRENT_UPDATE` hoặc `409 INVALID_STATE_TRANSITION`.
  - `reject`: từ chối yêu cầu bắt buộc có lý do `{ reason }` trong body; thiếu lý do hoặc chuỗi rỗng trả `400 VALIDATION_FAILED`.

### 4.8. Trả phòng

`GET /api/contracts/{id}/move-out/preview?moveOutDate=2027-06-30`

```json
{
  "endStatus": "EXPIRED",
  "depositBalance": 950000,
  "refundAmount": 950000,
  "negativeBalanceDebt": 0,
  "unpaidRoomFeeInvoices": [ { "id": 4410, "code": "HP-2027-0410", "amount": 1800000, "dueDate": "2027-01-20" } ],
  "unpaidRoomUtilityInvoices": [ { "id": 5120, "code": "DN-2027-0120", "amount": 420000 } ],
  "unsettledTickets": [
    { "id": 1024, "code": "TK-1024", "status": "RESOLVED", "concluded": false },
    { "id": 1031, "code": "TK-1031", "status": "CLOSED", "concluded": false }
  ],
  "isRoomLeader": true
}
```

- `endStatus`: `EXPIRED` nếu `moveOutDate ≥ endDate`, ngược lại `TERMINATED`.
- `refundAmount = max(depositBalance, 0)`; `negativeBalanceDebt = max(−depositBalance, 0)`. Khoản bù cọc chưa nộp đã nằm trong số dư, không thành nợ riêng (BR-10).
- Hóa đơn điện nước của phòng chỉ là cảnh báo (thuộc phòng, không thuộc sinh viên).
- `unsettledTickets`: ticket **của phòng** sinh viên đang ở mà sinh viên có tên trong danh sách người ở lúc tạo ticket, chưa xử lý xong chi phí: trạng thái `OPEN` / `ASSIGNED` / `IN_PROGRESS` / `RESOLVED`, hoặc `CLOSED` nhưng chưa kết luận nguyên nhân. Mục đích: Staff kết luận trước khi chốt trả phòng để tiền hoàn đã tính khoản trừ.
- Nếu Staff vẫn trả phòng rồi mới kết luận `MISUSE`: khoản trừ ghi vào hợp đồng đã kết thúc làm số dư âm, hiện thành **nợ cọc** của sinh viên (`negativeBalanceDebt`, FR-CON-10). Biên bản trả phòng không bị sửa và không có "quá hạn bù cọc" (view chỉ tính với hợp đồng ACTIVE). Dữ liệu không lệch, chỉ là thu sau thay vì trừ trước.

`POST /api/contracts/{id}/move-out`

```json
{ "moveOutDate": "2027-06-30", "assetCondition": "DAMAGED", "assetNote": "Gãy chân ghế", "acknowledgedWarnings": true }
```

- `assetCondition = DAMAGED` bắt buộc `assetNote`. Hư hỏng tài sản phát hiện lúc trả phòng **không** tự trừ cọc; muốn trừ thì Staff tạo ticket của phòng (mục 4.11, `roomId`), xử lý và kết luận `MISUSE` trước khi trả phòng (Q-API-04).
- Có công nợ hoặc `unsettledTickets` mà `acknowledgedWarnings` khác `true` → `409 MOVE_OUT_WARNINGS_NOT_ACKNOWLEDGED` với `details` như preview. Cảnh báo không chặn trả phòng (FR-CON-10).
- Một transaction: ghi `move_out_record`, đóng phân phòng, gỡ trưởng phòng, hợp đồng → `EXPIRED` / `TERMINATED`, ghi `REFUND` nếu `refundAmount > 0`. 200 trả chi tiết hợp đồng (có `moveOut`).

### 4.9. Tạm rời hè và nhận lại giường

`POST /api/contracts/{id}/storage-records`

```json
{ "packageCount": 3, "description": "2 thùng sách, 1 vali", "location": "Kho K1 tầng 1, kệ B", "depositedAt": "2027-06-25" }
```

Điều kiện: lựa chọn hè `TEMP_LEAVE` đã `APPROVED`; hợp đồng `ACTIVE` đã gia hạn sang năm học sau. Một transaction: tạo phiếu (lưu giường cũ), đóng phân phòng (`endReason = SUMMER_LEAVE`), gỡ trưởng phòng. Lỗi: `409 SUMMER_CHOICE_NOT_APPROVED`, `409 TEMP_LEAVE_NOT_EXTENDED`, `409 STORAGE_RECORD_EXISTS`.

`POST /api/storage-records/{id}/return`

```json
{ "bedId": 1532, "returnedAt": "2027-08-20" }
```

Một transaction: chiếm giường qua `BedOccupancyService` (mở phân phòng `STAY` trực tiếp, không cần đơn mới), ghi ngày nhận lại đồ. Lỗi như 4.4.

### 4.10. Import sinh viên

`POST /api/admin/student-imports` (`multipart/form-data`): phần `file` (`.xlsx`, ≤ 5 MB) và tham số `dryRun=true|false`.

- Bước 1 `dryRun=true`: chỉ kiểm tra, không ghi gì. Bước 2 `dryRun=false` (gửi lại cùng file): tạo các dòng hợp lệ trong một transaction, bỏ qua dòng lỗi và dòng trùng. Hai bước dùng chung một kết quả:

```json
{
  "dryRun": true,
  "totalRows": 1500,
  "validRows": 1487,
  "createdRows": 0,
  "existingRows": 3,
  "errorRows": 10,
  "rows": [
    { "rowNumber": 23, "studentCode": "20230023", "result": "ERROR", "errors": [ { "column": "phone", "code": "PATTERN" } ] },
    { "rowNumber": 41, "studentCode": "20230041", "result": "EXISTS", "errors": [] }
  ]
}
```

- `rows` chỉ liệt kê dòng `ERROR` và `EXISTS` (dòng hợp lệ không liệt kê để response gọn).
- `result`: `CREATED` (bước 2), `VALID` (bước 1), `EXISTS`, `ERROR`. File sai cấu trúc (thiếu cột, không phải xlsx): `400 IMPORT_FILE_INVALID`, `details.missingColumns`.
- Response bổ sung `createdAccounts: [{id, username, temporaryPassword}]`, chỉ có phần tử khi `dryRun=false` tạo thành công. `validRows` không bao gồm dòng lỗi/đã tồn tại. Cả preview/ghi đều có `Cache-Control: no-store`; không cache hoặc ghi mật khẩu vào audit/log/storage. Giao diện giữ kết quả trong bộ nhớ và cho tải tài khoản vừa tạo một lần; mất bản tải thì reset theo FR-ACC-07.
- Không gửi `dryRun` mặc định là `true`. Khi ghi, server kiểm tra lại toàn bộ và mã đã tồn tại; cùng lô là một transaction. Keycloak lỗi làm rollback toàn lô và xóa các danh tính vừa tạo bằng transaction synchronization; không chiếm tài khoản Keycloak đã có. Thao tác ghi đồng thời với CRUD có thể trả 409; client phải kiểm tra lại, không tự retry ghi.
- Từ chối công thức/ô lỗi/boolean ở các trường nhập, sai lịch hoặc tuổi, thiếu tiêu đề, tiêu đề trùng sau chuẩn hóa, hơn 5.000 dòng có dữ liệu và archive giải nén hơn 50 MB/200 entry. Số điện thoại không bắt buộc nên có thể thiếu cột này. Dòng trống hoặc chỉ có định dạng được bỏ qua, kể cả sau dòng 5.000; `rowNumber` vẫn là số dòng Excel gốc. Ô tiêu đề trống có định dạng không được tính vào giới hạn 100 tiêu đề có nội dung. Mã SV/tài khoản cán bộ đã tồn tại đều được bỏ qua để tránh trùng username.
- Mức Could `resultFile=true` (SAD 9) **chưa triển khai**. Response hiện là JSON; không công bố file Excel báo cáo kết quả. Định dạng cột nhập ở mục 7.1.

### 4.11. Tạo ticket kèm ảnh

`POST /api/maintenance-requests/save-or-update` (`multipart/form-data`)

| Phần | Nội dung |
|---|---|
| `data` | JSON (`application/json`), có `id` tùy chọn và nội dung bên dưới; không dùng JSON body thường cho endpoint upload |
| `photos` | 0–3 file JPEG / PNG / WebP, mỗi file ≤ 5 MB (SAD 9) |

```json
{ "id": null, "category": "ELECTRIC", "severity": "MEDIUM", "description": "Bóng đèn phòng tắm không sáng", "roomId": null, "buildingId": null, "floor": null }
```

- Sinh viên: không gửi `roomId` / `buildingId` / `floor`; ticket gắn với **phòng đang ở** (lấy từ phân phòng `STAY`). Không đang ở → `409 NOT_STAYING`.
- Staff: gửi **hoặc** `roomId` (ticket của phòng, có thể kết luận trừ cọc), **hoặc** `buildingId` + `floor` (khu vực chung; vị trí cụ thể ghi trong `description`). Gửi cả hai hoặc không gửi gì → `400 TICKET_LOCATION_INVALID`. Phòng / tòa phải thuộc đơn vị mình, nếu không: 404.
- Ticket do Staff tạo thì Staff nghiệm thu (FR-MNT-05). Với ticket phòng, "người ở lúc tạo ticket" (dùng để chia trừ cọc, mục 4.12) tính như ticket do sinh viên tạo.
- Lỗi ảnh: `400 PHOTO_INVALID` (`details: { reason: COUNT \| TYPE \| SIZE, fileName }`), `500 PHOTO_UPLOAD_FAILED`.
- 200 trả chi tiết ticket ở cả nhánh tạo và sửa. Muốn sửa gửi `id` trong JSON `data`; vị trí và ảnh cũ được giữ. Upload mới thuộc luồng tạo; không thay bộ ảnh khi sửa nội dung.

### 4.12. Kết luận nguyên nhân, trừ cọc

`POST /api/maintenance-requests/{id}/conclude`

```json
{ "cause": "MISUSE", "repairCost": 150000, "chargedStudentIds": [501, 502], "note": "Vỡ kính cửa sổ do va đập; 2 bạn còn lại không ở phòng lúc xảy ra" }
```

- Chỉ ticket **của phòng** đã `CLOSED` và chưa kết luận → nếu không: `409 INVALID_STATE_TRANSITION` / `409 TICKET_ALREADY_CONCLUDED`; ticket khu vực chung → `409 COMMON_AREA_NO_CHARGE`.
- `MISUSE`: `repairCost > 0`. `WEAR`: không gửi `repairCost`, bắt buộc `note` → sai: `400 COST_INVALID`.
- `GET .../chargeable-students` trả các sinh viên có phân phòng `STAY` trong phòng **tại thời điểm tạo ticket** (`[{ student, contractId, contractStatus }]`); màn kết luận hiện danh sách này dạng checkbox, mặc định chọn hết.
- `chargedStudentIds` (chỉ với `MISUSE`): bỏ trống = chọn tất cả ứng viên. Phải là tập con **khác rỗng** của ứng viên → nếu không: `400 CHARGED_STUDENTS_INVALID`, `details: { invalidIds }`. Bỏ bớt ứng viên thì `note` bắt buộc ghi lý do → thiếu: `400 VALIDATION_FAILED` (`field = note`).
- Khoản trừ chỉ ghi cho hợp đồng đang `ACTIVE`; hợp đồng đã kết thúc (đã tất toán cọc khi trả phòng) → `409 CONTRACT_NOT_ACTIVE`, rollback cả kết luận.
- `MISUSE`: cùng transaction ghi `DEDUCTION` chia đều cho các sinh viên được chọn; phần lẻ cộng vào người cuối để tổng khớp `repairCost`; hạn bù = hôm nay + 7 ngày. Danh sách được chọn và lý do lưu vào `status_history` của ticket để truy vết. 200 trả chi tiết ticket kèm:

```json
{ "deductions": [ { "contractId": 377, "student": { "id": 501, "studentCode": "2251060001", "fullName": "Nguyễn Văn A", "gender": "M" }, "amount": 37500, "topUpDueDate": "2026-10-17" } ] }
```

- Không có sinh viên nào ở tại thời điểm tạo ticket → `409 NO_OCCUPANT_TO_CHARGE`.

### 4.13. Lưu chỉ số điện nước theo bản ghi

`POST /api/utility-readings/save-or-update`

```json
{
  "id": null,
  "roomId": 210,
  "meterType": "ELECTRIC",
  "billingMonth": "2026-10-01",
  "startReading": 1450,
  "endReading": 1532
}
```

- Một request lưu một bản ghi trong transaction. Bỏ ID để tạo, có ID để sửa; trả 200 với bản ghi sau khi lưu. Không nhận mảng `readings` theo hợp đồng nhập hàng loạt cũ.
- `startReading` tự lấy từ chỉ số cuối kỳ liền trước; kỳ đầu chưa có lịch sử cần giá trị đầu. Khi đã có lịch sử mà thiếu kỳ liền trước, không tạo kỳ mới: trả `400 VALIDATION_FAILED` với lỗi trường `billingMonth`, yêu cầu nhập đủ kỳ trước. Nếu đã có kỳ sau thì quy tắc khóa kỳ sau trả lỗi xung đột trước; tạo trùng kỳ vẫn trả lỗi trùng dữ liệu. Dữ liệu lịch sử đã có khoảng trống vẫn tuân các quy tắc sửa/xóa hiện hành và có thể tiếp tục kỳ sau nếu kỳ liền trước tồn tại.
- Khi sửa không đổi phòng, loại đồng hồ hoặc tháng nguồn. Chỉ số đã có hóa đơn trả 409 READING_LOCKED; có kỳ sau hoặc sai thay đồng hồ tiếp tục chịu kiểm tra riêng.
- Thay đồng hồ hiện ghi trên **một bản chỉ số** qua `save-or-update`: `{ oldMeterFinal, newMeterStart, replacementReason, endReading }`. Phải có đủ ba trường thay đồng hồ; khi sửa, gửi `replacementReason: ""` (và không gửi hai chỉ số) để xóa thông tin thay đồng hồ đã nhập nhầm; chỉ số chốt đồng hồ cũ không nhỏ hơn chỉ số đầu, chỉ số cuối đồng hồ mới không nhỏ hơn chỉ số bắt đầu mới. Vì vậy `endReading` có thể nhỏ hơn `startReading` khi thay đồng hồ hợp lệ. Endpoint thay đồng hồ chuyên biệt và nhập hàng loạt vẫn chưa phát hành.

### 4.14. Phát hành hóa đơn

**Kỳ thu học kỳ (05/11/2026):** response danh sách và chi tiết hóa đơn của ROOM_FEE trả kèm tên/loại/năm học từ `semesterId` đã liên kết; ví dụ `{ "semesterId": 7, "semesterName": "Học kỳ 1", "semesterType": "HK1", "academicYear": "2026-2027", "billingMonth": null }`. Với UTILITY, ba field bổ sung là null, kỳ thu vẫn lấy từ `billingMonth`. Metadata chỉ được bổ sung sau khi đã lọc quyền và phân trang hóa đơn, không đòi thêm SEMESTER_READ của người xem; đọc nhãn các học kỳ trên cùng trang trong một lần. Không đổi payload lưu hóa đơn, điều kiện phát hành hoặc dữ liệu đã lưu.

Giao diện dùng cột **Kỳ thu**: phí phòng hiện loại học kỳ và năm học (`HK1 · 2026-2027`, `Hè · 2026-2027`), điện nước hiện `Tháng 11/2026`. Chi tiết phí phòng hiện tên học kỳ đầy đủ và năm học; không có liên kết kỳ hiện `Thiếu thông tin kỳ thu`; có semesterId nhưng chưa nhận đủ metadata hiện `Học kỳ (ID: …)` theo đúng ID đã liên kết, cần build/chạy backend mới để hiện tên kỳ và năm học. Giao diện quản lý và sinh viên đều dùng metadata trong response hóa đơn, không gọi API danh mục để bù thông tin và không yêu cầu thêm SEMESTER_READ. Không đoán học kỳ từ ngày phát hành. Áp dụng cho cổng quản lý và sinh viên.

Hai endpoint đã triển khai, đều yêu cầu quyền INVOICE_CREATE:

- POST /api/invoices/issue-room-fee nhận { "semesterId": 7 }.
- POST /api/invoices/issue-utility nhận { "managementUnitId": 1, "billingMonth": "2026-10-01" }.

Staff chỉ phát hành trong đơn vị được giao; quyền đọc tổng hợp không mở rộng quyền ghi. Admin được phát hành mọi đơn vị; managementUnitId có thể bỏ trống để lấy toàn bộ đơn vị. Staff gửi đơn vị khác trả 404 NOT_FOUND. ID phải dương; kỳ điện nước là ngày đầu tháng.

Phí phòng chỉ phát hành trong học kỳ chứa ngày hiện tại, cho sinh viên có phân phòng STAY đang mở và hợp đồng ACTIVE. Hè yêu cầu lựa chọn STAY đã APPROVED cho đúng học kỳ. Giá lấy từ snapshot phân phòng; thiếu giá báo 400 VALIDATION_FAILED, không tự thay bằng 0. Hạn đóng do server tính: ngày phát hành + invoice.due_days qua ConfigService.

Phát hành cho mọi phòng có người ở trong tháng lập hóa đơn (`stay_started_at` trước cuối tháng và chưa kết thúc trước đầu tháng), kể cả phòng đã trả hoặc đổi trạng thái sau đó; phòng phải đủ hai chỉ số. Đơn giá điện/nước là giá có hiệu lực tại kỳ điện nước, chụp vào dòng hóa đơn; thiếu giá báo validation.

Response chung:

~~~json
{ "totalCreated": 10, "totalSkipped": 2, "totalAmount": 15000000 }
~~~

Đối tượng đã có hóa đơn hoặc phòng thiếu chỉ số được bỏ qua. Một request là một transaction theo SRS UC-21; lỗi không dự kiến rollback cả request. Phí phòng khóa student_profile theo ID tăng dần rồi đọc lại phân phòng; điện nước khóa các phòng theo ID tăng dần, sau đó khóa chỉ số. Hai request phát hành đồng thời được tuần tự hóa trước kiểm tra tồn tại và không sinh trùng. Mỗi request ghi INVOICE_BATCH_ISSUE cùng transaction, kèm loại, học kỳ/kỳ điện nước, đơn vị và kết quả.

Thông báo phát hành tự động theo thiết kế FR-BIL-07 chưa nằm trong thay đổi sửa review này; không coi là đã triển khai.

**Thao tác hóa đơn (05/11/2026):** response danh sách hóa đơn trả `allowedActions` là mảng (không còn null): chỉ có `edit` khi đủ INVOICE_UPDATE, `delete` khi đủ INVOICE_DELETE, hóa đơn UNPAID và nguồn MANUAL được server lưu trong `invoice.creation_source`. Nguồn ISSUED luôn khóa CRUD; lịch sử trạng thái không tự khóa hóa đơn MANUAL. Các thao tác chỉ được cấp cho Staff đúng phạm vi ghi hoặc Admin; quyền đọc tổng hợp không mở rộng quyền ghi. Chi tiết trả cùng các thao tác CRUD này và thêm `add-adjustment` (hóa đơn ISSUED, UNPAID, đủ INVOICE_UPDATE, đúng phạm vi ghi và còn hóa đơn đã thanh toán cùng chủ để điều chỉnh; khi đó chi tiết có thêm `adjustableInvoices: [{ id, code, totalAmount }]`, tối đa 50) và `confirm-payment` nếu UNPAID, có INVOICE_UPDATE và đúng phạm vi ghi, kể cả hóa đơn đã phát hành có chi tiết/lịch sử. Sinh viên, hóa đơn PAID hoặc bản ghi ngoài phạm vi ghi trả mảng rỗng. Trạng thái ghi được tra cứu gộp cho các ID trên trang đã lọc quyền/phân trang; không gọi từng ID và không nhận nguồn tạo do client tự khai. Giao diện dùng `allowedActions` để hiện Sửa/Xóa ở danh sách/chi tiết; máy chủ tiếp tục khóa và kiểm tra lại khi lưu/xóa.

### 4.15. Xác nhận thanh toán

`POST /api/invoices/{id}/confirm-payment`

```json
{ "payerUserId": 501, "payerName": null, "paymentMethod": "TRANSFER", "paidAt": "2026-10-03T15:20:00+07:00", "note": "CK Vietcombank" }
```

- Phí phòng: `payerUserId` mặc định là sinh viên của hóa đơn. Điện nước: mặc định trưởng phòng; có thể là thành viên khác trong phòng. Người ngoài: `payerUserId = null`, `payerName` bắt buộc.
- `paidAt` mặc định bây giờ, không được ở tương lai. Đã PAID → `409 INVOICE_ALREADY_PAID`.
- Kiểm tra phạm vi (Scope): Staff chỉ có quyền xác nhận thanh toán nếu hóa đơn thuộc đơn vị mình phụ trách (`isInStaffUnit`, phí phòng theo học kỳ `semester_id`, điện nước theo đơn vị tòa nhà của phòng); cờ tổng hợp liên đơn vị (`crossUnit`) không áp dụng cho thao tác ghi tài chính này. Ngoài phạm vi trả `404 NOT_FOUND`.

### 4.16. Sổ cọc

GET /api/contracts/{id}/deposit-balance trả:

~~~json
{
  "contractId": 377, "studentId": 501, "status": "ACTIVE",
  "depositRequired": 1000000, "balance": 950000, "topupNeeded": 50000,
  "oldestUnpaidDue": "2026-10-17", "topupOverdue": false, "depositDebt": 0,
  "contractCode": "HD-377", "studentName": "Nguyễn Văn A", "studentCode": "SV501",
  "allowedActions": ["deposit-topup"]
}
~~~

POST /api/deposit-balances/search-by-page và POST /api/me/deposit-balances/search-by-page trả PageResponse với các item cùng schema, nhưng `allowedActions` của item luôn là `[]` (không tính hành động từng dòng); giao diện lấy hành động từ GET chi tiết. contractId là định danh dòng; tìm theo mã hợp đồng/tên sinh viên và lọc phạm vi trước truy vấn dữ liệu/đếm. Bao gồm hợp đồng PENDING kể cả chưa phát sinh giao dịch; số dư lấy tổng sổ cái, các chỉ số cần bù/nợ chỉ có nghĩa ở trạng thái tương ứng. Không sửa view/migration cũ.

GET /api/contracts/{id}/deposit-transactions trả mảng theo createdAt rồi id tăng dần:

~~~json
[{ "id": 1, "contractId": 377, "type": "DEDUCTION", "amount": -50000,
   "maintenanceRequestId": 1024, "dueDate": "2026-10-17", "confirmedBy": 31,
   "createdAt": "2026-10-10T10:00:00+07:00", "note": "Vỡ kính" }]
~~~

Transaction không trả balanceAfter, staffName hoặc studentId. confirmedBy là ID người xác nhận. status trong Balance là trạng thái hợp đồng, không phải NORMAL/TOPUP_NEEDED/REFUNDED.

Các action thu/trừ/bù/hoàn cọc giữ đường dẫn ở mục 3.6 và kiểm quyền DEPOSIT_CREATE. Thu ban đầu không có endpoint riêng: chỉ thực hiện trong `POST /api/contracts/{id}/activate`, khi PENDING/ACTIVE và amount đúng depositRequired; sai trả 409 DEPOSIT_INVALID. Trừ cọc (từ kết luận ticket) và bù cọc chỉ khi ACTIVE, nếu không 409 CONTRACT_NOT_ACTIVE. Hoàn cọc chỉ khi EXPIRED/TERMINATED đã có `move_out_record`, amount đúng `refund_amount` đã chốt và số dư, tối đa một lần; chưa trả phòng trả 409 INVALID_STATE_TRANSITION. Mọi action khóa hợp đồng, kiểm lại trạng thái/phạm vi trước ghi; Staff chỉ ghi trong đơn vị mình dù có quyền đọc tổng hợp. Student chỉ xem hợp đồng của chính mình; ngoài phạm vi hoặc ID không tồn tại trả 404 NOT_FOUND.

### 4.17. Đăng thông báo

Hộp thư `POST /api/notifications/search-by-page` nhận `from` và `to` tùy chọn dạng ISO 8601 có offset, lọc `createdAt` bao gồm cả hai biên trước khi đếm và phân trang. Nếu cả hai có mặt, `from` phải không sau `to`; nếu sai trả `400 VALIDATION_FAILED` cho trường `to`. Phạm vi người nhận vẫn lấy từ người dùng hiện tại.

`POST /api/notifications/save-or-update`

```json
{ "scope": "FLOOR", "unitId": null, "buildingId": 1, "floor": 3, "roomId": null, "title": "Cắt nước tầng 3", "body": "Từ 8h đến 11h ngày 12/10 để sửa đường ống." }
```

| `scope` | Trường bắt buộc | Ai được đăng |
|---|---|---|
| `ALL` | — | Staff có quyền tổng hợp |
| `UNIT` | `unitId` | Staff của đơn vị |
| `BUILDING` | `buildingId` | Staff của đơn vị chứa tòa |
| `FLOOR` | `buildingId`, `floor` | như trên |
| `ROOM` | `roomId` | như trên |

`USER` chỉ do hệ thống tạo. `title` ≤ 150 ký tự, `body` ≤ 5.000 ký tự, văn bản thuần (không HTML).

Mỗi item trong `content` của hộp thư (`POST /api/notifications/search-by-page`): `{ id, scope, title, body, source, link, createdAt, isRead }`. `source` là `MANUAL` hoặc loại sự kiện tự động (`APPLICATION_APPROVED`, `APPLICATION_REJECTED`, `BED_HELD`, `INVOICE_ISSUED`, `DEPOSIT_DEDUCTED`, `TICKET_STATUS_CHANGED`, `CONTRACT_EXPIRING`, `TOPUP_OVERDUE`, `SUMMER_PERIOD_OPENED`). `link` là đường dẫn frontend (`/student/invoices/4410`) để bấm vào mở đúng màn. `link` **không lưu** trong CSDL: mapper ở backend suy ra từ `source_type`, `source_id` của bảng `notification` và vai trò người gọi (sinh viên và Staff mở hai màn khác nhau); thông báo do Staff đăng có `link = null`.

### 4.18. Dashboard

GET /api/staff/dashboard?managementUnitId=1 yêu cầu DASHBOARD_READ. Staff thường chỉ đọc đơn vị mình; Staff có quyền tổng hợp và Admin có thể bỏ đơn vị để đọc toàn ký túc xá. Staff thường gửi đơn vị khác trả 404 NOT_FOUND.

~~~json
{
  "managementUnitId": 1, "unitName": "K1",
  "capacity": { "operationalBeds": 600, "occupiedBeds": 512, "availableBeds": 70,
                "maintenanceBeds": 12, "occupancyRate": 85.3 },
  "finance": { "totalUnpaidAmount": 62400000, "unpaidRoomFeeAmount": 54000000,
               "unpaidUtilityAmount": 8400000, "totalTopupNeededAmount": 1250000 },
  "operations": { "roomsMissingLeader": 6, "contractsExpiringSoon": 14,
                  "contractsOverdueMoveout": 2, "ticketsByStatus": { "OPEN": 5, "CLOSED": 3 } }
}
~~~

occupiedBeds chỉ đếm STAY đang mở trên giường ACTIVE trong phòng ACTIVE. availableBeds loại cả HOLD và STAY. Tỷ lệ occupiedBeds / operationalBeds không tính giường không khai thác; maintenanceBeds là giường trong phòng bảo trì. Ngưỡng sắp hết hạn lấy contract.expiring_days qua ConfigService. Nợ phí phòng lọc theo đơn vị và học kỳ của hóa đơn, không dựa trên chỗ ở hiện tại. Dashboard ghép Service công khai của room, billing, contract và maintenance, không truy vấn trực tiếp bảng của các module đó. Biểu đồ FR-NOT-06 chưa nằm trong response hiện tại.

### 4.19. Sở thích giao diện theo tài khoản

GET /api/me/preferences yêu cầu `PROFILE_READ`; POST /api/me/preferences/save-or-update yêu cầu `PROFILE_UPDATE`. Chủ sở hữu luôn lấy từ `CurrentUser` phía server; body không nhận `userId`, `role` hay `permission`, gửi thêm trường lạ bị từ chối 400.

~~~json
{
  "themeMode": "dark",
  "themePreset": "teal",
  "tableDense": true,
  "version": 3
}
~~~

| Trường | Kiểu | Bắt buộc khi lưu | Quy tắc |
|---|---|---|---|
| `themeMode` | string | Có | Một trong `light`, `dark` (phân biệt hoa thường) |
| `themePreset` | string | Có | Một trong `blue`, `indigo`, `teal`, `emerald`, `violet`, `amber`, `gray`, `brown`, `pink`, `red`; không nhận mã màu/CSS tùy ý |
| `tableDense` | boolean | Có | `true` là bảng dày, `false` là gọn; không nhận `null` |
| `version` | integer ≥ 0 | Không khi tạo mới; **Có khi đã có dòng** | `null`/bỏ trống chỉ hợp lệ khi tài khoản chưa có dòng; khi sửa phải gửi đúng version vừa đọc để chống ghi đè, thiếu version trả 400 `VALIDATION_FAILED` |

Tài khoản chưa có dòng `user_preference`: GET trả `{ "themeMode": "light", "themePreset": "blue", "tableDense": false, "version": 0 }` và **không** chèn dòng. Lưu lần đầu (không có dòng) tạo dòng mới với `version = 1`; hai tab cùng lưu lần đầu thì CSDL chỉ cho một bên chèn, bên còn lại nhận 409 `CONCURRENT_UPDATE`. Lưu khi đã có dòng khóa dòng hiện tại, so `version` gửi lên với version đã lưu; lệch hoặc thiếu version trả 409/400 tương ứng và không ghi gì. Lưu thành công tăng version thêm 1 và cập nhật `updated_at`; response là cùng schema trên. Lỗi `themeMode`/`themePreset` ngoài danh mục hoặc thiếu `tableDense` trả 400 `VALIDATION_FAILED` kèm `fieldErrors`. Giá trị giao diện không đi qua luồng đổi role/đơn vị/khóa tài khoản và không tăng `security_version`.

---

## 5. Danh mục `errorCode`

Câu tiếng Việt là gợi ý cho `errorMessages.ts`; `{x}` lấy từ `details`.

### 5.1. Chung

| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `VALIDATION_FAILED` | 400 | Lỗi gắn vào từng ô theo `fieldErrors` |
| `UNAUTHENTICATED` | 401 | Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại |
| `SESSION_REVOKED` | 401 | Phiên đã bị thu hồi do thay đổi mật khẩu hoặc quyền. Vui lòng đăng nhập lại |
| `CSRF_TOKEN_INVALID` | 403 | Phiên chống CSRF không hợp lệ. Tải lại trang và thực hiện lại thao tác |
| `FORBIDDEN` | 403 | Bạn không có quyền thực hiện thao tác này |
| `NOT_FOUND` | 404 | Không tìm thấy dữ liệu hoặc bạn không có quyền xem |
| `INVALID_STATE_TRANSITION` | 409 | Thao tác không còn hợp lệ vì trạng thái đã thay đổi ({currentStatus}). Trang đã được tải lại |
| `CONCURRENT_UPDATE` | 409 | Dữ liệu vừa được người khác thay đổi. Vui lòng thử lại |
| `RESOURCE_IN_USE` | 409 | Dữ liệu đã có lịch sử hoặc đang được sử dụng, không thể sửa/xóa trực tiếp |
| `DUPLICATE_VALUE` | 409 | Giá trị đã tồn tại, vui lòng nhập giá trị khác |
| `FLOOR_IN_USE` | 409 | Không thể giảm số tầng: vẫn còn tầng hoặc phòng ở các tầng cao hơn |
| `FLOOR_OUT_OF_RANGE` | 400 | Số tầng nằm ngoài quy mô của tòa |
| `ACADEMIC_YEAR_OVERLAP` | 409 | Khoảng thời gian của năm học bị trùng với một năm học khác |
| `USER_UNIT_MISMATCH` | 400 | Người phụ trách phải là nhân viên thuộc đúng đơn vị quản lý |
| `METHOD_NOT_ALLOWED` | 405 | Phương thức HTTP không được hỗ trợ cho đường dẫn này |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | Kiểu nội dung gửi lên không được hỗ trợ |
| `FILE_TOO_LARGE` | 413 | File vượt quá {maxMb} MB |
| `INTERNAL_ERROR` | 500 | Hệ thống gặp lỗi. Mã tra cứu: {requestId} |

### 5.2. Tài khoản

Mã bổ sung cho Keycloak:
- `IDENTITY_NOT_LINKED` (403 khi đăng nhập, 409 khi quản lý): danh tính chưa có liên kết DMS.
- `IDENTITY_UNAVAILABLE` (503): Keycloak/Admin REST chưa sẵn sàng; không tự lặp thao tác ghi.
- `IDENTITY_NOT_CONFIGURED` (503): thiếu secret service account backend.
- `DUPLICATE_USERNAME` (409): username đã tồn tại trên Keycloak.
- `IDENTITY_ALREADY_LINKED` (409): tài khoản DMS đã liên kết với một danh tính Keycloak khác.
- `BOOTSTRAP_USERNAME_IN_USE` (409): tên đăng nhập khởi tạo Admin đã tồn tại trên Keycloak.

`INVALID_CREDENTIALS`, `ACCOUNT_TEMP_LOCKED`, `PASSWORD_CHANGE_REQUIRED`, `WRONG_CURRENT_PASSWORD`, `PASSWORD_POLICY` và `CSRF_TOKEN_INVALID` (mục 5.1) chỉ do luồng session cũ phát sinh. Khi bật Keycloak, màn đăng nhập/đổi mật khẩu của Keycloak trả thông báo và React gọi action `UPDATE_PASSWORD` trực tiếp, nên backend không phát hành các mã đó; `errorMessages.ts` giữ câu tiếng Việt để dùng lại nếu quay về chế độ session.


| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `INVALID_CREDENTIALS` | 401 | Tên đăng nhập hoặc mật khẩu không đúng (còn {remainingAttempts} lần thử) |
| `ACCOUNT_TEMP_LOCKED` | 403 | Tài khoản tạm khóa đến {lockedUntil} do nhập sai nhiều lần |
| `ACCOUNT_LOCKED` | 403 | Tài khoản đã bị khóa. Liên hệ quản trị viên |
| `PASSWORD_CHANGE_REQUIRED` | 403 | Bạn cần đổi mật khẩu trước khi tiếp tục |
| `WRONG_CURRENT_PASSWORD` | 400 | Mật khẩu hiện tại không đúng |
| `PASSWORD_POLICY` | 400 | Mật khẩu mới phải 8–64 ký tự, có chữ và số, khác mật khẩu cũ và không quá 72 byte UTF-8 |
| `USERNAME_EXISTS` | 409 | Tên đăng nhập {username} đã tồn tại |
| `STUDENT_CODE_EXISTS` | 409 | Mã sinh viên đã tồn tại |
| `STUDENT_HAS_ACTIVE_CONTRACT` | 409 | Sinh viên đang có chỗ ở hoặc giữ chỗ, không đổi giới tính được |
| `CROSS_UNIT_ONLY_STAFF` | 409 | Chỉ cấp quyền tổng hợp cho tài khoản Staff |
| `IMPORT_FILE_INVALID` | 400 | File không đúng mẫu. Thiếu cột: {missingColumns} |
| `CONFIG_VALUE_INVALID` | 400 | Giá trị không hợp lệ cho {key} |
| `ADMIN_PERMISSIONS_IMMUTABLE` | 403 | ADMIN luôn có toàn quyền, không sửa được ma trận quyền của vai trò này |
| `PERMISSION_MATRIX_STALE` | 409 | Ma trận quyền vừa được người khác lưu (version {version}). Tải lại rồi chọn lại trước khi lưu |
| `PERMISSION_MATRIX_UNAVAILABLE` | 409 | Chưa có dòng cấu hình quyền cho vai trò này. Liên hệ quản trị viên kiểm tra dữ liệu phân quyền |

### 5.3. Phòng, giường

| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `BED_TAKEN` | 409 | Giường {bedCode} vừa được phân cho sinh viên khác. Vui lòng chọn giường khác |
| `BED_NOT_AVAILABLE` | 409 | Giường {bedCode} hoặc phòng đang không hoạt động |
| `GENDER_MISMATCH` | 409 | Phòng {roomCode} dành cho {roomGender}, không phù hợp với sinh viên |
| `BED_UNIT_MISMATCH` | 409 | Giường không thuộc đơn vị nguyện vọng của đơn |
| `ROOM_OCCUPIED` | 409 | Phòng {roomCode} còn {count} sinh viên đang ở hoặc giữ chỗ |
| `BED_OCCUPIED` | 409 | Giường {bedCode} đang có người ở hoặc giữ chỗ |
| `ROOM_CODE_EXISTS` | 409 | Mã phòng {code} đã có trong tòa này |
| `BED_CODE_EXISTS` | 409 | Mã giường đã có trong phòng này |
| `LEADER_ALREADY_ASSIGNED` | 409 | Sinh viên đang là trưởng phòng của phòng {roomCode} |
| `SEMESTER_OVERLAP` | 409 | Thời gian trùng với học kỳ {semesterName} |
| `LEADER_NOT_STAYING` | 409 | Sinh viên này không đang ở trong phòng {roomCode} |
| `STUDENT_ALREADY_ASSIGNED` | 409 | Sinh viên đã có chỗ ở hoặc đang giữ chỗ |

### 5.4. Đăng ký, kỳ hè

| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `PERIOD_NOT_OPEN` | 409 | Đợt đăng ký chưa mở hoặc đã đóng |
| `UNIT_NOT_IN_PERIOD` | 400 | Đợt này không áp dụng cho đơn vị đã chọn |
| `APPLICATION_EXISTS` | 409 | Bạn đã có đơn trong đợt này |
| `CONTRACT_EXISTS` | 409 | Bạn đang có hợp đồng còn hiệu lực. Hãy dùng chức năng gia hạn |
| `APPLICATION_HAS_CONTRACT` | 409 | Đơn đã sinh hợp đồng nên không thể hủy. Hãy liên hệ Ban quản lý |
| `SUMMER_CHOICE_EXISTS` | 409 | Bạn đã gửi lựa chọn cho kỳ hè này |
| `TEMP_LEAVE_NOT_EXTENDED` | 409 | Hợp đồng cần được gia hạn sang năm học sau trước khi tạm rời hè |
| `SUMMER_CHOICE_NOT_APPROVED` | 409 | Lựa chọn tạm rời hè chưa được duyệt |

### 5.5. Hợp đồng

| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `DEPOSIT_AMOUNT_MISMATCH` | 400 | Tiền cọc phải đúng {required} đ theo mức cọc của tòa |
| `CONTRACT_ACTIVATION_EXPIRED` | 409 | Đã quá hạn kích hoạt. Giữ chỗ sẽ bị hủy |
| `CONTRACT_AUTO_CANCELLED` | 409 | Hợp đồng đã tự động hủy do quá hạn kích hoạt |
| `CONTRACT_PERIOD_OVERLAP` | 409 | Khoảng thời gian mới trùng với hợp đồng {contractCode} |
| `APPLICATION_NOT_APPROVED` | 409 | Đơn đăng ký chưa được duyệt nên chưa tạo được hợp đồng |
| `NO_HOLD_ASSIGNMENT` | 409 | Không còn bản ghi giữ chỗ (HOLD) nào để kích hoạt; lập lại quyền ở trước khi xác nhận |
| `REQUEST_PENDING_EXISTS` | 409 | Đã có một yêu cầu đang chờ xử lý cho hợp đồng này |
| `NOT_STAYING` | 409 | Bạn hiện không ở trong ký túc xá (áp dụng khi tạo yêu cầu chuyển phòng lúc chưa ở thực tế, kể cả khi đang giữ chỗ HOLD) |
| `TRANSFER_CROSS_UNIT` | 409 | Chỉ chuyển sang giường cùng đơn vị quản lý |
| `SAME_BED` | 409 | Giường đích trùng giường hiện tại |
| `MOVE_OUT_WARNINGS_NOT_ACKNOWLEDGED` | 409 | Sinh viên còn công nợ hoặc ticket chưa kết luận chi phí. Vui lòng xác nhận trước khi trả phòng |
| `STORAGE_RECORD_EXISTS` | 409 | Đã có phiếu gửi đồ chưa nhận lại |

### 5.6. Sửa chữa

| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `PHOTO_INVALID` | 400 | Ảnh {fileName} không hợp lệ (tối đa 3 ảnh JPEG / PNG / WebP, mỗi ảnh ≤ 5 MB) |
| `TICKET_LOCATION_INVALID` | 400 | Chọn một phòng hoặc một khu vực chung (tòa và tầng) |
| `PHOTO_UPLOAD_FAILED` | 500 | Không lưu được ảnh. Vui lòng thử lại |
| `TECHNICIAN_OUT_OF_UNIT` | 409 | Kỹ thuật viên không thuộc đơn vị của ticket |
| `TICKET_ALREADY_CONCLUDED` | 409 | Ticket đã được kết luận nguyên nhân |
| `COMMON_AREA_NO_CHARGE` | 409 | Ticket khu vực chung không tính phí cho sinh viên |
| `COST_INVALID` | 400 | Hư hỏng do sử dụng cần chi phí > 0; hao mòn tự nhiên cần ghi chú, không có chi phí |
| `NO_OCCUPANT_TO_CHARGE` | 409 | Không có sinh viên nào ở trong phòng lúc tạo ticket |
| `CHARGED_STUDENTS_INVALID` | 400 | Chọn ít nhất một sinh viên, và chỉ trong số người ở phòng lúc báo hỏng |

### 5.7. Điện nước, hóa đơn, cọc

| Mã | HTTP | Gợi ý thông báo |
|---|---|---|
| `READING_INVALID` | 400 / dòng | Chỉ số cuối ({endReading}) nhỏ hơn chỉ số đầu ({startReading}) |
| `READING_LOCKED` | 409 / dòng | Tháng {billingMonth} đã phát hành hóa đơn, không sửa chỉ số |
| `READING_HAS_FOLLOWING_MONTH` | 409 / dòng | Đã có chỉ số của tháng sau, không thêm/sửa/xóa chỉ số tháng này (áp dụng cả khi tạo mới) |
| `RATE_EXISTS` | 409 | Đã có đơn giá áp dụng từ ngày {effectiveFrom} |
| `RATE_ALREADY_EFFECTIVE` | 409 | Đơn giá đã có hiệu lực, không sửa hoặc xóa. Hãy thêm bản giá mới |
| `DUPLICATE_INVOICE` | 409 | Hóa đơn cho {subject} kỳ này đã tồn tại |
| `INVOICE_ALREADY_PAID` | 409 | Hóa đơn đã được xác nhận thanh toán |
| `ADJUSTMENT_INVALID` | 409 | Chỉ điều chỉnh hóa đơn đã thanh toán, ghi vào hóa đơn chưa thanh toán của cùng sinh viên / phòng; tổng sau điều chỉnh không được âm ({totalAfter} đ) |
| `TOPUP_EXCEEDS_REQUIRED` | 409 | Số tiền bù vượt quá số cần bù ({topUpRequired} đ) |
| `NO_TOPUP_REQUIRED` | 409 | Hợp đồng không có khoản cần bù cọc |
| DEPOSIT_INVALID | 409 | Trạng thái hợp đồng/số tiền thu cọc không hợp lệ hoặc vi phạm CHECK sổ cọc |
| DUPLICATE_DEPOSIT | 409 | Hợp đồng đã thu cọc ban đầu |
| DUPLICATE_DEDUCTION | 409 | Ticket đã được trừ cọc cho hợp đồng |
| DUPLICATE_REFUND | 409 | Hợp đồng đã hoàn cọc |
| REFUND_EXCEEDS_BALANCE | 409 | Số tiền hoàn vượt số dư |
| CONTRACT_NOT_ACTIVE | 409 | Hợp đồng không ACTIVE để nộp bù hoặc trừ cọc |

### 5.8. Ánh xạ ràng buộc CSDL → `errorCode`

Theo `DB-Design-DMS.md` mục 4; `GlobalExceptionHandler` đọc tên ràng buộc từ `DataIntegrityViolationException`:

| Ràng buộc | `errorCode` |
|---|---|
| `ux_assignment_open_bed` | `BED_TAKEN` |
| `ux_assignment_open_student` | `STUDENT_ALREADY_ASSIGNED` |
| `ux_contract_live_student` | `CONTRACT_EXISTS` |
| `UNIQUE(student_id, period_id)` của `room_application` | `APPLICATION_EXISTS` |
| `UNIQUE(room_id, meter_type, billing_month)`, CHECK chỉ số | `READING_INVALID` |
| Hai partial unique index của `invoice` | `DUPLICATE_INVOICE` |
| CHECK của deposit_transaction | DEPOSIT_INVALID |
| ux_deposit_once | DUPLICATE_DEPOSIT |
| ux_refund_once | DUPLICATE_REFUND |
| ux_deduction_ticket | DUPLICATE_DEDUCTION |
| Khóa ngoại không tồn tại khi ghi sổ cọc | VALIDATION_FAILED (400) |
| CHECK nguyên nhân, chi phí của `maintenance_request` | `COST_INVALID` |
| `CHECK (total_amount >= 0)` của `invoice` | `ADJUSTMENT_INVALID` |
| `EXCLUDE` của `semester` | `SEMESTER_OVERLAP` |
| `ux_room_leader` | `LEADER_ALREADY_ASSIGNED` |
| UNIQUE `student_code`, UNIQUE `(room_id, code)` của giường | `STUDENT_CODE_EXISTS`, `BED_CODE_EXISTS` |
| Ràng buộc khác, theo SQLState | UNIQUE / EXCLUDE (23505, 23P01) → 409 `DUPLICATE_VALUE`; khóa ngoại (23503) → `DELETE`: 409 `RESOURCE_IN_USE`, ghi khác: 400 `VALIDATION_FAILED`; NOT NULL / CHECK (23502, 23514) → 400 `VALIDATION_FAILED`; còn lại → 409 `CONCURRENT_UPDATE` (ghi log mức WARN kèm tên ràng buộc) |

---

## 6. `allowedActions` theo đối tượng

Tên hành động = đoạn cuối URL. Policy ở backend (SAD 4.3) cài đúng bảng SRS mục 10; bảng dưới chỉ ghi ai thấy hành động nào ở trạng thái nào.

| Đối tượng | Trạng thái | Student (chủ) | Staff (cùng đơn vị) | Technician (được giao) |
|---|---|---|---|---|
| Đơn | DRAFT | `submit`, `cancel` | | |
| | SUBMITTED | `cancel` | `approve`, `reject`, `verify-priority` | |
| | APPROVED | `cancel` (khi chưa sinh hợp đồng PENDING/ACTIVE) | `assign` | |
| | ASSIGNED | `cancel` | `release-hold` | |
| Hợp đồng | PENDING | | `activate` | |
| | ACTIVE | `create-extension-request`, `create-transfer-request` (khi đang ở, không có yêu cầu chờ) | `move-out`, `create-storage-record` (khi lựa chọn hè TEMP_LEAVE đã duyệt), `deposit-topup` (khi `topupNeeded > 0`) | |
| | EXPIRED, TERMINATED | | `deposit-refund` (chỉ khi đã có biên bản trả phòng, `refund_amount = balance > 0` và chưa hoàn lần nào) | |
| Yêu cầu gia hạn | PENDING | `cancel` | `approve`, `reject` | |
| Yêu cầu chuyển phòng | PENDING | `cancel` | `approve`, `reject` | |
| Lựa chọn hè | PENDING | `edit` | `approve`, `reject` | |
| Ticket | OPEN | `cancel` (người tạo) | `assign`, `reject` | |
| | ASSIGNED | | | `start` |
| | IN_PROGRESS | | | `add-note`, `resolve` |
| | RESOLVED | `accept`, `reopen` (người tạo) | `accept`, `reopen` (ticket do Staff tạo, hoặc sinh viên tạo đã trả phòng) | |
| | CLOSED | | `conclude` (ticket phòng, chưa kết luận) | |
| Hóa đơn | UNPAID | Staff đúng đơn vị / Admin, đủ quyền từng thao tác | `edit`, `delete` chỉ khi MANUAL + UNPAID; `confirm-payment` chỉ trong chi tiết; `add-adjustment` chỉ trong chi tiết, hóa đơn ISSUED và có hóa đơn đã thanh toán cùng chủ | Nguồn ISSUED khóa CRUD, không khóa xác nhận thu tiền khi còn UNPAID |
| Phiếu gửi đồ | chưa nhận lại | | `return-storage` | |

*Ghi chú cho yêu cầu chuyển phòng:* Chỉ khi ở trạng thái `PENDING` mới có hành động. Sinh viên chủ yêu cầu có `cancel` (chỉ khi có quyền `ROOM_TRANSFER_DELETE`). Staff cùng đơn vị của giường hiện tại và ADMIN có `approve`, `reject` (chỉ khi có quyền `ROOM_TRANSFER_APPROVE`). Danh sách `allowedActions` trong chi tiết yêu cầu chuyển phòng luôn được lọc theo quyền thực tế của người xem (`guard.hasPermission(...)`), giúp giao diện chỉ hiển thị đúng các nút bấm người dùng được phép thực thi.

Mã hành động không đổi trạng thái (mục 2.6) và endpoint tương ứng:

| Mã | Endpoint |
|---|---|
| `verify-priority` | `POST /api/applications/{id}/priorities/{categoryId}/verify` |
| `create-extension-request` | `POST /api/extension-requests/save-or-update` |
| `create-transfer-request` | `POST /api/transfer-requests/save-or-update` |
| `create-storage-record` | `POST /api/contracts/{id}/storage-records` |
| `deposit-topup` | `POST /api/contracts/{id}/deposit-topup` |
| `edit` | `POST /api/summer-choices/save-or-update` |
| `add-note` | `POST /api/maintenance-requests/{id}/notes` |
| `add-adjustment` | `POST /api/invoices/{id}/adjustments` |

---

## 7. Định dạng file

### 7.1. File import sinh viên

Sheet đầu tiên; dòng 1 là tiêu đề, đúng tên cột (không phân biệt hoa thường, bỏ khoảng trắng hai đầu); thứ tự cột tùy ý. Chuẩn hóa Unicode NFC, khoảng trắng Unicode (kể cả NBSP) và bỏ BOM đầu tiêu đề để nhận tên cột khi sao chép từ nguồn khác. Vẫn từ chối hai tiêu đề trở thành trùng sau chuẩn hóa; không tự đoán tên cột khác hoặc bỏ qua dòng tiêu đề.

| Cột | Bắt buộc | Quy tắc | Trường |
|---|---|---|---|
| `Mã SV` | Có | 6–20 ký tự chữ số; trùng trong file → lỗi cả hai dòng; đã có trong hệ thống → `EXISTS`. Ô số nguyên tối đa 15 chữ số được đọc từ giá trị gốc, không lấy chuỗi số mũ/dấu phân nhóm; giữ format đệm 0 tường minh. Ô số có phần thập phân hoặc quá 15 chữ số → `INVALID`; mã dài hơn phải lưu kiểu Text để Excel không làm mất độ chính xác | `studentCode`, `username` |
| `Họ tên` | Có | 2–100 ký tự | `fullName` |
| `Giới tính` | Có | `Nam` / `Nữ` (hoặc `M` / `F`) | `gender` |
| `Ngày sinh` | Có | Ô kiểu ngày hoặc `dd/MM/yyyy`; tuổi 15–60 | `dateOfBirth` |
| `Khoa` | Có | ≤ 100 ký tự | `faculty` |
| `Khóa` | Có | Dạng `K` + số (`K65`) | `cohort` |
| `Số điện thoại` | Không | 10 số, bắt đầu bằng 0 | `phone` |

Mã lỗi theo ô: `REQUIRED`, `PATTERN`, `DUPLICATE_IN_FILE`, `INVALID`. Giới hạn 5.000 dòng có dữ liệu mỗi file. Đặt mã có số 0 đầu và số điện thoại ở dạng Text; không khôi phục số 0 hoặc các chữ số đã bị Excel làm mất.

### 7.2. File xuất công nợ

`POST /api/debts/export?kind=STUDENT` với body `{ "semesterId": 7 }`: một sheet, dòng tiêu đề tiếng Việt, tiền dạng số (định dạng `#,##0`), dòng cuối là tổng. Tên file: `cong-no-sinh-vien_<mã học kỳ>_<yyyyMMdd>.xlsx` qua header `Content-Disposition`.

---

## 8. Truy vết FR → endpoint

| Nhóm FR | Endpoint chính |
|---|---|
| FR-ACC-01..03 | `/api/auth/*` |
| FR-ACC-04 | `/api/me/profile`, `POST /api/admin/users/save-or-update` |
| FR-ACC-05 | `/api/admin/student-imports` |
| FR-ACC-06..08 | `/api/admin/users/*`, `/api/students/{id}/reset-password` |
| FR-ACC-09 | `/api/admin/audit-logs` |
| FR-ROOM-01..07, 11 | `/api/admin/management-units`, `/api/admin/buildings`, `/api/room-types`, `/api/rooms`, `/api/beds`, `/api/semesters` |
| FR-ROOM-08 | `/api/me/room` |
| FR-ROOM-09, 10 | `/api/rooms/{id}/leader`, lọc `noLeader`; tự gỡ trong các nghiệp vụ đóng phân phòng |
| FR-REG-01, 13 | `/api/registration-periods` |
| FR-REG-02..07, 12 | `/api/applications/*`, `/api/me/applications` |
| FR-REG-08..11 | `/api/beds/available`, `/api/applications/{id}/assign`, `/release-hold`, `/cancel` |
| FR-REG-14, 15 | `/api/summer-choices/*` |
| FR-CON-01, 02 | `/api/contracts/{id}/activate`; tự hủy bằng job (SAD 6.4) |
| FR-CON-03..05 | `/api/contracts`, `/api/contracts/{id}`, `/api/me/contract(s)` |
| FR-CON-06 | `/api/extension-requests/save-or-update`, `/api/extension-requests/*` (id hợp đồng nằm trong body, không có endpoint lồng theo hợp đồng) |
| FR-CON-07, 08 | `/api/transfer-requests/save-or-update`, `/api/transfer-requests/*`; vào màn từ hành động `create-transfer-request` ở mục 6 |
| FR-CON-09, 10, 13 | `/api/contracts/{id}/move-out[/preview]`; `/api/debts/students` đã phát hành (mục 3.6), `/api/me/debts` chưa phát hành nên sinh viên xem nợ qua sổ cọc và hóa đơn của mình |
| FR-CON-11, 12 | `/api/contracts/{id}/storage-records`, `/api/storage-records/*` |
| FR-MNT-01..10 | `/api/maintenance-requests/*`; tự đóng bằng job |
| FR-BIL-01..03 | `/api/utility-rates`, `/api/utility-readings` |
| FR-BIL-04..08, 12 | `/api/invoices/*` (điều chỉnh: `/api/invoices/{id}/adjustments`) |
| FR-BIL-09, 10, 13 | `/api/contracts/{id}/deposit*`, `/api/deposit-balances/search-by-page`, `/api/me/deposit-balances/search-by-page`; nhắc bù quá hạn bằng job `deposit.topup_due_days` và danh sách lọc qua `sort=topupOverdue,desc` |
| FR-BIL-11 | `/api/debts/*` |
| FR-NOT-01..03 | `/api/notifications/*` |
| FR-NOT-04 | Tạo tự động từ sự kiện (SAD 4.2), đọc qua `/api/notifications` |
| FR-NOT-05, 06 | `/api/staff/dashboard` |

---

## 9. Các câu hỏi đã chốt

Chốt ngày 10/10/2026 theo thẩm định của nhóm.

| Mã | Câu hỏi | Kết quả |
|---|---|---|
| Q-API-01 | `page` bắt đầu từ 0 hay 1? | Từ 0 (Spring `Pageable`); frontend quy đổi trong một hook phân trang dùng chung |
| Q-API-02 | Ai quản lý tham số cấu hình và diện ưu tiên? | Admin, vì dùng chung cho hai đơn vị; Staff chỉ xem |
| Q-API-03 | Đặt lại mật khẩu | Mật khẩu tạm ngẫu nhiên, trả một lần, bật `mustChangePassword` |
| Q-API-04 | Hư hỏng ghi lúc trả phòng có trừ cọc trực tiếp không? | Không. Staff tạo ticket của phòng (`roomId`), kết luận `MISUSE` trước khi trả phòng; preview trả phòng cảnh báo ticket chưa kết luận |
| Q-API-05 | Phòng chưa có trưởng phòng có phát hành hóa đơn điện nước không? | Có; một thông báo `ROOM` cho cả phòng; `roomsWithoutLeader` có ở cả preview và kết quả phát hành |
| Q-API-06 | Lưu chỉ số điện nước khi có dòng lỗi | Lưu từng dòng hợp lệ, trả danh sách dòng lỗi |
| Q-API-07 | Số chưa đọc thông báo | Hỏi lại mỗi 60 giây và khi đổi trang |


Ghi chú dọn cấu trúc 14/10/2026: chỉ giữ Keycloak; dùng lại AuthController, SecurityConfig, BootstrapAdmin và AuthService/Impl. Không tạo lớp legacy hay Service chuyển đổi riêng. Migration đã áp dụng và các kiểm thử JWT/CRUD cần thiết được giữ. Hướng dẫn chạy gom vào README gốc.

## Phân quyền Role → thao tác (cập nhật 14/10/2026)

Theo quyết định mới của người phụ trách, ADMIN có mọi quyền nghiệp vụ trên toàn hệ thống. ADMIN không cần gắn management_unit_id; bỏ giới hạn đơn vị/chủ sở hữu/người được giao khi xác định quyền, nhưng vẫn phải qua trạng thái, ràng buộc dữ liệu, đối tượng sinh viên thật và lịch sử/audit. Không đổi hoặc giả vai trò/người thao tác để vượt phạm vi.

Khung tham khảo RolePrivilege của HR-V5: `ScopeGuard` kiểm tra quyền hiện hành qua `RolePermissionService`; ma trận trong code chỉ xác định quyền mặc định và giới hạn nghiệp vụ của từng role, mỗi mã là `<RESOURCE>_<READ|CREATE|UPDATE|DELETE>`. READ dùng cho tìm kiếm và xem chi tiết; khóa/mở khóa/reset/gán phạm vi tài khoản có mã riêng. `/api/auth/me` trả thêm `permissions: string[]`; React dùng danh sách này cho menu, route và từng nút. API khai quyền bằng @RequirePrivilege giống V5; Spring Security Method Security kiểm tra trước thân Controller. Service Impl tiếp tục kiểm quyền nội bộ, phạm vi và trạng thái. Không chỉ dựa vào việc ẩn nút.

- ADMIN: mọi quyền quản trị và nghiệp vụ ở mọi đơn vị; tài khoản và người thao tác trong audit vẫn là ADMIN thực.
- STAFF: nghiệp vụ trong đơn vị được giao; crossUnitAccess chỉ mở rộng đọc. Đơn/yêu cầu do sinh viên tạo không mặc nhiên cho Staff tạo hoặc hủy thay sinh viên; quyền sửa/xét duyệt phụ thuộc endpoint và trạng thái.
- TECHNICIAN: đọc/cập nhật tiến độ ticket được giao, không CRUD dữ liệu phòng/hợp đồng/hóa đơn.
- STUDENT: dữ liệu cá nhân và phòng đang ở; đơn/yêu cầu của mình, không sửa role hoặc ID người sở hữu.

Đổi role của tài khoản Staff/KTV/Admin qua POST `/api/admin/users/save-or-update` với `id` trong body và trường `role`, đồng bộ Keycloak và thu hồi token cũ. Staff/KTV phải có đơn vị; chuyển sang ADMIN xóa đơn vị và cờ tổng hợp; không chuyển hồ sơ STUDENT thành tài khoản cán bộ, không tự đổi role tài khoản đang sử dụng. ADMIN tạo đơn đăng ký hộ sinh viên bằng `studentId` rõ ràng; STUDENT không được gửi ID của người khác.

Cập nhật 15/10/2026: ADMIN quản lý ma trận động tại `/admin/role-permissions`, lưu quyền của STAFF/STUDENT/TECHNICIAN trong `role_permission_matrix` qua Flyway V5. ADMIN giữ mọi quyền đã đăng ký và không có bản ghi để thu hồi quyền ADMIN. Mã quyền vẫn cố định trong Constants; quyền đang được cấp đọc từ CSDL. Sổ cọc/audit vẫn giữ chỉ đọc, hồ sơ có lịch sử và trạng thái vẫn chịu ràng buộc xóa/hủy như trước.


Trong bảng endpoint, vai trò ghi ở cột là quyền của người dùng thông thường; ADMIN được dùng thêm mọi endpoint nghiệp vụ theo quy tắc mới. Endpoint cá nhân vẫn là dữ liệu của tài khoản hiện tại; thao tác hộ sinh viên dùng endpoint nghiệp vụ và ID sinh viên/hợp đồng đích rõ ràng. Các mẫu auth/session lịch sử ở mục 4.1 không được dùng cho luồng Keycloak hiện hành.

### Khai quyền API bằng @RequirePrivilege — 14/10/2026

Mọi hàm REST mapped trong ứng dụng khai `@RequirePrivilege(Permission.ROOM_CREATE)` hoặc một danh sách như `@RequirePrivilege({Permission.ROOM_TYPE_READ, Permission.ROOM_CREATE, Permission.ROOM_UPDATE})`. Nhiều mã dùng OR: có ít nhất một quyền mới được chạy API. Danh sách OR phù hợp API tra cứu cho form. Endpoint save-or-update có thể khai OR CREATE/UPDATE nhưng Impl phải chọn đúng quyền theo ID; DELETE/hành động riêng vẫn khai quyền riêng.

`common/security/RequirePrivilege.java` chỉ khai annotation; `ScopeGuard.hasDeclaredPrivilege` đọc khai báo trên hàm thật, dùng khai báo lớp nếu hàm chưa khai, và kiểm role với dữ liệu tài khoản hiện tại. `SecurityConfig` bật Spring Security Method Security và đăng ký AuthorizationManagerBeforeMethodInterceptor: thiếu annotation, mảng rỗng hoặc không có quyền thì trả 403 trước thân Controller. Chưa đăng nhập/token không hợp lệ vẫn bị filter chain trả 401. Annotation ở hàm thay thế annotation lớp; Admin không vượt qua mã quyền chưa đăng ký.

Service Impl vẫn giữ kiểm tra quyền cho lời gọi nội bộ, phạm vi đơn vị/chủ sở hữu, trạng thái và ràng buộc dữ liệu; việc thêm annotation không biến dữ liệu đang dùng thành dữ liệu được phép xóa. ADMIN tiếp tục có mọi quyền nghiệp vụ đã đăng ký trên toàn hệ thống. Frontend và `/api/auth/me.permissions` giữ nguyên mã quyền hiện có.

Ở bước bổ sung annotation chỉ thêm một file source là `RequirePrivilege.java`; không thêm migration, Aspect/Service mới hoặc dependency V5. Bộ test kiểm OR, chặn trước thân Controller, lớp/hàm, thiếu/rỗng/sai annotation và quét mọi API để không bỏ sót quyền. Backend clean verify đạt **53/53 test**.

### API ma trận quyền theo vai trò (FR-ACC-10)

- `GET /api/admin/role-permissions/{role}`: chỉ ADMIN, `ROLE_PERMISSION_READ`. Role là ADMIN/STAFF/STUDENT/TECHNICIAN. Trả `{role, roleLabel, version, readOnly, screens}`. Mỗi screen gồm `{code, label, group, privileges}`; mỗi privilege gồm `{code, action, label, granted, defaultGranted, assignable, required}`. ADMIN có readOnly=true và mọi mã quyền; quyền không phù hợp/không tồn tại không thể tick.
- `PUT /api/admin/role-permissions/{role}`: chỉ ADMIN, `ROLE_PERMISSION_UPDATE`. Body `{version: 0, permissions: ["PROFILE_READ", ...]}` là toàn bộ danh sách mới, không phải phần thay đổi. Thành công trả ma trận đã lưu và version mới. Cả việc ghi quyền và audit là một transaction; không gọi Keycloak hoặc thu hồi phiên để cập nhật quyền theo role.

`VALIDATION_FAILED` (400) kèm `details.fieldErrors` khi role/danh sách/version sai, trùng mã, mã không đăng ký, mã không phù hợp vai trò, thiếu PROFILE_READ hoặc chọn ghi mà thiếu READ của tài nguyên. `ADMIN_PERMISSIONS_IMMUTABLE` (403) khi cố sửa quyền ADMIN. `PERMISSION_MATRIX_STALE` (409) khi version cũ; tải lại rồi chọn lại trước khi lưu, không tự gửi lại bản cũ. `PERMISSION_MATRIX_UNAVAILABLE` (409) khi dòng cấu hình của role không tồn tại. Dòng thiếu/hỏng không cấp quyền mặc định khi kiểm quyền runtime.

`/api/auth/me.permissions` đọc quyền CSDL hiện hành, ADMIN luôn có toàn bộ danh mục 106 mã. Thay đổi ảnh hưởng mọi tài khoản cùng role trên cùng database DMS. Các máy dùng database riêng vẫn có ma trận riêng dù cùng dùng Keycloak; muốn đồng bộ quyền phải dùng chung backend/database.

Cập nhật (bản 0.11, 15/10/2026): Thêm hành động `APPROVE` và mã quyền `ROOM_TRANSFER_APPROVE` vào catalogue phân quyền, nâng tổng số quyền từ 105 lên **106** mã. Migration `V6__room_transfer_approve_permission.sql` bổ sung mã này vào danh sách quyền của role STAFF trong `role_permission_matrix`, nâng số quyền mặc định của STAFF từ 72 lên **73** quyền. Dòng change log bản 0.9 ghi nhận lịch sử 105 quyền tại thời điểm áp dụng V5 và được giữ nguyên.

### Ghi chú triển khai PR #13 (25/10/2026)

- Balance trả allowedActions theo quyền DEPOSIT_CREATE, phạm vi ghi và trạng thái. deposit-topup chỉ cho ACTIVE còn thiếu cọc; deposit-refund chỉ cho EXPIRED/TERMINATED có số dư dương bằng `refund_amount` của biên bản trả phòng và chưa hoàn. Cập nhật 0.22: chỉ GET chi tiết số dư tính allowedActions; item search-by-page trả danh sách rỗng. Student và Staff đọc tổng hợp ngoài đơn vị nhận danh sách rỗng. Backend vẫn kiểm tra lại mọi action.
- Các endpoint preview hóa đơn và `/api/me/debts` trong bảng thiết kế là kế hoạch, chưa triển khai. `/api/debts/*` (tra cứu và xuất) đã triển khai bằng `DebtService`. DebtQuery vẫn chỉ phục vụ lời gọi Service nội bộ; frontend không gọi /billing/debt/student/{id} hoặc /billing/debt/room/{id}.
- Xác nhận thanh toán hiện nhận payerUserId hoặc payerName và paymentMethod; thời điểm xác nhận lấy từ server. paidAt/note trong ví dụ thiết kế 4.15 chưa phải field đầu vào của DTO hiện tại.
