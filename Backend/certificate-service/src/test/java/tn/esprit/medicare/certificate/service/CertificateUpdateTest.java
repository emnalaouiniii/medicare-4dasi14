package tn.esprit.medicare.certificate.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tn.esprit.medicare.certificate.client.UserClient;
import tn.esprit.medicare.certificate.dto.CertificateRequestUpdate;
import tn.esprit.medicare.certificate.entity.CertificateRequest;
import tn.esprit.medicare.certificate.enums.*;
import tn.esprit.medicare.certificate.exception.ConflictException;
import tn.esprit.medicare.certificate.repository.*;

class CertificateUpdateTest {
    final CertificateRequestRepository repo = mock(CertificateRequestRepository.class);
    final UserClient users = mock(UserClient.class);
    final CertificateService service = new CertificateService(repo, mock(CertificateRepository.class), users);
    final CertificateRequestUpdate update = new CertificateRequestUpdate(CertificateType.PRESENCE, " Motif ");
    final CertificateRequest request = new CertificateRequest();

    CertificateUpdateTest() {
        request.setPatientId(1L);
        when(repo.lockById(2L)).thenReturn(Optional.of(request));
        when(users.current("token")).thenReturn(new UserClient.CurrentUser(1L, "PATIENT"));
    }
    @Test void ownerCanUpdatePending() {
        service.updateRequest(2L, "token", update);
        verify(repo).save(request);
        assertEquals("Motif", request.getReason());
        assertEquals(CertificateType.PRESENCE, request.getType());
    }
    @Test void otherPatientCannotEdit() {
        request.setPatientId(3L);
        assertThrows(CertificateService.RequestForbidden.class, () -> service.updateRequest(2L,"token",update));
        verify(repo, never()).save(any());
    }
    @Test void processedRequestCannotChange() {
        request.setStatus(RequestStatus.APPROVED);
        assertThrows(ConflictException.class, () -> service.updateRequest(2L,"token",update));
        verify(repo, never()).save(any());
    }
}
