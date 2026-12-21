package org.institute.alumni.service;

/**
 * Where a real payment provider plugs in later. The demo ships with
 * {@link StubPaymentGateway}, which takes no money.
 */
public interface PaymentGateway {

    record Receipt(String reference, boolean moneyTaken) {}

    Receipt record(String fundSlug, String payerEmail, long amountRupees);
}
