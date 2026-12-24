package edu.sst.filmfestivalsubmissionportal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmmakerProfileService;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import jakarta.transaction.Transactional;

@SpringBootTest
class FilmfestivalsubmissionportalApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void createsAndSearchesTheLabSample(org.springframework.context.ApplicationContext context) {
		FilmmakerProfileService profiles = context.getBean(FilmmakerProfileService.class);
		FilmEntryService listings = context.getBean(FilmEntryService.class);

		FilmmakerProfileResponse mira = profiles.create(new FilmmakerProfileCreateRequest(
				"Mira Sen",
				"mira@example.test",
				"Independent documentary filmmaker",
				Set.of("documentary")));
		FilmEntryResponse nightMarket = listings.create(new FilmEntryCreateRequest(
				"Night Market",
				"Short documentary about an evening market",
				Set.of("short-film"),
				mira.id()));

		assertEquals(1, profiles.searchByTag("DOCUMENTARY").size());
		assertEquals(1, listings.searchByTag("Short-Film").size());
		assertEquals(nightMarket.id(), listings.findByOwnerId(mira.id()).get(0).id());
	}

	@Test
	@Transactional
	void rejectsCaseInsensitiveDuplicateEmail(org.springframework.context.ApplicationContext context) {
		FilmmakerProfileService profiles = context.getBean(FilmmakerProfileService.class);
		profiles.create(new FilmmakerProfileCreateRequest(
				"Mira Sen", "mira@example.test", "Independent documentary filmmaker",
				Set.of("documentary")));

		assertThrows(ResponseStatusException.class, () -> profiles.create(
				new FilmmakerProfileCreateRequest(
						"Another Mira", "MIRA@EXAMPLE.TEST", "Another bio",
						Set.of("film"))));
	}

	@Test
	@Transactional
	void patchPreservesFieldsNotSupplied(org.springframework.context.ApplicationContext context) {
		FilmmakerProfileService profiles = context.getBean(FilmmakerProfileService.class);
		FilmmakerProfileResponse mira = profiles.create(new FilmmakerProfileCreateRequest(
				"Mira Sen", "mira@example.test", "Independent documentary filmmaker",
				Set.of("documentary")));
		FilmmakerProfilePatchRequest patch = new FilmmakerProfilePatchRequest();
		patch.setBio("Updated bio");

		FilmmakerProfileResponse updated = profiles.patch(mira.id(), patch);
		assertEquals(mira.name(), updated.name());
		assertEquals(mira.email(), updated.email());
		assertEquals(mira.tags(), updated.tags());
		assertEquals("Updated bio", updated.bio());
	}
}
