package org.institute.alumni.repository;

import java.util.Collection;
import java.util.List;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.CustomAnswer;
import org.institute.alumni.domain.CustomField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomAnswerRepository extends JpaRepository<CustomAnswer, Long> {

    List<CustomAnswer> findByAlumnus(Alumnus alumnus);

    @Query("select c from CustomAnswer c join fetch c.field where c.alumnus in :people")
    List<CustomAnswer> findForPeople(@Param("people") Collection<Alumnus> people);

    long countByField(CustomField field);

    void deleteByAlumnus(Alumnus alumnus);
}
