import { Role } from './authorization'
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  CloseCircleOutlined,
  EditOutlined,
  FileSearchOutlined,
  InboxOutlined,
  LockOutlined,
  MinusCircleOutlined,
  PlayCircleOutlined,
  SafetyCertificateOutlined,
  SendOutlined,
  StopOutlined,
  ToolOutlined,
  UserSwitchOutlined,
  WarningOutlined,
} from '@ant-design/icons'
import type { ComponentType } from 'react'
import type { AssetCondition } from '../services/api/checkout'
import type { PendingItemType } from '../services/api/contract'
import type { MaintenanceCause } from '../services/api/maintenance'

/** Mã kết quả import dùng chung với API, nhãn nằm trong registry resources. */
export const StudentImportResult = { ERROR: 'ERROR', EXISTS: 'EXISTS' } as const

// Nguồn duy nhất cho nhãn, màu, icon của mọi trạng thái (UI/UX mục 2.2).
// Người dùng không bao giờ thấy enum tiếng Anh. Khóa theo (entity, status) vì một enum
// có thể mang nghĩa khác nhau: ASSIGNED ở đơn là "Đã giữ chỗ", ở ticket là "Đã giao KTV".

// ---- Lớp 1: trạng thái lưu trong CSDL → badge đặc -------------------------------------------

export type StatusColor =
  'gray' | 'blue' | 'cyan' | 'purple' | 'orange' | 'green' | 'red'

/** Nền đặc, chữ trắng; mọi mã màu đạt tương phản ≥ 4.5:1 (UI/UX 2.1a). */
export const statusColors: Record<StatusColor, string> = {
  gray: '#4B5563',
  blue: '#1D4ED8',
  cyan: '#0E7490',
  purple: '#7E22CE',
  orange: '#B45309',
  green: '#15803D',
  red: '#B91C1C',
}

type IconType = ComponentType<{ 'aria-hidden'?: boolean }>

export interface StatusStyle {
  label: string
  color: StatusColor
  icon: IconType
}

export type StatusEntity =
  'application' | 'contract' | 'ticket' | 'invoice' | 'request' | 'storage'

const s = (label: string, color: StatusColor, icon: IconType): StatusStyle => ({
  label,
  color,
  icon,
})

export const statusConfig: Record<StatusEntity, Record<string, StatusStyle>> = {
  application: {
    DRAFT: s('Nháp', 'gray', EditOutlined),
    SUBMITTED: s('Đã gửi', 'blue', SendOutlined),
    APPROVED: s('Đã duyệt', 'cyan', CheckCircleOutlined),
    ASSIGNED: s('Đã giữ chỗ', 'purple', LockOutlined),
    REJECTED: s('Bị từ chối', 'red', CloseCircleOutlined),
    CANCELLED: s('Đã hủy', 'gray', StopOutlined),
  },
  contract: {
    PENDING: s('Chờ kích hoạt', 'orange', ClockCircleOutlined),
    ACTIVE: s('Đang hiệu lực', 'green', CheckCircleOutlined),
    EXPIRED: s('Đã kết thúc', 'gray', MinusCircleOutlined),
    TERMINATED: s('Chấm dứt trước hạn', 'gray', MinusCircleOutlined),
    CANCELLED: s('Đã hủy', 'gray', StopOutlined),
  },
  ticket: {
    OPEN: s('Chờ xử lý', 'blue', ClockCircleOutlined),
    ASSIGNED: s('Đã giao KTV', 'purple', UserSwitchOutlined),
    IN_PROGRESS: s('Đang sửa', 'orange', ToolOutlined),
    RESOLVED: s('Chờ nghiệm thu', 'cyan', FileSearchOutlined),
    CLOSED: s('Đã đóng', 'green', SafetyCertificateOutlined),
    REJECTED: s('Bị từ chối', 'red', CloseCircleOutlined),
    CANCELLED: s('Đã hủy', 'gray', StopOutlined),
  },
  invoice: {
    UNPAID: s('Chưa thanh toán', 'orange', ClockCircleOutlined),
    PAID: s('Đã thanh toán', 'green', CheckCircleOutlined),
  },
  // Yêu cầu gia hạn, chuyển phòng, lựa chọn hè
  request: {
    PENDING: s('Chờ duyệt', 'orange', ClockCircleOutlined),
    APPROVED: s('Đã duyệt', 'green', CheckCircleOutlined),
    REJECTED: s('Bị từ chối', 'red', CloseCircleOutlined),
    CANCELLED: s('Đã hủy', 'gray', StopOutlined),
  },
  // Phiếu gửi đồ: suy từ returned_at (null = đang gửi), khóa theo StorageState
  storage: {
    STORED: s('Đang gửi', 'orange', ClockCircleOutlined),
    RETURNED: s('Đã nhận', 'green', CheckCircleOutlined),
  },
}

