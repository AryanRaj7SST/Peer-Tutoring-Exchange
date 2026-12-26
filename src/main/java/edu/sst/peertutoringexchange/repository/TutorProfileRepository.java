package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, Long> {

    Optional<TutorProfile> findByEmailIgnoreCase(String email);

    @Query("SELECT DISTINCT p FROM TutorProfile p JOIN p.subjectTags t WHERE LOWER(t) = LOWER(:tag)")
    List<TutorProfile> findDistinctByTag(@Param("tag") String tag);
}
