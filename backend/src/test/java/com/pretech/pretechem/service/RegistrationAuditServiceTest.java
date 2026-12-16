package com.pretech.pretechem.service;

import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.entity.RegisterAttempt;
import com.pretech.pretechem.mapper.RegisterAttemptMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RegistrationAuditServiceTest {

    private final RegisterAttemptMapper mapper = mock(RegisterAttemptMapper.class);
    private final RegistrationAuditService service = new RegistrationAuditService(mapper);

    @Test
    void recordsBothSuccessAndRejectedAttempts() {
        service.record("PLATFORM", "SN1", "L1108", "127.0.0.1", true, ResultCode.SUCCESS, "ok");
        service.record("PLATFORM", "SN2", "L1108", "127.0.0.1", false,
                ResultCode.SN_NOT_WHITELISTED, "SN 未登记");

        ArgumentCaptor<RegisterAttempt> captor = ArgumentCaptor.forClass(RegisterAttempt.class);
        verify(mapper, org.mockito.Mockito.times(2)).insert(captor.capture());
        List<RegisterAttempt> rows = captor.getAllValues();
        assertEquals("SUCCESS", rows.get(0).getResult());
        assertEquals(0, rows.get(0).getErrorCode());
        assertEquals("REJECTED", rows.get(1).getResult());
        assertEquals(40404, rows.get(1).getErrorCode());
        assertEquals("SN2", rows.get(1).getSn());
    }
}