/** Trạng thái hiển thị của phiếu gửi đồ; CSDL chỉ lưu returned_at. */
export const StorageState = { STORED: 'STORED', RETURNED: 'RETURNED' } as const

const unknownStatus = (status: string): StatusStyle => ({
  label: status,
  color: 'gray',
  icon: PlayCircleOutlined,
})

export function getStatus(entity: StatusEntity, status: string): StatusStyle {
  const found = statusConfig[entity]?.[status]
  if (found) return found
  if (import.meta.env.DEV)
    console.warn(`statusConfig thiếu (${entity}, ${status})`)
  return unknownStatus(status)
}

// ---- Lớp 2: nhãn suy ra → chip viền + icon, đặt cạnh badge, không thay thế nó ---------------
// Không lưu trong CSDL; backend tính (BR-08) và trả về mã trong `labels` của hợp đồng (API Spec mục 6), nên khóa
// của hợp đồng trùng mã API. Frontend không tự tính ngưỡng (ngưỡng nằm ở system_config).

export type DerivedTone = 'warning' | 'danger' | 'neutral'

export const derivedToneColors: Record<DerivedTone, string> = {
  warning: '#B45309',
  danger: '#B91C1C',
  neutral: '#4B5563',
}

export interface DerivedStyle {
  label: string
  tone: DerivedTone
  icon: IconType
}

export type DerivedLabel =
  | 'EXPIRING'
  | 'OVERDUE_MOVE_OUT'
  | 'SUMMER_LEAVE'
  | 'INVOICE_OVERDUE'
  | 'TOPUP_OVERDUE'

export const derivedLabels: Record<DerivedLabel, DerivedStyle> = {
  EXPIRING: { label: 'Sắp hết hạn', tone: 'warning', icon: WarningOutlined },
  OVERDUE_MOVE_OUT: {
    label: 'Quá hạn trả phòng',
    tone: 'danger',
    icon: WarningOutlined,
  },
  SUMMER_LEAVE: { label: 'Tạm rời hè', tone: 'neutral', icon: InboxOutlined },
  INVOICE_OVERDUE: { label: 'Quá hạn', tone: 'danger', icon: WarningOutlined },
  TOPUP_OVERDUE: {
    label: 'Quá hạn bù cọc',
    tone: 'danger',
    icon: WarningOutlined,
  },
}

// ---- Lớp 3: phòng và giường → hai thuộc tính tách biệt --------------------------------------

export const roomOperation: Record<
  string,
  { label: string; color: StatusColor }
> = {
  ACTIVE: { label: 'Hoạt động', color: 'green' },
  MAINTENANCE: { label: 'Bảo trì', color: 'orange' },
  INACTIVE: { label: 'Ngừng sử dụng', color: 'gray' },
  CLOSED: { label: 'Đóng', color: 'gray' },
}

/** Giới tính của phòng (room.gender). */
export const roomGender: Record<string, string> = {
  M: 'Nam',
  F: 'Nữ',
  MIXED: 'Nam và nữ',
  SINGLE: 'Giường đơn',
  BUNK: 'Giường tầng',
  UPPER: 'Tầng trên',
  LOWER: 'Tầng dưới',
}

export const bedOperation: Record<string, { label: string }> = {
  ACTIVE: { label: 'Hoạt động' },
  BROKEN: { label: 'Hỏng' },
  RETIRED: { label: 'Ngừng dùng' },
}

