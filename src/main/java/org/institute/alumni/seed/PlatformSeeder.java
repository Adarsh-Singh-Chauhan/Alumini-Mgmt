package org.institute.alumni.seed;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import org.institute.alumni.config.AppProperties;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Batch;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Programme;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.BatchRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The hierarchy on top of the demo data: the platform team's login, three institutions (the main college,
 * a school and a second college), their admins with different privileges, and a few members for each.
 * Runs once, when there is no super admin yet; it also moves members from before institutions existed
 * into the main college, so an older demo database keeps working.
 */
@Component
@Order(3)
public class PlatformSeeder implements CommandLineRunner {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(PlatformSeeder.class);

    private final InstitutionRepository institutions;
    private final UserAccountRepository accounts;
    private final AlumnusRepository alumni;
    private final ProgrammeRepository programmes;
    private final BatchRepository batches;
    private final PasswordEncoder encoder;
    private final AppProperties props;
    private java.util.List<org.springframework.data.jpa.repository.JpaRepository<? extends org.institute.alumni.domain.Owned, Long>> owned = java.util.List.of();

    /** The kinds of record an institution owns: reunions, chapters, funds, magazine issues and alumni news. */
    @org.springframework.beans.factory.annotation.Autowired
    void setOwned(org.institute.alumni.repository.ReunionRepository reunions, org.institute.alumni.repository.ChapterRepository chapters,
            org.institute.alumni.repository.FundRepository funds, org.institute.alumni.repository.MagazineIssueRepository issues,
            org.institute.alumni.repository.PersonOnTheMoveRepository people) {
        this.owned = java.util.List.of(reunions, chapters, funds, issues, people);
    }

    public PlatformSeeder(InstitutionRepository institutions, UserAccountRepository accounts, AlumnusRepository alumni,
            ProgrammeRepository programmes, BatchRepository batches, PasswordEncoder encoder, AppProperties props) {
        this.institutions = institutions;
        this.accounts = accounts;
        this.alumni = alumni;
        this.programmes = programmes;
        this.batches = batches;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // A member's phone number is also a way to sign in. A database made before that existed is filled in here.
        for (UserAccount account : accounts.findByMobileIsNullAndAlumnusIsNotNull()) {
            String mobile = org.institute.alumni.config.Phones.normalise(account.getAlumnus().getPhone());
            if (mobile != null && !accounts.existsByMobile(mobile)) {
                account.setMobile(mobile);
                accounts.saveAndFlush(account);
            }
        }
        if (accounts.countByRole(Role.SUPER_ADMIN) > 0) {
            return;
        }
        AppProperties.Demo demo = props.getDemo();

        // 1. The main college: everyone already in the demo belongs to it.
        Institution main = institution(props.getInstitute().getName(), props.getInstitute().getShortName(), Institution.Kind.COLLEGE, "Ahmedabad", "Gujarat");
        for (Alumnus a : alumni.findByInstitutionIsNull()) {
            a.setInstitution(main);
            accounts.findByAlumnus(a).ifPresent(acc -> acc.setInstitution(main));
        }
        for (org.springframework.data.jpa.repository.JpaRepository<? extends org.institute.alumni.domain.Owned, Long> repo : owned) {
            for (org.institute.alumni.domain.Owned record : repo.findAll()) {
                if (record.getInstitution() == null) {
                    record.setInstitution(main);
                }
            }
        }
        accounts.findByEmailIgnoreCase(demo.getAdminEmail()).ifPresent(admin -> {
            admin.setInstitution(main);
            admin.setDisplayName(main.getShortName() + " alumni office");
            admin.setPrivileges(EnumSet.allOf(Privilege.class));
        });

        // 2. A school, whose admin may approve members, read posts and run reunions, and nothing else.
        Institution school = institution("Sunrise Public School", "SPS", Institution.Kind.SCHOOL, "Indore", "Madhya Pradesh");
        admin(demo.getSchoolAdminEmail(), demo.getSchoolAdminPassword(), "SPS alumni office", school,
                EnumSet.of(Privilege.MEMBERS, Privilege.POSTS, Privilege.EVENTS));
        Programme xii = programme("Class XII", "School, Class XII");
        String[][] schoolPeople = {
            {"Ishaan Malviya", "2014", "Indore", "Software Engineer", "Flipkart"},
            {"Riya Choudhary", "2016", "Bengaluru", "Data Analyst", "Swiggy"},
            {"Kabir Joshi", "2012", "Pune", "Product Manager", "Zoho"},
            {"Sana Qureshi", "2018", "Indore", "Student, B.Tech", "IIT Indore"},
            {"Arnav Tiwari", "2010", "Hyderabad", "Backend Engineer", "Microsoft"},
            {"Meher Bansal", "2015", "Delhi", "UX Designer", "Paytm"},
        };
        for (String[] p : schoolPeople) {
            member(p[0], school, xii, Integer.parseInt(p[1]), p[2], p[3], p[4], true);
        }
        member("Devika Raghuvanshi", school, xii, 2019, "Bhopal", "Student", "MANIT Bhopal", false);
        member("Pranav Saxena", school, xii, 2017, "Indore", "Founder", "ChaiCode Labs", false);

        // 3. A second college, with a reports-only admin.
        Institution second = institution("Deccan College of Engineering", "DCE", Institution.Kind.COLLEGE, "Pune", "Maharashtra");
        admin(demo.getCollegeAdminEmail(), demo.getCollegeAdminPassword(), "DCE alumni office", second, EnumSet.of(Privilege.MEMBERS, Privilege.REPORTS));
        Programme btech = programmes.findAll().stream().filter(p -> p.getCode().equals("B.Tech")).findFirst().orElse(xii);
        member("Omkar Deshpande", second, btech, 2011, "Pune", "Engineering Manager", "Persistent Systems", true);
        member("Gauri Kulkarni", second, btech, 2013, "Mumbai", "Cloud Architect", "TCS", true);
        member("Siddhesh Pawar", second, btech, 2020, "Pune", "Graduate Engineer", "KPIT", false);

        // 4. The platform team itself.
        UserAccount superAdmin = new UserAccount();
        superAdmin.setEmail(demo.getSuperEmail().toLowerCase(Locale.ENGLISH));
        superAdmin.setPasswordHash(encoder.encode(demo.getSuperPassword()));
        superAdmin.setRole(Role.SUPER_ADMIN);
        superAdmin.setEnabled(true);
        superAdmin.setDisplayName("Team Bytes, platform team");
        accounts.save(superAdmin);
        LOG.info("Demo data is ready: {} institutions, {} alumni. The demo sign-ins are in README.md.", institutions.count(), alumni.count());
    }

