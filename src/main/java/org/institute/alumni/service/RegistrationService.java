package org.institute.alumni.service;

import java.time.Year;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Batch;
import org.institute.alumni.domain.Programme;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.BatchRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final AlumnusRepository alumni;
    private final UserAccountRepository accounts;
    private final ProgrammeRepository programmes;
    private final BatchRepository batches;
    private final PasswordEncoder encoder;
    private org.institute.alumni.repository.InstitutionRepository institutions;

    @org.springframework.beans.factory.annotation.Autowired
    void setInstitutions(org.institute.alumni.repository.InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    private org.institute.alumni.repository.CustomAnswerRepository answers;

    @org.springframework.beans.factory.annotation.Autowired
    void setAnswers(org.institute.alumni.repository.CustomAnswerRepository answers) {
        this.answers = answers;
    }

    public RegistrationService(AlumnusRepository alumni, UserAccountRepository accounts, ProgrammeRepository programmes,
            BatchRepository batches, PasswordEncoder encoder) {
        this.alumni = alumni;
        this.accounts = accounts;
        this.programmes = programmes;
        this.batches = batches;
        this.encoder = encoder;
    }

    public boolean emailTaken(String email) {
        return email != null && accounts.existsByEmailIgnoreCase(email.trim());
    }

    public boolean mobileTaken(String mobile) {
        return mobile != null && accounts.existsByMobile(mobile);
    }

    public boolean yearAllowed(Integer year) {
        return year != null && year >= 1960 && year <= Year.now().getValue();
    }

    /** Creates the alumnus and a sign-in that stays switched off until the office approves it. */
    @Transactional
    public Alumnus register(RegistrationForm form) {
        Programme programme = programmes.findById(form.getProgrammeId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown programme"));
        Batch batch = batches.findByYear(form.getBatchYear()).orElseGet(() -> {
            Batch b = new Batch();
            b.setYear(form.getBatchYear());
            return batches.save(b);
        });

        org.institute.alumni.domain.Institution institution = institutions.findById(form.getInstitutionId())
                .filter(i -> i.isActive())
                .orElseThrow(() -> new IllegalArgumentException("Unknown institution"));

        Alumnus a = new Alumnus();
        a.setInstitution(institution);
        a.setFullName(form.getFullName().trim());
        a.setProgramme(programme);
        a.setBatch(batch);
        a.setRollNumber(form.getRollNumber().trim());
        a.setEmail(form.getEmail().trim().toLowerCase());
        a.setCity(form.getCity().trim());
        a.setCountry(form.getCountry().trim());
        String mobile = org.institute.alumni.config.Phones.normalise(form.getMobile());
        a.setPhone(org.institute.alumni.config.Phones.pretty(mobile));
        a.setApproved(false);
        alumni.save(a);

        UserAccount account = new UserAccount();
        account.setEmail(a.getEmail());
        account.setMobile(mobile);
        // No password was chosen (the member registered with Google): store one that nobody knows.
        String password = form.getPassword() == null || form.getPassword().isBlank() ? unknowable() : form.getPassword();
        account.setPasswordHash(encoder.encode(password));
        account.setRole(Role.ALUMNUS);
        account.setEnabled(false);
        account.setAlumnus(a);
        account.setInstitution(institution);
        accounts.save(account);
        return a;
    }

    private static String unknowable() {
        byte[] bytes = new byte[32];
        new java.security.SecureRandom().nextBytes(bytes);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Transactional
    public void approve(Long alumnusId) {
        Alumnus a = alumni.findById(alumnusId).orElseThrow();
        a.setApproved(true);
        accounts.findByAlumnus(a).ifPresent(account -> account.setEnabled(true));
    }

    /**
     * A member added by the platform team or an office, not by registering: the record is approved and the
     * login works straight away with the password given.
     */
    @Transactional
    public Alumnus addApproved(RegistrationForm form) {
        Alumnus made = register(form);
        approve(made.getId());
        return made;
    }

    /** Only registrations that are still waiting can be turned away. */
    @Transactional
    public void reject(Long alumnusId) {
        Alumnus a = alumni.findById(alumnusId).orElseThrow();
        if (a.isApproved()) {
            throw new IllegalStateException("This member is already approved");
        }
        accounts.findByAlumnus(a).ifPresent(accounts::delete);
        answers.deleteByAlumnus(a);
        alumni.delete(a);
    }
}