/** Chiếm dụng giường (tính ra, không lưu): màu nền ô giường trắng / vàng nhạt / xanh. */
export type BedOccupancy = 'FREE' | 'HELD' | 'OCCUPIED'

export const bedOccupancy: Record<
  BedOccupancy,
  { label: string; background: string; border: string }
> = {
  FREE: { label: 'Trống', background: 'var(--color-surface)', border: 'var(--color-border)' },
  HELD: { label: 'Đang giữ', background: 'var(--color-warning-bg)', border: 'var(--color-warning-border)' },
  OCCUPIED: { label: 'Đang ở', background: 'var(--color-success-bg)', border: 'var(--color-success-border)' },
}

/** Loại phân phòng mở → chiếm dụng giường: giữ chỗ (HOLD) hoặc đang ở (STAY). */
export const assignmentOccupancy: Record<'HOLD' | 'STAY', BedOccupancy> = {
  HOLD: 'HELD',
  STAY: 'OCCUPIED',
}

/** Loại phân phòng mở của lịch sử phân giường (khớp `room_assignment_history.kind`). */
export type AssignmentKind = keyof typeof assignmentOccupancy

/** Nhãn chiếm dụng giường (Đang giữ / Đang ở) theo loại phân phòng mở. */
export function assignmentLabel(kind: AssignmentKind) {
  return bedOccupancy[assignmentOccupancy[kind]].label
}

/** Trạng thái vận hành giường dùng ngoài bảng nhãn (khớp `bed.status`). */
export const BED_STATUS = { BROKEN: 'BROKEN' } as const

/** Mã hành động của yêu cầu chuyển phòng trong `allowedActions` (khớp API-Spec mục 4.7). */
export const TRANSFER_ACTION = {
  APPROVE: 'approve',
  REJECT: 'reject',
  CANCEL: 'cancel',
} as const

/** Nhãn giá trị dùng chung cho bảng/form CRUD; trang nghiệp vụ không tạo bản sao riêng. */
export const crudValueLabels: Record<string, string> = {
  ACTIVE: 'Hoạt động',
  BROKEN: 'Hỏng',
  RETIRED: 'Ngừng dùng',
  CLOSED: 'Đã đóng',
  MAINTENANCE: 'Bảo trì',
  DRAFT: 'Nháp',
  SUBMITTED: 'Đã nộp',
  APPROVED: 'Đã duyệt',
  REJECTED: 'Từ chối',
  CANCELLED: 'Đã hủy',
  PENDING: 'Chờ xử lý',
  UNPAID: 'Chưa thanh toán',
  PAID: 'Đã thanh toán',
  M: 'Nam',
  F: 'Nữ',
  [Role.STAFF]: 'Quản lý',
  [Role.ADMIN]: 'Quản trị',
  [Role.STUDENT]: 'Sinh viên',
  [Role.TECHNICIAN]: 'Kỹ thuật viên',
  ROOM_FEE: 'Phí phòng',
  UTILITY: 'Điện nước',
  ELECTRIC: 'Điện',
  WATER: 'Nước',
  ADJUSTMENT: 'Điều chỉnh',
  LOW: 'Thấp',
  MEDIUM: 'Vừa',
  HIGH: 'Cao',
  OPEN: 'Mở',
  FURNITURE: 'Nội thất',
  DOOR_LOCK: 'Cửa/khóa',
  OTHER: 'Khác',
  STAY: 'Ở hè',
  TEMP_LEAVE: 'Tạm rời hè',
  LEAVE: 'Rời KTX',
}

/** Đối tượng giới tính của tòa (khớp CHECK `building.gender_policy`). */
export const buildingGenderLabels: Record<string, string> = { M: 'Nam', F: 'Nữ', MIXED: 'Nam và nữ' }

/** Kiểu giường của loại phòng (khớp CHECK `room_type.bed_style`). */
export const bedStyleLabels: Record<string, string> = { BUNK: 'Giường tầng', SINGLE: 'Giường đơn' }

/** Vị trí giường (khớp CHECK `bed.position`). */
export const bedPositionLabels: Record<string, string> = { LOWER: 'Tầng dưới', UPPER: 'Tầng trên', SINGLE: 'Giường đơn' }

