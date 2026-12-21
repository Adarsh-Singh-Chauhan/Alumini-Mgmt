package org.institute.alumni.service;

import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Fund;
import org.institute.alumni.domain.Pledge;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.repository.PledgeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GivingService {

    private final FundRepository funds;
    private final PledgeRepository pledges;
    private final PaymentGateway gateway;

    public GivingService(FundRepository funds, PledgeRepository pledges, PaymentGateway gateway) {
        this.funds = funds;
        this.pledges = pledges;
        this.gateway = gateway;
    }

    /** Records the pledge and moves the fund's running total. No payment is taken in the demo. */
    @Transactional
    public Pledge pledge(Fund fund, PledgeForm form, Alumnus alumnus) {
        PaymentGateway.Receipt receipt = gateway.record(fund.getSlug(), form.getEmail().trim(), form.getAmountRupees());

        Pledge pledge = new Pledge();
        pledge.setFund(fund);
        pledge.setName(form.getName().trim());
        pledge.setEmail(form.getEmail().trim().toLowerCase());
        pledge.setAmountRupees(form.getAmountRupees());
        pledge.setNote(form.getNote() == null || form.getNote().isBlank() ? null : form.getNote().trim());
        pledge.setAlumnus(alumnus);
        pledge.setGatewayReference(receipt.reference());
        pledges.save(pledge);

        fund.setRaisedRupees(fund.getRaisedRupees() + form.getAmountRupees());
        fund.setDonors(fund.getDonors() + 1);
        funds.save(fund);
        return pledge;
    }
}
