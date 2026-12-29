package tn.esprit.medicare.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

final class OpenApiExamples {
    private static final JsonNode EXAMPLES;
    static {
        try {
            EXAMPLES = new ObjectMapper().readTree("""
                {
                  "AppointmentRequest": {
                    "patientId": 1,
                    "doctorId": 2,
                    "availabilityId": 3,
                    "reason": "Consultation fictive"
                  },
                  "InvoiceRequest": {
                    "patientId": 1,
                    "doctorId": 2,
                    "appointmentId": 1,
                    "amount": 60
                  },
                  "PaymentRequest": {
                    "method": "CASH"
                  },
                  "CertificateRequestCreate": {
                    "patientId": 1,
                    "doctorId": 2,
                    "type": "PRESENCE",
                    "reason": "Justificatif de présence"
                  },
                  "CertificateRequestUpdate": {
                    "type": "PRESENCE",
                    "reason": "Motif modifié"
                  },
                  "PatientQuestionnaireRequest": {
                    "patientId": 1,
                    "doctorId": 2,
                    "appointmentId": 1,
                    "symptoms": "Simulation"
                  },
                  "MedicalRecordRequest": {
                    "patientId": 1,
                    "antecedents": [],
                    "allergies": []
                  },
                  "NotificationRequest": {
                    "recipientId": "1",
                    "type": "OTHER",
                    "channel": "IN_APP",
                    "subject": "Démo",
                    "message": "Test AWD"
                  },
                  "PrescriptionRequest": {
                    "patientId": 1,
                    "doctorId": 2,
                    "appointmentId": 1,
                    "items": [
                      {
                        "medicationName": "TEST",
                        "dosage": "Simulation"
                      }
                    ]
                  },
                  "AvailabilityRequest": {
                    "date": "2030-10-23",
                    "startTime": "09:00",
                    "endTime": "09:30"
                  }
                }
                """);
        } catch (java.io.IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    static void apply(ObjectNode schemas) {
        schemas.fields().forEachRemaining(entry -> {
            if (entry.getValue() instanceof ObjectNode schema && !schema.has("example")
                    && EXAMPLES.has(entry.getKey())) {
                schema.set("example", EXAMPLES.get(entry.getKey()).deepCopy());
            }
        });
    }
}
