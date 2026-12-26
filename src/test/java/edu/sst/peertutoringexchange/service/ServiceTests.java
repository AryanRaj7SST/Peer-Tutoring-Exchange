package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ServiceTests {

    @Autowired
    private TutorProfileService profileService;

    @Autowired
    private TutoringOfferService offerService;

    @Test
    void createTrimsAndLowercasesEmailAndTags() {
        TutorProfileResponse created = profileService.create(new TutorProfileCreateRequest(
                "  Asha Rao  ",
                "  ASHA@Example.TEST ",
                "  Teaches Java to beginners  ",
                Set.of("  Java  ", "Collections")
        ));

        assertEquals("Asha Rao", created.name());
        assertEquals("asha@example.test", created.email());
        assertEquals("Teaches Java to beginners", created.bio());
        assertEquals(Set.of("java", "collections"), created.subjectTags());
    }

    @Test
    void emailConflictReturns409ButKeepingOwnEmailSucceeds() {
        TutorProfileResponse asha = profileService.create(new TutorProfileCreateRequest(
                "Asha Rao", "asha@example.test", "Teaches Java", Set.of("java")
        ));
        TutorProfileResponse rohan = profileService.create(new TutorProfileCreateRequest(
                "Rohan Sen", "rohan@example.test", "Teaches SQL", Set.of("sql")
        ));

        // Same profile can keep its own email on replace and patch.
        TutorProfileResponse replaced = profileService.replace(
                asha.id(),
                new TutorProfileReplaceRequest("Asha Rao", "  ASHA@example.test ", "Updated bio", Set.of("java"))
        );
        assertEquals("asha@example.test", replaced.email());

        TutorProfileResponse patched = profileService.patch(
                asha.id(),
                new TutorProfilePatchRequest(null, "asha@example.test", "Patched bio", null)
        );
        assertEquals("Patched bio", patched.bio());
        assertEquals("Asha Rao", patched.name());

        // Another profile cannot take Asha's email.
        ResponseStatusException conflict = assertThrows(ResponseStatusException.class, () ->
                profileService.patch(
                        rohan.id(),
                        new TutorProfilePatchRequest(null, "asha@example.test", null, null)
                )
        );
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
    }

    @Test
    void missingProfileAndOfferReturn404() {
        ResponseStatusException missingProfile = assertThrows(ResponseStatusException.class, () ->
                profileService.findById(9999L)
        );
        assertEquals(HttpStatus.NOT_FOUND, missingProfile.getStatusCode());

        ResponseStatusException missingOffer = assertThrows(ResponseStatusException.class, () ->
                offerService.findById(9999L)
        );
        assertEquals(HttpStatus.NOT_FOUND, missingOffer.getStatusCode());

        ResponseStatusException missingOwnerList = assertThrows(ResponseStatusException.class, () ->
                offerService.findByOwnerId(9999L)
        );
        assertEquals(HttpStatus.NOT_FOUND, missingOwnerList.getStatusCode());

        ResponseStatusException missingOwnerCreate = assertThrows(ResponseStatusException.class, () ->
                offerService.create(new TutoringOfferCreateRequest("Title", "Desc", Set.of("java"), 9999L))
        );
        assertEquals(HttpStatus.NOT_FOUND, missingOwnerCreate.getStatusCode());
    }

    @Test
    void offerNormalizesTagsPreservesFieldsOnPatchAndAllowsReassigningOwner() {
        TutorProfileResponse asha = profileService.create(new TutorProfileCreateRequest(
                "Asha Rao", "asha@example.test", "Teaches Java", Set.of("java")
        ));
        TutorProfileResponse rohan = profileService.create(new TutorProfileCreateRequest(
                "Rohan Sen", "rohan@example.test", "Teaches SQL", Set.of("sql")
        ));

        TutoringOfferResponse created = offerService.create(new TutoringOfferCreateRequest(
                "Java collections practice",
                "Beginner exercises on lists and maps",
                Set.of("  Collections  ", "JAVA"),
                asha.id()
        ));
        assertEquals(Set.of("collections", "java"), created.topicTags());
        assertEquals(asha.id(), created.ownerId());

        TutoringOfferResponse patched = offerService.patch(
                created.id(),
                new TutoringOfferPatchRequest("Updated title", null, null, rohan.id())
        );
        assertEquals("Updated title", patched.title());
        assertEquals("Beginner exercises on lists and maps", patched.description());
        assertEquals(Set.of("collections", "java"), patched.topicTags());
        assertEquals(rohan.id(), patched.ownerId());

        List<TutoringOfferResponse> ashaOffers = offerService.findByOwnerId(asha.id());
        assertTrue(ashaOffers.isEmpty());

        TutoringOfferResponse replaced = offerService.replace(
                created.id(),
                new TutoringOfferReplaceRequest("Replaced", "New desc", Set.of("Maps"), asha.id())
        );
        assertEquals(Set.of("maps"), replaced.topicTags());
        assertEquals(asha.id(), replaced.ownerId());
    }
}
