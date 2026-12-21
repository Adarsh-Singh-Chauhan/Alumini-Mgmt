package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);
    Optional<UserAccount> findByAlumnus(Alumnus alumnus);
    boolean existsByEmailIgnoreCase(String email);
}
