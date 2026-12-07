package com.boxcinema.customer.service.impl;

import com.boxcinema.common.entity.Movie;
import com.boxcinema.common.entity.MovieReview;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.repository.BookingRepository;
import com.boxcinema.common.repository.MovieRepository;
import com.boxcinema.common.repository.MovieReviewRepository;
import com.boxcinema.common.repository.UserRepository;
import com.boxcinema.customer.dto.request.MovieReviewSubmitRequestDto;
import com.boxcinema.customer.dto.response.MovieReviewSummaryDto;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MovieReviewServiceImplTest {

    private final MovieReviewRepository reviewRepo = mock(MovieReviewRepository.class);
    private final MovieRepository movieRepo = mock(MovieRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final BookingRepository bookingRepo = mock(BookingRepository.class);

    private final MovieReviewServiceImpl service =
            new MovieReviewServiceImpl(reviewRepo, movieRepo, userRepo, bookingRepo);

    @Test
    void calculatesAverageRatingAndStarCounts() {
        Movie movie = new Movie();
        movie.setMovieId(7L);

        User u1 = new User();
        u1.setUserId(1L);
        u1.setFullName("Alice");

        User u2 = new User();
        u2.setUserId(2L);
        u2.setFullName("Bob");

        MovieReview r1 = new MovieReview();
        r1.setReviewId(10L);
        r1.setMovie(movie);
        r1.setUser(u1);
        r1.setRating(5);
        r1.setComment("Masterpiece");
        r1.setVerifiedViewer(true);
        r1.setCreatedAt(LocalDateTime.now());
        r1.setUpdatedAt(r1.getCreatedAt());

        MovieReview r2 = new MovieReview();
        r2.setReviewId(11L);
        r2.setMovie(movie);
        r2.setUser(u2);
        r2.setRating(4);
        r2.setComment("Very good");
        r2.setVerifiedViewer(false);
        r2.setCreatedAt(LocalDateTime.now().minusHours(1));
        r2.setUpdatedAt(r2.getCreatedAt());

        MovieReview r3 = new MovieReview();
        r3.setReviewId(12L);
        r3.setMovie(movie);
        r3.setUser(u2);
        r3.setRating(null);
        r3.setComment("Excited to watch this weekend!");
        r3.setVerifiedViewer(false);
        r3.setCreatedAt(LocalDateTime.now().minusHours(2));
        r3.setUpdatedAt(r3.getCreatedAt());

        when(movieRepo.existsById(7L)).thenReturn(true);
        when(reviewRepo.findVisibleByMovieIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(r1, r2, r3));
        when(bookingRepo.existsConfirmedBookingForMovie(1L, 7L)).thenReturn(true);

        MovieReviewSummaryDto summary = service.getReviewsForMovie(7L, 1L, false, "newest");

        assertEquals(4.5, summary.getAverageRating());
        assertEquals(3, summary.getTotalReviews());
        assertEquals(2, summary.getTotalRatings());
        assertEquals(1, summary.getTotalDiscussions());
        assertEquals(1, summary.getRatingCounts().get(5));
        assertEquals(1, summary.getRatingCounts().get(4));
        assertEquals(0, summary.getRatingCounts().get(1));
        assertTrue(summary.isVerifiedViewer());
        assertNotNull(summary.getMyReview());
        assertTrue(summary.getMyReview().isOwner());
    }

    @Test
    void rejectsOutOfRangeRating() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User verified = new User();
        verified.setUserId(1L);
        verified.setRole("CUSTOMER");

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(userRepo.findById(1L)).thenReturn(Optional.of(verified));
        when(bookingRepo.existsConfirmedBookingForMovie(1L, 7L)).thenReturn(true);
        when(reviewRepo.findByMovie_MovieIdAndUser_UserId(7L, 1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.submitReview(7L, 1L, false, new MovieReviewSubmitRequestDto(6, "Too high")));
        assertThrows(IllegalArgumentException.class,
                () -> service.submitReview(7L, 1L, false, new MovieReviewSubmitRequestDto(0, "Too low")));
    }

    @Test
    void blocksStaffFromSubmittingReview() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User staff = new User();
        staff.setUserId(99L);
        staff.setRole("STAFF");

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(userRepo.findById(99L)).thenReturn(Optional.of(staff));

        assertThrows(AccessDeniedException.class,
                () -> service.submitReview(7L, 99L, false, new MovieReviewSubmitRequestDto(5, "Great")));
    }

    @Test
    void createsReviewAndMarksVerifiedViewer() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User customer = new User();
        customer.setUserId(15L);
        customer.setFullName("Doanh Nguyen");
        customer.setRole("CUSTOMER");

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(movieRepo.existsById(7L)).thenReturn(true);
        when(userRepo.findById(15L)).thenReturn(Optional.of(customer));
        when(reviewRepo.findByMovie_MovieIdAndUser_UserId(7L, 15L)).thenReturn(Optional.empty());
        when(bookingRepo.existsConfirmedBookingForMovie(15L, 7L)).thenReturn(true);
        when(reviewRepo.saveAndFlush(any(MovieReview.class))).thenAnswer(inv -> {
            MovieReview saved = inv.getArgument(0);
            saved.setReviewId(55L);
            return saved;
        });
        when(reviewRepo.findVisibleByMovieIdOrderByCreatedAtDesc(7L)).thenReturn(List.of());

        MovieReviewSummaryDto res = service.submitReview(7L, 15L, false,
                new MovieReviewSubmitRequestDto(5, "Loved it!"));

        assertTrue(res.isVerifiedViewer());
        verify(reviewRepo).saveAndFlush(argThat(r ->
                r.getRating() == 5 && "Loved it!".equals(r.getComment()) && r.isVerifiedViewer()));
    }

    @Test
    void rejectsEditingOrRepostingExistingReview() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User customer = new User();
        customer.setUserId(15L);
        customer.setRole("CUSTOMER");

        MovieReview existing = new MovieReview();
        existing.setReviewId(55L);

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(userRepo.findById(15L)).thenReturn(Optional.of(customer));
        when(reviewRepo.findByMovie_MovieIdAndUser_UserId(7L, 15L)).thenReturn(Optional.of(existing));

        assertThrows(IllegalStateException.class,
                () -> service.submitReview(7L, 15L, false, new MovieReviewSubmitRequestDto(4, "Edited")));
        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @Test
    void allowsUnverifiedUserToPostCommentOnlyWithoutStarRating() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User user = new User();
        user.setUserId(20L);
        user.setRole("CUSTOMER");

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(movieRepo.existsById(7L)).thenReturn(true);
        when(userRepo.findById(20L)).thenReturn(Optional.of(user));
        when(bookingRepo.existsConfirmedBookingForMovie(20L, 7L)).thenReturn(false);
        when(reviewRepo.findByMovie_MovieIdAndUser_UserId(7L, 20L)).thenReturn(Optional.empty());
        when(reviewRepo.saveAndFlush(any(MovieReview.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepo.findVisibleByMovieIdOrderByCreatedAtDesc(7L)).thenReturn(List.of());

        MovieReviewSummaryDto res = service.submitReview(7L, 20L, false,
                new MovieReviewSubmitRequestDto(null, "Cannot wait for IMAX tonight!"));

        assertFalse(res.isVerifiedViewer());
        verify(reviewRepo).saveAndFlush(argThat(r ->
                r.getRating() == null && "Cannot wait for IMAX tonight!".equals(r.getComment()) && !r.isVerifiedViewer()));
    }

    @Test
    void rejectsStarRatingOrBlankCommentFromUnverifiedUser() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User user = new User();
        user.setUserId(20L);
        user.setRole("CUSTOMER");

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(userRepo.findById(20L)).thenReturn(Optional.of(user));
        when(bookingRepo.existsConfirmedBookingForMovie(20L, 7L)).thenReturn(false);
        when(reviewRepo.findByMovie_MovieIdAndUser_UserId(7L, 20L)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class,
                () -> service.submitReview(7L, 20L, false, new MovieReviewSubmitRequestDto(5, "Great")));
        assertThrows(IllegalArgumentException.class,
                () -> service.submitReview(7L, 20L, false, new MovieReviewSubmitRequestDto(null, "   ")));
        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @Test
    void allowsVerifiedUserToRateWithoutCommentAndAddCommentLater() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User customer = new User();
        customer.setUserId(15L);
        customer.setRole("CUSTOMER");

        MovieReview savedRatingOnly = new MovieReview();
        savedRatingOnly.setReviewId(88L);
        savedRatingOnly.setMovie(movie);
        savedRatingOnly.setUser(customer);
        savedRatingOnly.setRating(4);
        savedRatingOnly.setComment(null);
        savedRatingOnly.setVerifiedViewer(true);

        when(movieRepo.findById(7L)).thenReturn(Optional.of(movie));
        when(movieRepo.existsById(7L)).thenReturn(true);
        when(userRepo.findById(15L)).thenReturn(Optional.of(customer));
        when(bookingRepo.existsConfirmedBookingForMovie(15L, 7L)).thenReturn(true);
        when(reviewRepo.findByMovie_MovieIdAndUser_UserId(7L, 15L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(savedRatingOnly));
        when(reviewRepo.saveAndFlush(any(MovieReview.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepo.findVisibleByMovieIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(savedRatingOnly));

        service.submitReview(7L, 15L, false, new MovieReviewSubmitRequestDto(4, ""));
        verify(reviewRepo).saveAndFlush(argThat(r -> r.getRating() == 4 && r.getComment() == null && r.isVerifiedViewer()));

        service.submitReview(7L, 15L, false, new MovieReviewSubmitRequestDto(1, "Great visuals!"));
        assertEquals(4, savedRatingOnly.getRating());
        assertEquals("Great visuals!", savedRatingOnly.getComment());
    }

    @Test
    void preventsNonOwnerNonAdminFromDeletingReview() {
        User owner = new User();
        owner.setUserId(10L);
        MovieReview review = new MovieReview();
        review.setReviewId(55L);
        review.setUser(owner);

        when(reviewRepo.findByReviewIdAndMovie_MovieId(55L, 7L)).thenReturn(Optional.of(review));

        assertThrows(AccessDeniedException.class,
                () -> service.deleteReview(7L, 55L, 20L, false));
    }

    @Test
    void mapsAdminReplyAndDoesNotMarkModerationUpdateAsEdited() {
        Movie movie = new Movie();
        movie.setMovieId(7L);

        User author = new User();
        author.setUserId(10L);
        author.setFullName("Minh Thu");

        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 20, 14, 30);
        LocalDateTime repliedAt = LocalDateTime.of(2026, 11, 21, 9, 15);

        MovieReview review = new MovieReview();
        review.setReviewId(88L);
        review.setMovie(movie);
        review.setUser(author);
        review.setRating(5);
        review.setComment("Am thanh rat song dong!");
        review.setVerifiedViewer(true);
        review.setStatus("VISIBLE");
        review.setCreatedAt(createdAt);
        review.setUpdatedAt(repliedAt);
        review.setAdminReply("Cam on ban da ghe rap BOX Cinema!");
        review.setAdminRepliedAt(repliedAt);

        when(movieRepo.existsById(7L)).thenReturn(true);
        when(reviewRepo.findVisibleByMovieIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(review));

        MovieReviewSummaryDto summary = service.getReviewsForMovie(7L, null, false, "newest");

        assertEquals(1, summary.getReviews().size());
        var item = summary.getReviews().get(0);
        assertEquals("Cam on ban da ghe rap BOX Cinema!", item.getAdminReply());
        assertNotNull(item.getFormattedAdminRepliedAt());
        assertFalse(item.getFormattedAdminRepliedAt().isBlank());
        assertFalse(item.isEdited());
    }

    @Test
    void ownerCanEditOwnReviewAndMarksEdited() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User author = new User();
        author.setUserId(42L);
        author.setFullName("Reviewer One");

        LocalDateTime createdAt = LocalDateTime.now().minusMinutes(10);
        MovieReview review = new MovieReview();
        review.setReviewId(99L);
        review.setMovie(movie);
        review.setUser(author);
        review.setRating(4);
        review.setComment("Original comment");
        review.setVerifiedViewer(true);
        review.setStatus("VISIBLE");
        review.setCreatedAt(createdAt);
        review.setUpdatedAt(createdAt);

        when(reviewRepo.findByReviewIdAndMovie_MovieId(99L, 7L)).thenReturn(Optional.of(review));
        when(reviewRepo.findVisibleByMovieIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(review));
        when(bookingRepo.existsConfirmedBookingForMovie(42L, 7L)).thenReturn(true);

        MovieReviewSubmitRequestDto req = new MovieReviewSubmitRequestDto();
        req.setRating(5);
        req.setComment("Updated review after second watch!");

        MovieReviewSummaryDto summary = service.updateReview(7L, 99L, 42L, false, req);

        assertEquals(1, summary.getReviews().size());
        var item = summary.getReviews().get(0);
        assertEquals(5, item.getRating());
        assertEquals("Updated review after second watch!", item.getComment());
        assertTrue(item.isCanEdit());
        assertTrue(item.isEdited());
    }

    @Test
    void nonOwnerCannotEditAnotherUsersReview() {
        Movie movie = new Movie();
        movie.setMovieId(7L);
        User author = new User();
        author.setUserId(42L);

        MovieReview review = new MovieReview();
        review.setReviewId(99L);
        review.setMovie(movie);
        review.setUser(author);
        review.setComment("Original comment");

        when(reviewRepo.findByReviewIdAndMovie_MovieId(99L, 7L)).thenReturn(Optional.of(review));

        MovieReviewSubmitRequestDto req = new MovieReviewSubmitRequestDto();
        req.setComment("Attempted hijack");

        assertThrows(AccessDeniedException.class, () -> service.updateReview(7L, 99L, 999L, false, req));
    }
}
