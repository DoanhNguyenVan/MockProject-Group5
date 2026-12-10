package com.boxcinema.customer.controller;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Genre;
import com.boxcinema.common.entity.Movie;
import com.boxcinema.common.repository.MovieReviewRepository;
import com.boxcinema.common.service.CinemaService;
import com.boxcinema.common.service.MovieService;
import com.boxcinema.customer.service.ShowtimeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    private final MovieService movieService;
    private final CinemaService cinemaService;
    private final ShowtimeService showtimeService;
    private final MovieReviewRepository movieReviewRepository;

    public HomeController(MovieService movieService,
                          CinemaService cinemaService,
                          ShowtimeService showtimeService) {
        this(movieService, cinemaService, showtimeService, null);
    }

    @Autowired
    public HomeController(MovieService movieService,
                          CinemaService cinemaService,
                          ShowtimeService showtimeService,
                          @Autowired(required = false) MovieReviewRepository movieReviewRepository) {
        this.movieService = movieService;
        this.cinemaService = cinemaService;
        this.showtimeService = showtimeService;
        this.movieReviewRepository = movieReviewRepository;
    }

    @GetMapping({"/", "/home"})
    public String homePage(Model model) {
        List<Movie> defaultSpotlightMovies = movieService.getSpotlightMovies();
        List<Movie> nowShowingMovies = movieService.getNowShowingMovies();
        List<Movie> comingSoonMovies = movieService.getComingSoonMovies();
        List<Movie> allMovies = movieService.getAllActiveMovies();
        List<Cinema> cinemas = cinemaService.getAllActiveCinemas();
        List<Genre> genres = movieService.getAllGenres();

        Map<Long, Movie> movieById = new HashMap<>();
        if (allMovies != null) {
            for (Movie m : allMovies) {
                if (m != null && m.getMovieId() != null) {
                    movieById.put(m.getMovieId(), m);
                }
            }
        }
        if (nowShowingMovies != null) {
            for (Movie m : nowShowingMovies) {
                if (m != null && m.getMovieId() != null) {
                    movieById.putIfAbsent(m.getMovieId(), m);
                }
            }
        }
        if (defaultSpotlightMovies != null) {
            for (Movie m : defaultSpotlightMovies) {
                if (m != null && m.getMovieId() != null) {
                    movieById.putIfAbsent(m.getMovieId(), m);
                }
            }
        }

        List<Movie> rankedSpotlightMovies = new ArrayList<>();
        Set<Long> seenRankedIds = new HashSet<>();
        Map<Long, Double> movieRatingAvgMap = new HashMap<>();
        Map<Long, Long> movieRatingCountMap = new HashMap<>();
        if (movieReviewRepository != null) {
            List<Object[]> ratedRows = movieReviewRepository.findTopRatedMovies(PageRequest.of(0, 50));
            for (Object[] row : ratedRows) {
                if (row == null || row.length < 6 || row[0] == null) {
                    continue;
                }
                Long movieId = ((Number) row[0]).longValue();
                double rawAvg = row[4] != null ? ((Number) row[4]).doubleValue() : 0.0;
                double roundedAvg = Math.round(rawAvg * 10.0) / 10.0;
                long ratingCount = row[5] != null ? ((Number) row[5]).longValue() : 0L;

                movieRatingAvgMap.put(movieId, roundedAvg);
                movieRatingCountMap.put(movieId, ratingCount);

                if (rankedSpotlightMovies.size() < 10 && !seenRankedIds.contains(movieId)) {
                    Movie fullMovie = movieById.get(movieId);
                    if (fullMovie != null && "NOW_SHOWING".equalsIgnoreCase(fullMovie.getStatus())) {
                        rankedSpotlightMovies.add(fullMovie);
                        seenRankedIds.add(movieId);
                    }
                }
            }
        }

        boolean heroShowingRanked = !rankedSpotlightMovies.isEmpty();
        List<Movie> spotlightMovies = heroShowingRanked ? rankedSpotlightMovies : defaultSpotlightMovies;

        Map<Long, String> movieCinemaIdsMap = showtimeService.getMovieCinemaIdsMap();
        Map<Long, String> movieFormatsMap = showtimeService.getMovieFormatsMap();
        List<String> roomFormats = showtimeService.getAllActiveRoomFormats();
        Map<String, List<Cinema>> cinemasByCity = cinemas.stream()
                .collect(Collectors.groupingBy(Cinema::getCity, LinkedHashMap::new, Collectors.toList()));

        model.addAttribute("activePage", "home");
        model.addAttribute("spotlightMovies", spotlightMovies);
        model.addAttribute("heroShowingRanked", heroShowingRanked);
        model.addAttribute("nowShowingMovies", nowShowingMovies);
        model.addAttribute("comingSoonMovies", comingSoonMovies);
        model.addAttribute("allMovies", allMovies);
        model.addAttribute("movieRatingAvgMap", movieRatingAvgMap);
        model.addAttribute("movieRatingCountMap", movieRatingCountMap);
        model.addAttribute("cinemas", cinemas);
        model.addAttribute("cinemasByCity", cinemasByCity);
        model.addAttribute("movieCinemaIdsMap", movieCinemaIdsMap);
        model.addAttribute("movieFormatsMap", movieFormatsMap);
        model.addAttribute("roomFormats", roomFormats);
        model.addAttribute("genres", genres);

        return "customer/home";
    }
}