/** Hướng phòng (khớp CHECK `room.orientation`). */
export const orientationLabels: Record<string, string> = {
  N: 'Bắc', S: 'Nam', E: 'Đông', W: 'Tây', NE: 'Đông Bắc', NW: 'Tây Bắc', SE: 'Đông Nam', SW: 'Tây Nam',
}

/** Loại học kỳ hiển thị trên form/danh sách (khớp CHECK `semester.type`). */
export const semesterTypeLabels: Record<string, string> = { HK1: 'Học kỳ 1', HK2: 'Học kỳ 2', SUMMER: 'Học kỳ hè' }

/** Cấp hành chính của quê quán theo mô hình hai cấp (khớp CHECK `hometown.admin_level`). */
export const adminLevelLabels: Record<string, string> = { PROVINCE: 'Tỉnh/Thành phố', COMMUNE: 'Xã/Phường/Đặc khu' }

/** Khu vực ưu tiên tuyển sinh (khớp CHECK `hometown.priority_area`). */
export const priorityAreaLabels: Record<string, string> = {
  KV1: 'Khu vực 1', KV2NT: 'Khu vực 2 nông thôn', KV2: 'Khu vực 2', KV3: 'Khu vực 3',
}

/** Phạm vi áp dụng tiện nghi (khớp CHECK `amenity.applies_to`). */
export const amenityScopeLabels: Record<string, string> = { ROOM: 'Phòng', BUILDING: 'Tòa nhà', BOTH: 'Phòng và tòa nhà' }

/** Mức độ mặc định của hạng mục sửa chữa (khớp CHECK `maintenance_category.default_severity`). */
export const severityLabels: Record<string, string> = { LOW: 'Thấp', MEDIUM: 'Trung bình', HIGH: 'Cao' }

/** Kỹ năng xử lý của hạng mục sửa chữa (khớp CHECK `maintenance_category.skill`). */
export const repairSkillLabels: Record<string, string> = {
  ELECTRIC: 'Điện', PLUMBING: 'Cấp thoát nước', CARPENTRY: 'Mộc/nội thất',
  HVAC: 'Điều hòa/thông gió', NETWORK: 'Mạng', GENERAL: 'Tổng hợp',
}

/** Quy tắc tự nhận diện diện ưu tiên (khớp CHECK `priority_category.auto_rule`). */
export const priorityAutoRuleLabels: Record<string, string> = {
  NONE: 'Không tự động', ETHNIC_MINORITY: 'Dân tộc thiểu số', HARDSHIP_AREA: 'Vùng đặc biệt khó khăn',
}

/** Mã hành động ticket sửa chữa, khớp DmsConstants.BusinessAction và allowedActions (API Spec 4.11). */
export const MaintenanceAction = {
  ASSIGN: 'assign',
  REJECT: 'reject',
  ACCEPT: 'accept',
  REOPEN: 'reopen',
  CANCEL: 'cancel',
  START: 'start',
  ADD_NOTE: 'add-note',
  RESOLVE: 'resolve',
  CONCLUDE: 'conclude',
} as const

export type MaintenanceAction =
  (typeof MaintenanceAction)[keyof typeof MaintenanceAction]

export const maintenanceActionLabels: Record<MaintenanceAction, string> = {
  [MaintenanceAction.ASSIGN]: 'Giao kỹ thuật viên',
  [MaintenanceAction.REJECT]: 'Từ chối',
  [MaintenanceAction.ACCEPT]: 'Nghiệm thu',
  [MaintenanceAction.REOPEN]: 'Mở lại',
  [MaintenanceAction.CANCEL]: 'Hủy ticket',
  [MaintenanceAction.START]: 'Bắt đầu sửa chữa',
  [MaintenanceAction.ADD_NOTE]: 'Ghi chú tiến độ',
  [MaintenanceAction.RESOLVE]: 'Hoàn thành sửa chữa',
  [MaintenanceAction.CONCLUDE]: 'Kết luận xử lý',
}

/** Nguyên nhân kết luận ticket. */
export const maintenanceCauseLabels: Record<MaintenanceCause, string> = {
  WEAR: 'Hao mòn tự nhiên',
  MISUSE: 'Do sử dụng sai',
}

