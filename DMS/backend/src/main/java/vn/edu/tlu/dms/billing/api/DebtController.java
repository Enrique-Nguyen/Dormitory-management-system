package vn.edu.tlu.dms.billing.api;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.tlu.dms.billing.service.DebtService;
import vn.edu.tlu.dms.common.constants.DmsConstants.DebtReport;
import vn.edu.tlu.dms.common.constants.DmsConstants.Permission;
import vn.edu.tlu.dms.common.dto.PageResponse;
import vn.edu.tlu.dms.common.dto.SearchRequest;
import vn.edu.tlu.dms.common.security.RequirePrivilege;

@RestController
public class DebtController {

    private final DebtService service;

    public DebtController(DebtService service) {
        this.service = service;
    }

    @RequirePrivilege(Permission.INVOICE_READ)
    @PostMapping("/api/debts/students/search-by-page")
    public PageResponse<DebtDtos.StudentDebt> searchStudentsByPage(
            @Valid @RequestBody SearchRequest request) {
        return service.searchStudentsByPage(request);
    }

    @RequirePrivilege(Permission.INVOICE_READ)
    @PostMapping("/api/debts/rooms/search-by-page")
    public PageResponse<DebtDtos.RoomDebt> searchRoomsByPage(
            @Valid @RequestBody SearchRequest request) {
        return service.searchRoomsByPage(request);
    }

    /**
     * Xuất .xlsx theo bộ lọc của hai API trên. Dùng POST để gửi bộ lọc trong body như các màn
     * danh sách khác; kind là STUDENT hoặc ROOM.
     */
    @RequirePrivilege(Permission.INVOICE_READ)
    @PostMapping("/api/debts/export")
    public ResponseEntity<byte[]> export(
            @RequestParam String kind, @Valid @RequestBody SearchRequest filters) {
        var result = service.export(kind, filters);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(DebtReport.CONTENT_TYPE))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(result.fileName())
                                .build()
                                .toString())
                .body(result.content());
    }
}
