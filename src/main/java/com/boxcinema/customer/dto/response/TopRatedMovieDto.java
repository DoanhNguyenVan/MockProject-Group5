package com.boxcinema.customer.dto.response;

public class TopRatedMovieDto {
    private Long movieId;
    private String title;
    private String posterUrl;
    private String bannerUrl;
    private double averageRating;
    private long ratingCount;
    private String ageRating;
    private Integer durationMinutes;
    private String genres;
    private String status;

    public TopRatedMovieDto() {
    }

    public TopRatedMovieDto(
            Long movieId,
            String title,
            String posterUrl,
            String bannerUrl,
            double averageRating,
            long ratingCount,
            String ageRating,
            Integer durationMinutes,
            String genres,
            String status) {
        this.movieId = movieId;
        this.title = title;
        this.posterUrl = posterUrl;
        this.bannerUrl = bannerUrl;
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
        this.ageRating = ageRating;
        this.durationMinutes = durationMinutes;
        this.genres = genres;
        this.status = status;
    }

    public Long getMovieId() {
        return movieId;
    }

    public String getTitle() {
        return title;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public String getBannerUrl() {
        return bannerUrl;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public String getFormattedRating() {
        return String.format(java.util.Locale.US, "%.1f", averageRating);
    }

    public long getRatingCount() {
        return ratingCount;
    }

    public String getAgeRating() {
        return ageRating;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public String getGenres() {
        return genres;
    }

    public String getStatus() {
        return status;
    }
}
