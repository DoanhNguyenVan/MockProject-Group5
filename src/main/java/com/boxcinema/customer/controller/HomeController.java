package com.boxcinema.customer.controller;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Genre;
import com.boxcinema.common.entity.Movie;
import com.boxcinema.common.repository.MovieReviewRepository;
import com.boxcinema.common.service.CinemaService;
import com.boxcinema.common.service.MovieService;
import com.boxcinema.customer.dto.response.TopRatedMovieDto;
import com.boxcinema.customer.service.ShowtimeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        List<Movie> spotlightMovies = movieService.getSpotlightMovies();
        List<Movie> nowShowingMovies = movieService.getNowShowingMovies();
        List<Movie> comingSoonMovies = movieService.getComingSoonMovies();
        List<Movie> allMovies = movieService.getAllActiveMovies();
        List<Cinema> cinemas = cinemaService.getAllActiveCinemas();
        List<Genre> genres = movieService.getAllGenres();

        Map<Long, Movie> movieById = new HashMap<>();
        for (Movie m : allMovies) {
            if (m.getMovieId() != null) {
                movieById.put(m.getMovieId(), m);
            }
        }

        List<TopRatedMovieDto> topRatedMovies = new ArrayList<>();
        Map<Long, Double> movieRatingAvgMap = new HashMap<>();
        Map<Long, Long> movieRatingCountMap = new HashMap<>();
        if (movieReviewRepository != null) {
            List<Object[]> ratedRows = movieReviewRepository.findTopRatedMovies(PageRequest.of(0, 50));
            for (Object[] row : ratedRows) {
                if (row == null || row.length < 6 || row[0] == null) {
                    continue;
                }
                Long movieId = ((Number) row[0]).longValue();
                String title = row[1] != null ? String.valueOf(row[1]) : "";
                String posterUrl = row[2] != null ? String.valueOf(row[2]) : null;
                String bannerUrl = row[3] != null ? String.valueOf(row[3]) : null;
                double rawAvg = row[4] != null ? ((Number) row[4]).doubleValue() : 0.0;
                double roundedAvg = Math.round(rawAvg * 10.0) / 10.0;
                long ratingCount = row[5] != null ? ((Number) row[5]).longValue() : 0L;

                movieRatingAvgMap.put(movieId, roundedAvg);
                movieRatingCountMap.put(movieId, ratingCount);

                if (topRatedMovies.size() < 8) {
                    Movie fullMovie = movieById.get(movieId);
                    topRatedMovies.add(new TopRatedMovieDto(
                            movieId,
                            title,
                            posterUrl,
                            bannerUrl,
                            roundedAvg,
                            ratingCount,
                            fullMovie != null ? fullMovie.getAgeRating() : null,
                            fullMovie != null ? fullMovie.getDurationMinutes() : null,
                            fullMovie != null ? fullMovie.getGenreNamesDisplay() : "",
                            fullMovie != null ? fullMovie.getStatus() : "NOW_SHOWING"
                    ));
                }
            }
        }

        Map<Long, String> movieCinemaIdsMap = showtimeService.getMovieCinemaIdsMap();
        Map<Long, String> movieFormatsMap = showtimeService.getMovieFormatsMap();
        List<String> roomFormats = showtimeService.getAllActiveRoomFormats();
        Map<String, List<Cinema>> cinemasByCity = cinemas.stream()
                .collect(Collectors.groupingBy(Cinema::getCity, LinkedHashMap::new, Collectors.toList()));

        model.addAttribute("activePage", "home");
        model.addAttribute("spotlightMovies", spotlightMovies);
        model.addAttribute("nowShowingMovies", nowShowingMovies);
        model.addAttribute("comingSoonMovies", comingSoonMovies);
        model.addAttribute("allMovies", allMovies);
        model.addAttribute("topRatedMovies", topRatedMovies);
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
