package com.boxcinema.common.repository;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    @Query("SELECT DISTINCT s.room.cinema FROM Showtime s " +
           "WHERE s.movie.movieId = :movieId " +
           "AND s.startAt >= :fromTime " +
           "AND s.status = 'ACTIVE' " +
           "AND s.room.status = 'ACTIVE' " +
           "AND s.room.cinema.status = 'ACTIVE' " +
           "ORDER BY s.room.cinema.cinemaName ASC")
    List<Cinema> findCinemasByMovie(@Param("movieId") Long movieId, @Param("fromTime") LocalDateTime fromTime);

    @Query("SELECT s FROM Showtime s " +
           "JOIN FETCH s.room r " +
           "JOIN FETCH r.cinema c " +
           "WHERE s.movie.movieId = :movieId " +
           "AND c.cinemaId = :cinemaId " +
           "AND s.startAt BETWEEN :start AND :end " +
           "AND s.status = 'ACTIVE' " +
           "AND r.status = 'ACTIVE' " +
           "AND c.status = 'ACTIVE' " +
           "ORDER BY s.startAt ASC")
    List<Showtime> findShowtimesByMovieCinemaAndDate(
            @Param("movieId") Long movieId,
            @Param("cinemaId") Long cinemaId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("SELECT s FROM Showtime s " +
           "WHERE s.movie.movieId = :movieId " +
           "AND s.startAt >= :fromTime " +
           "AND s.status = 'ACTIVE' " +
           "AND s.room.status = 'ACTIVE' " +
           "AND s.room.cinema.status = 'ACTIVE' " +
           "ORDER BY s.startAt ASC")
    List<Showtime> findUpcomingShowtimesByMovie(@Param("movieId") Long movieId, @Param("fromTime") LocalDateTime fromTime);

    @Query("SELECT DISTINCT s.movie.movieId, s.room.cinema.cinemaId FROM Showtime s " +
           "WHERE s.startAt >= :fromTime " +
           "AND s.status = 'ACTIVE' " +
           "AND s.room.status = 'ACTIVE' " +
           "AND s.room.cinema.status = 'ACTIVE'")
    List<Object[]> findActiveMovieCinemaPairs(@Param("fromTime") LocalDateTime fromTime);

    @Query("SELECT DISTINCT s.movie.movieId, s.room.roomType FROM Showtime s " +
           "WHERE s.status = 'ACTIVE' " +
           "AND s.room.status = 'ACTIVE' " +
           "AND s.room.cinema.status = 'ACTIVE'")
    List<Object[]> findActiveMovieRoomTypes();

    @Query("SELECT s FROM Showtime s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.room r " +
           "JOIN FETCH r.cinema c " +
           "WHERE (:cinemaId IS NULL OR c.cinemaId = :cinemaId) " +
           "AND s.startAt BETWEEN :start AND :end " +
           "AND s.status = 'ACTIVE' " +
           "AND r.status = 'ACTIVE' " +
           "AND c.status = 'ACTIVE' " +
           "ORDER BY m.title ASC, s.startAt ASC")
    List<Showtime> findShowtimesByCinemaAndDate(
            @Param("cinemaId") Long cinemaId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("SELECT COUNT(s) FROM Showtime s " +
           "WHERE s.startAt BETWEEN :start AND :end " +
           "AND s.status = 'ACTIVE' " +
           "AND s.room.status = 'ACTIVE' " +
           "AND s.room.cinema.status = 'ACTIVE'")
    long countShowtimesBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("SELECT s FROM Showtime s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.room r " +
           "JOIN FETCH r.cinema c " +
           "WHERE (:cinemaId IS NULL OR c.cinemaId = :cinemaId) " +
           "ORDER BY s.startAt DESC")
    List<Showtime> findAllForAdmin(@Param("cinemaId") Long cinemaId);

    @Query("SELECT COUNT(s) FROM Showtime s " +
           "WHERE s.room.roomId = :roomId " +
           "AND (:excludeShowtimeId IS NULL OR s.showtimeId <> :excludeShowtimeId) " +
           "AND s.status <> 'CANCELLED' " +
           "AND s.startAt < :endAt AND s.endAt > :startAt")
    long countOverlappingShowtimes(
            @Param("roomId") Long roomId,
            @Param("excludeShowtimeId") Long excludeShowtimeId,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt
    );

    @Query("SELECT COUNT(s) FROM Showtime s " +
           "WHERE s.movie.movieId = :movieId " +
           "AND s.status = 'ACTIVE' " +
           "AND s.startAt >= :now")
    long countUpcomingActiveShowtimesByMovie(
            @Param("movieId") Long movieId,
            @Param("now") LocalDateTime now
    );
}

