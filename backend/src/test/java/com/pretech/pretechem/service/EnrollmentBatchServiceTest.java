package com.pretech.pretechem.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pretech.pretechem.dto.BatchTokenVO;
import com.pretech.pretechem.dto.CreateBatchRequest;
import com.pretech.pretechem.entity.EnrollmentBatch;
import com.pretech.pretechem.entity.Tenant;
import com.pretech.pretechem.mapper.EnrollmentBatchMapper;
import com.pretech.pretechem.mapper.TenantMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EnrollmentBatchServiceTest {

    private final EnrollmentBatchMapper batchMapper = mock(EnrollmentBatchMapper.class);
    private final TenantMapper tenantMapper = mock(TenantMapper.class);
    private final EnrollmentBatchService service =
            new EnrollmentBatchService(batchMapper, tenantMapper, 1.05, 720);
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void createStoresHashOnlyAndBuildsProvisioningJson() throws Exception {
        Tenant tenant = new Tenant();
        tenant.setCode("PLATFORM");
        when(tenantMapper.selectById(1L)).thenReturn(tenant);

        CreateBatchRequest req = new CreateBatchRequest();
        req.setModel("L1108");
        req.setBatchSize(100);

        BatchTokenVO vo = service.create(1L, 2L, req);

        ArgumentCaptor<EnrollmentBatch> captor = ArgumentCaptor.forClass(EnrollmentBatch.class);
        verify(batchMapper).insert(captor.capture());
        EnrollmentBatch saved = captor.getValue();

        assertEquals(105, vo.getMaxActivations());
        assertEquals("ACTIVE", saved.getStatus());
        assertEquals(0, saved.getActivatedCount());
        String expectedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(vo.getEnrollmentToken().getBytes(StandardCharsets.UTF_8)));
        assertEquals(expectedHash, saved.getTokenHash());
        assertNotEquals(vo.getEnrollmentToken(), saved.getTokenHash());

        JsonNode root = json.readTree(vo.getProvisioningJson());
        JsonNode extras = root.get("android.app.extra.PROVISIONING_ADMIN_EXTRAS_BUNDLE");
        assertEquals(vo.getEnrollmentToken(), extras.get("enrollmentToken").asText());
        assertEquals("PLATFORM", extras.get("tenantCode").asText());
        assertTrue(root.get("android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED").asBoolean());
        assertTrue(root.get("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION")
                .asText().contains("<外部 APK 下载地址>"));
        assertTrue(root.get("android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM")
                .asText().startsWith("<"));
        assertTrue(root.get("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM")
                .asText().startsWith("<"));
    }
}