    private Institution institution(String name, String shortName, Institution.Kind kind, String city, String state) {
        return institutions.findFirstByShortNameIgnoreCase(shortName).orElseGet(() -> {
            Institution i = new Institution();
            i.setName(name);
            i.setShortName(shortName);
            i.setKind(kind);
            i.setCity(city);
            i.setState(state);
            return institutions.save(i);
        });
    }

    private void admin(String email, String password, String name, Institution institution, EnumSet<Privilege> privileges) {
        if (accounts.existsByEmailIgnoreCase(email)) {
            return;
        }
        UserAccount a = new UserAccount();
        a.setEmail(email.toLowerCase(Locale.ENGLISH));
        a.setPasswordHash(encoder.encode(password));
        a.setRole(Role.ADMIN);
        a.setEnabled(true);
        a.setInstitution(institution);
        a.setDisplayName(name);
        a.setPrivileges(privileges);
        accounts.save(a);
    }

    private Programme programme(String code, String name) {
        List<Programme> all = programmes.findAll();
        return all.stream().filter(p -> p.getCode().equals(code)).findFirst().orElseGet(() -> {
            Programme p = new Programme();
            p.setCode(code);
            p.setName(name);
            return programmes.save(p);
        });
    }

    private void member(String name, Institution institution, Programme programme, int year, String city, String role,
            String company, boolean approved) {
        Batch batch = batches.findByYear(year).orElseGet(() -> {
            Batch b = new Batch();
            b.setYear(year);
            return batches.save(b);
        });
        Alumnus a = new Alumnus();
        a.setFullName(name);
        a.setInstitution(institution);
        a.setProgramme(programme);
        a.setBatch(batch);
        a.setRollNumber(institution.getShortName() + "/" + year + "/" + (100 + Math.abs(name.hashCode() % 800)));
        a.setCity(city);
        a.setCountry("India");
        a.setRoleTitle(role);
        a.setCompany(company);
        a.setEmail(name.toLowerCase(Locale.ENGLISH).replace(' ', '.') + "@alumni.example");
        a.setApproved(approved);
        alumni.save(a);
        if (!approved) {
            UserAccount acc = new UserAccount();
            acc.setEmail(a.getEmail());
            acc.setPasswordHash(encoder.encode(java.util.UUID.randomUUID().toString()));
            acc.setRole(Role.ALUMNUS);
            acc.setEnabled(false);
            acc.setAlumnus(a);
            acc.setInstitution(institution);
            accounts.save(acc);
        }
    }

}
