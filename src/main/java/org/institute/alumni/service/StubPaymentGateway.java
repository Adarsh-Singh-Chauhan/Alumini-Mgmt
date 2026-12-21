package org.institute.alumni.service;

import java.util.UUID;
import org.springframework.stereotype.Component;

/** Demo gateway: hands back a reference and takes no payment. */
@Component
public class StubPaymentGateway implements PaymentGateway {

    @Override
    public Receipt record(String fundSlug, String payerEmail, long amountRupees) {
        String reference = "DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new Receipt(reference, false);
    }
}