/** Tình trạng tài sản khi trả phòng. */
export const assetConditionLabels: Record<AssetCondition, string> = {
  OK: 'Bình thường',
  DAMAGED: 'Có hư hỏng',
}

type PendingItemTypeCode = (typeof PendingItemType)[keyof typeof PendingItemType]

/** Nhãn loại việc trong hộp yêu cầu chờ xử lý; thứ tự khai báo là thứ tự bộ lọc. */
export const pendingItemTypeLabels: Partial<Record<PendingItemTypeCode, string>> = {
  APPLICATION: 'Đơn đăng ký',
  EXTENSION: 'Gia hạn',
  TRANSFER: 'Chuyển phòng',
  SUMMER_CHOICE: 'Lựa chọn hè',
  CONTRACT: 'Hợp đồng chờ kích hoạt',
}

/** Mã nghiệp vụ billing giữ nguyên hợp đồng API. */
export const InvoiceType = { ROOM_FEE: 'ROOM_FEE', UTILITY: 'UTILITY' } as const
export const PaymentMethod = { CASH: 'CASH', TRANSFER: 'TRANSFER' } as const
export const ContractStatus = {
  PENDING: 'PENDING', ACTIVE: 'ACTIVE', EXPIRED: 'EXPIRED',
  TERMINATED: 'TERMINATED', CANCELLED: 'CANCELLED',
} as const
/** Trạng thái phòng khớp `DmsConstants.RoomStatus`. */
export const RoomStatus = {
  ACTIVE: 'ACTIVE', MAINTENANCE: 'MAINTENANCE', CLOSED: 'CLOSED',
} as const
/** Giới tính khai trên phòng khớp `DmsConstants.Gender`. */
export const RoomGender = { M: 'M', F: 'F' } as const
/** Trạng thái yêu cầu ở lại (gia hạn, chuyển phòng) khớp `DmsConstants.StayRequestStatus`. */
export const StayRequestStatus = {
  PENDING: 'PENDING', APPROVED: 'APPROVED', REJECTED: 'REJECTED', CANCELLED: 'CANCELLED',
} as const
/** Trạng thái lựa chọn hè khớp `DmsConstants.SummerStatus`; CANCELLED là sinh viên tự rút. */
export const SummerStatus = {
  PENDING: 'PENDING', APPROVED: 'APPROVED', REJECTED: 'REJECTED', CANCELLED: 'CANCELLED',
} as const
/** Loại đợt đăng ký khớp `DmsConstants.RegistrationKind`. */
export const RegistrationKind = { REGULAR: 'REGULAR', SUMMER: 'SUMMER' } as const
/** Loại học kỳ khớp `DmsConstants.SemesterType`. */
export const SemesterType = { HK1: 'HK1', HK2: 'HK2', SUMMER: 'SUMMER' } as const
/** Trạng thái phiếu bảo trì khớp `DmsConstants.MaintenanceStatus`. */
export const MaintenanceStatus = {
  OPEN: 'OPEN', ASSIGNED: 'ASSIGNED', IN_PROGRESS: 'IN_PROGRESS', RESOLVED: 'RESOLVED',
  CLOSED: 'CLOSED', REJECTED: 'REJECTED', CANCELLED: 'CANCELLED',
} as const
export const DepositType = {
  DEPOSIT: 'DEPOSIT', DEDUCTION: 'DEDUCTION', TOPUP: 'TOPUP', REFUND: 'REFUND',
} as const
export const depositTransactionLabels: Record<string, string> = {
  [DepositType.DEPOSIT]: 'Thu cọc ban đầu', [DepositType.DEDUCTION]: 'Trừ cọc',
  [DepositType.TOPUP]: 'Nộp bù cọc', [DepositType.REFUND]: 'Hoàn cọc',
}

export const InvoiceStatus = { UNPAID: 'UNPAID', PAID: 'PAID' } as const
export const BillingAction = {
  EDIT: 'edit', DELETE: 'delete',
  CONFIRM_PAYMENT: 'confirm-payment', ADD_ADJUSTMENT: 'add-adjustment',
  DEPOSIT_TOPUP: 'deposit-topup', DEPOSIT_REFUND: 'deposit-refund',
} as const
