package com.pretech.pretechem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnrollResponse {
    private Long deviceId;
    private Long tenantId;
    private String deviceToken;
    private String refreshToken;
    private Long expiresIn;
    private Long heartbeatSec;
    private Long policyVersion;
}
