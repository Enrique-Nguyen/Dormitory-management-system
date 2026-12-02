package vn.edu.tlu.dms.billing.service;

import vn.edu.tlu.dms.billing.api.DebtDtos;
import vn.edu.tlu.dms.common.dto.PageResponse;
import vn.edu.tlu.dms.common.dto.SearchRequest;

/** Khai báo tra cứu và xuất báo cáo công nợ cho Staff theo phạm vi đơn vị (FR-BIL-11). */
public interface DebtService {

    /**
     * Công nợ theo sinh viên: phí phòng chưa đóng, khoản cần bù cọc khi hợp đồng còn hiệu lực và nợ
     * cọc sau trả phòng; lọc theo học kỳ, tòa, trạng thái hợp đồng và từ khóa.
     */
    PageResponse<DebtDtos.StudentDebt> searchStudentsByPage(SearchRequest request);

    /** Công nợ điện nước chưa đóng theo phòng; lọc theo tháng lập hóa đơn, tòa và mã phòng. */
    PageResponse<DebtDtos.RoomDebt> searchRoomsByPage(SearchRequest request);

    /** Xuất .xlsx theo cùng bộ lọc và phạm vi của hai API tra cứu; kind là STUDENT hoặc ROOM. */
    DebtDtos.Export export(String kind, SearchRequest filters);
}
