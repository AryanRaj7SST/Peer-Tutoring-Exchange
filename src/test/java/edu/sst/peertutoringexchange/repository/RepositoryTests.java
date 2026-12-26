package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class RepositoryTests {

    @Autowired
    private TutorProfileRepository profileRepository;

    @Autowired
    private TutoringOfferRepository offerRepository;

    @Test
    void findByEmailIgnoreCaseMatchesAndReturnsEmptyWhenMissing() {
        TutorProfile saved = profileRepository.saveAndFlush(
                new TutorProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", Set.of("java"))
        );

        Optional<TutorProfile> found = profileRepository.findByEmailIgnoreCase("ASHA@EXAMPLE.TEST");
        Optional<TutorProfile> missing = profileRepository.findByEmailIgnoreCase("nobody@example.test");

        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
        assertTrue(missing.isEmpty());
    }

    @Test
    void duplicateEmailIsRejected() {
        profileRepository.saveAndFlush(
                new TutorProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", Set.of("java"))
        );

        assertThrows(DataIntegrityViolationException.class, () ->
                profileRepository.saveAndFlush(
                        new TutorProfile("Other Tutor", "asha@example.test", "Teaches SQL", Set.of("sql"))
                )
        );
    }

    @Test
    void profileFindDistinctByTagMatchesFullTagCaseInsensitively() {
        TutorProfile asha = profileRepository.saveAndFlush(
                new TutorProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", Set.of("java", "collections"))
        );
        profileRepository.saveAndFlush(
                new TutorProfile("Rohan Sen", "rohan@example.test", "Teaches JavaScript", Set.of("javascript"))
        );

        List<TutorProfile> matches = profileRepository.findDistinctByTag("JAVA");
        List<TutorProfile> noMatch = profileRepository.findDistinctByTag("python");

        assertEquals(1, matches.size());
        assertEquals(asha.getId(), matches.get(0).getId());
        assertTrue(noMatch.isEmpty());
    }

    @Test
    void offerFindDistinctByTagMatchesFullTagCaseInsensitively() {
        TutorProfile asha = profileRepository.saveAndFlush(
                new TutorProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", Set.of("java"))
        );
        TutoringOffer collections = offerRepository.saveAndFlush(
                new TutoringOffer("Java collections practice", "Beginner exercises on lists and maps", Set.of("collections", "java"), asha)
        );
        offerRepository.saveAndFlush(
                new TutoringOffer("Java basics", "Intro to syntax", Set.of("java"), asha)
        );

        List<TutoringOffer> matches = offerRepository.findDistinctByTag("CoLLeCtIoNs");
        List<TutoringOffer> noMatch = offerRepository.findDistinctByTag("streams");

        assertEquals(1, matches.size());
        assertEquals(collections.getId(), matches.get(0).getId());
        assertTrue(noMatch.isEmpty());
    }

    @Test
    void offerFindByOwnerIdReturnsOwnersOffersAndEmptyForUnknownOwner() {
        TutorProfile asha = profileRepository.saveAndFlush(
                new TutorProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", Set.of("java"))
        );
        TutorProfile rohan = profileRepository.saveAndFlush(
                new TutorProfile("Rohan Sen", "rohan@example.test", "Teaches SQL", Set.of("sql"))
        );
        TutoringOffer ashaOffer = offerRepository.saveAndFlush(
                new TutoringOffer("Java collections practice", "Beginner exercises on lists and maps", Set.of("collections"), asha)
        );
        offerRepository.saveAndFlush(
                new TutoringOffer("SQL joins", "Practice with inner and left joins", Set.of("sql"), rohan)
        );

        List<TutoringOffer> ashaOffers = offerRepository.findByOwner_Id(asha.getId());
        List<TutoringOffer> unknownOwnerOffers = offerRepository.findByOwner_Id(9999L);

        assertEquals(1, ashaOffers.size());
        assertEquals(ashaOffer.getId(), ashaOffers.get(0).getId());
        assertTrue(unknownOwnerOffers.isEmpty());
    }
}
