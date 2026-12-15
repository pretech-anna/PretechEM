package com.pretech.pretechem.controller;

import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.dto.EnrollRequest;
import com.pretech.pretechem.dto.EnrollResponse;
import com.pretech.pretechem.service.EnrollmentService;
import com.pretech.pretechem.service.HeartbeatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 设备端接口。注册匿名，心跳需设备 token。 */
@RestController
public class DeviceApiController {

    private final EnrollmentService enrollmentService;
    private final HeartbeatService heartbeatService;

    public DeviceApiController(EnrollmentService enrollmentService, HeartbeatService heartbeatService) {
        this.enrollmentService = enrollmentService;
        this.heartbeatService = heartbeatService;
    }

    @PostMapping("/auth/enroll")
    public Result<EnrollResponse> enroll(@Valid @RequestBody EnrollRequest req, HttpServletRequest http) {
        return Result.success(enrollmentService.enroll(req, http.getRemoteAddr()));
    }

    @PostMapping("/devices/{id}/heartbeat")
    public Result<Void> heartbeat(@PathVariable("id") Long id,
                                  @RequestBody(required = false) HeartbeatBody body) {
        heartbeatService.heartbeat(id, body == null ? null : body.getOwnerPackage(),
                body == null ? null : body.getOwnerClass());
        return Result.success();
    }

    /** 心跳请求体：只取 M1 需要的字段，其余字段忽略但允许提交。 */
    public static class HeartbeatBody {
        private String ownerPackage;
        private String ownerClass;
        public String getOwnerPackage() { return ownerPackage; }
        public void setOwnerPackage(String v) { this.ownerPackage = v; }
        public String getOwnerClass() { return ownerClass; }
        public void setOwnerClass(String v) { this.ownerClass = v; }
    }
}
