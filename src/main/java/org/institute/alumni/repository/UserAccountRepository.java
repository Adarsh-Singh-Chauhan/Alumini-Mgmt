package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);
    Optional<UserAccount> findByAlumnus(Alumnus alumnus);
    boolean existsByEmailIgnoreCase(String email);
    Optional<UserAccount> findByMobile(String mobile);
    boolean existsByMobile(String mobile);
    List<UserAccount> findByMobileIsNullAndAlumnusIsNotNull();
    java.util.List<UserAccount> findByRoleOrderByEmailAsc(org.institute.alumni.domain.Role role);
    java.util.List<UserAccount> findByRoleAndInstitutionOrderByEmailAsc(org.institute.alumni.domain.Role role, org.institute.alumni.domain.Institution institution);
    long countByRole(org.institute.alumni.domain.Role role);
}
