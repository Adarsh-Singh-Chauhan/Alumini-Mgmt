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
    long countByApprovedTrueAndCreatedAtAfter(java.time.LocalDateTime after);
    long countByApprovedFalse();
    List<Alumnus> findByChapters_IdAndApprovedTrueOrderByFullNameAsc(Long chapterId);
    Optional<Alumnus> findFirstByFullName(String fullName);

    Optional<Alumnus> findFirstByEmailIgnoreCase(String email);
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

    /* Counts for the reports pages. Every row starts with the institution's id, so one query serves an
       admin's own institution and the platform team's view of all of them. */
    @Query("select a.institution.id, a.createdAt from Alumnus a where a.approved = true and a.createdAt >= :from")
    List<Object[]> joinedSince(@org.springframework.data.repository.query.Param("from") java.time.LocalDateTime from);

    @Query("select a.institution.id, a.approved, count(a), count(a.email), count(a.company), count(a.phone) from Alumnus a group by a.institution.id, a.approved")
    List<Object[]> recordCounts();

    @Query("select a.institution.id, p.code, count(a) from Alumnus a join a.programme p where a.approved = true group by a.institution.id, p.code")
    List<Object[]> programmeCounts();

    @Query("select a.institution.id, b.year, count(a) from Alumnus a join a.batch b where a.approved = true group by a.institution.id, b.year")
    List<Object[]> batchYearCounts();

    @Query("select a.institution.id, a.city, count(a) from Alumnus a where a.approved = true and a.city is not null group by a.institution.id, a.city")
    List<Object[]> cityCounts();

    @Query("select a.institution.id, a.country, count(a) from Alumnus a where a.approved = true and a.country is not null group by a.institution.id, a.country")
    List<Object[]> countryCounts();

    @Query("select a.institution.id, a.company, count(a) from Alumnus a where a.approved = true and a.company is not null group by a.institution.id, a.company")
    List<Object[]> companyCounts();
}
