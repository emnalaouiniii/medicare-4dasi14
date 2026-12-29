package tn.esprit.medicare.billing.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.medicare.billing.dto.InvoiceResponse;
import tn.esprit.medicare.billing.dto.PaymentDto;
import tn.esprit.medicare.billing.entity.Invoice;
import tn.esprit.medicare.billing.entity.Payment;

@Component
public class InvoiceMapper {

    public InvoiceResponse toResponse(Invoice i) {
        return toResponse(i, false);
    }

    public InvoiceResponse toResponse(Invoice i, boolean queued) {
        Payment p = i.getPayment();
        PaymentDto payment = p == null ? null : new PaymentDto(p.getId(), p.getMethod(), p.getAmount(), p.getPaidAt());
        return new InvoiceResponse(i.getId(), i.getPatientId(), i.getDoctorId(), i.getAppointmentId(),
                i.getAmount(), i.getIssueDate(), i.getStatus(), payment, queued);
    }
}
