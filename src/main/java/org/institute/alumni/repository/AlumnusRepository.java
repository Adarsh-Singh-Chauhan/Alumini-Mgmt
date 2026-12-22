package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface AlumnusRepository extends JpaRepository<Alumnus, Long>, JpaSpecificationExecutor<Alumnus> {

    List<Alumnus> findByApprovedFalseOrderByCreatedAtDesc();
    List<Alumnus> findByApprovedFalseAndInstitutionOrderByCreatedAtDesc(org.institute.alumni.domain.Institution institution);
    List<Alumnus> findByApprovedTrueAndInstitutionOrderByFullNameAsc(org.institute.alumni.domain.Institution institution);
    long countByApprovedTrueAndInstitution(org.institute.alumni.domain.Institution institution);
    long countByApprovedFalseAndInstitution(org.institute.alumni.domain.Institution institution);
    List<Alumnus> findByInstitutionIsNull();
    long countByApprovedTrue();
    long countByApprovedFalse();
    List<Alumnus> findByChapters_IdAndApprovedTrueOrderByFullNameAsc(Long chapterId);
    Optional<Alumnus> findFirstByFullName(String fullName);
    List<Alumnus> findByApprovedTrueAndCityIgnoreCase(String city);

    @Query("select distinct a.country from Alumnus a where a.approved = true and a.country is not null order by a.country")
    List<String> distinctCountries();

    List<Alumnus> findByApprovedTrueOrderByFullNameAsc();
    long countByApprovedTrueAndEmailIsNotNull();
    long countByApprovedTrueAndCompanyIsNotNull();
    long countByApprovedTrueAndPhoneIsNotNull();

    @Query("select p.code, count(a) from Alumnus a join a.programme p where a.approved = true group by p.code order by count(a) desc")
    List<Object[]> countByProgramme();

    @Query("select b.year, count(a) from Alumnus a join a.batch b where a.approved = true group by b.year order by b.year")
    List<Object[]> countByBatchYear();

    @Query("select a.country, count(a) from Alumnus a where a.approved = true and a.country is not null group by a.country order by count(a) desc, a.country")
    List<Object[]> countByCountry();

    @Query("select a.city, count(a) from Alumnus a where a.approved = true and a.city is not null group by a.city order by count(a) desc, a.city")
    List<Object[]> countByCity();

    @Query("select a.company, count(a) from Alumnus a where a.approved = true and a.company is not null group by a.company order by count(a) desc, a.company")
    List<Object[]> countByCompany();
}
