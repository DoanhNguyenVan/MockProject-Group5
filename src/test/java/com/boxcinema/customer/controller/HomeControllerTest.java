package com.boxcinema.customer.controller;

import com.boxcinema.common.config.SecurityConfig;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Movie;
import com.boxcinema.common.repository.MovieReviewRepository;
import com.boxcinema.common.service.CinemaService;
import com.boxcinema.common.service.MovieService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
public class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MovieService movieService;

    @MockBean
    private CinemaService cinemaService;

    @MockBean
    private com.boxcinema.customer.service.ShowtimeService showtimeService;

    @MockBean
    private MovieReviewRepository movieReviewRepository;

    private Movie sampleMovie;
    private Cinema sampleCinema;

    @BeforeEach
    void setUp() {
        sampleMovie = new Movie();
        sampleMovie.setMovieId(1L);
        sampleMovie.setTitle("Crimson Horizon: Eclipse Protocol");
        sampleMovie.setDurationMinutes(148);
        sampleMovie.setAgeRating("T16");
        sampleMovie.setLanguage("English");
        sampleMovie.setPosterUrl("/assets/img/crimson-horizon.webp");
        sampleMovie.setBannerUrl("/assets/img/crimson-horizon.webp");
        sampleMovie.setReleaseDate(LocalDate.now());
        sampleMovie.setStatus("NOW_SHOWING");

        sampleCinema = new Cinema("BOX Flagship District 1", "123 Nguyen Hue", "HCMC", "02838123456", "d1@boxcinema.com");
        sampleCinema.setCinemaId(1L);
    }

    @Test
    void testHomePageEndpointReturnsCorrectViewAndAttributes() throws Exception {
        when(movieService.getSpotlightMovies()).thenReturn(List.of(sampleMovie));
        when(movieService.getNowShowingMovies()).thenReturn(List.of(sampleMovie));
        when(movieService.getComingSoonMovies()).thenReturn(Collections.emptyList());
        when(cinemaService.getAllActiveCinemas()).thenReturn(List.of(sampleCinema));
        when(movieReviewRepository.findTopRatedMovies(any(Pageable.class))).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/home"))
                .andExpect(model().attributeExists("spotlightMovies"))
                .andExpect(model().attribute("heroShowingRanked", false))
                .andExpect(model().attributeExists("nowShowingMovies"))
                .andExpect(model().attributeExists("comingSoonMovies"))
                .andExpect(model().attributeExists("cinemas"))
                .andExpect(model().attribute("activePage", "home"))
                .andExpect(content().string(not(containsString("topRatedSection"))));

        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/home"));
    }

    @Test
    void testHomePageDisplaysRankedNowShowingMoviesInHeroSpotlight() throws Exception {
        Movie secondMovie = new Movie();
        secondMovie.setMovieId(2L);
        secondMovie.setTitle("Dune: Part Two");
        secondMovie.setDurationMinutes(166);
        secondMovie.setAgeRating("T16");
        secondMovie.setLanguage("English");
        secondMovie.setPosterUrl("/assets/img/dune-poster.webp");
        secondMovie.setBannerUrl("/assets/img/dune-banner.webp");
        secondMovie.setReleaseDate(LocalDate.now().minusDays(3));
        secondMovie.setStatus("NOW_SHOWING");

        Movie comingSoonMovie = new Movie();
        comingSoonMovie.setMovieId(3L);
        comingSoonMovie.setTitle("Future Saga");
        comingSoonMovie.setDurationMinutes(120);
        comingSoonMovie.setAgeRating("T13");
        comingSoonMovie.setPosterUrl("/assets/img/future.webp");
        comingSoonMovie.setReleaseDate(LocalDate.now().plusDays(14));
        comingSoonMovie.setStatus("COMING_SOON");

        when(movieService.getSpotlightMovies()).thenReturn(List.of(sampleMovie, secondMovie));
        when(movieService.getNowShowingMovies()).thenReturn(List.of(sampleMovie, secondMovie));
        when(movieService.getComingSoonMovies()).thenReturn(List.of(comingSoonMovie));
        when(movieService.getAllActiveMovies()).thenReturn(List.of(sampleMovie, secondMovie, comingSoonMovie));
        when(cinemaService.getAllActiveCinemas()).thenReturn(List.of(sampleCinema));
        when(movieReviewRepository.findTopRatedMovies(any(Pageable.class))).thenReturn(Arrays.asList(
                new Object[]{3L, "Future Saga", "/assets/img/future.webp", null, 5.0d, 10L},
                new Object[]{2L, "Dune: Part Two", "/assets/img/dune-poster.webp", "/assets/img/dune-banner.webp", 4.8d, 5L},
                new Object[]{1L, "Crimson Horizon: Eclipse Protocol", "/assets/img/crimson-horizon.webp", "/assets/img/crimson-horizon.webp", 4.2d, 3L}
        ));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/home"))
                .andExpect(model().attribute("heroShowingRanked", true))
                .andExpect(model().attribute("spotlightMovies", contains(secondMovie, sampleMovie)))
                .andExpect(model().attribute("movieRatingAvgMap", hasEntry(3L, 5.0d)))
                .andExpect(content().string(containsString("TOP USER-RATED")))
                .andExpect(content().string(containsString("★ 4.8")))
                .andExpect(content().string(not(containsString("topRatedSection"))));
    }

    @Test
    void testHomePageFallsBackToDefaultSpotlightWhenNoNowShowingMoviesRated() throws Exception {
        Movie comingSoonMovie = new Movie();
        comingSoonMovie.setMovieId(3L);
        comingSoonMovie.setTitle("Future Saga");
        comingSoonMovie.setDurationMinutes(120);
        comingSoonMovie.setAgeRating("T13");
        comingSoonMovie.setPosterUrl("/assets/img/future.webp");
        comingSoonMovie.setReleaseDate(LocalDate.now().plusDays(14));
        comingSoonMovie.setStatus("COMING_SOON");

        when(movieService.getSpotlightMovies()).thenReturn(List.of(sampleMovie));
        when(movieService.getNowShowingMovies()).thenReturn(List.of(sampleMovie));
        when(movieService.getComingSoonMovies()).thenReturn(List.of(comingSoonMovie));
        when(movieService.getAllActiveMovies()).thenReturn(List.of(sampleMovie, comingSoonMovie));
        when(cinemaService.getAllActiveCinemas()).thenReturn(List.of(sampleCinema));
        when(movieReviewRepository.findTopRatedMovies(any(Pageable.class))).thenReturn(Collections.singletonList(
                new Object[]{3L, "Future Saga", "/assets/img/future.webp", null, 5.0d, 10L}
        ));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/home"))
                .andExpect(model().attribute("heroShowingRanked", false))
                .andExpect(model().attribute("spotlightMovies", contains(sampleMovie)))
                .andExpect(content().string(not(containsString("TOP USER-RATED"))))
                .andExpect(content().string(not(containsString("topRatedSection"))));
    }
}

