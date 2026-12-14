package com.cinema.repository.jdbc;

import com.cinema.model.Film;
import com.cinema.model.FilmType;
import com.cinema.model.Hall;
import com.cinema.model.Screening;
import com.cinema.repository.FilmRepository;
import com.cinema.repository.HallRepository;
import com.cinema.repository.ScreeningRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcScreeningRepository implements ScreeningRepository {
    private final DataSource dataSource;
    private final HallRepository hallRepository;
    private final FilmRepository filmRepository;

    public JdbcScreeningRepository(DataSource dataSource,
                                   HallRepository hallRepository,
                                   FilmRepository filmRepository) {
        this.dataSource = dataSource;
        this.hallRepository = hallRepository;
        this.filmRepository = filmRepository;
    }

    @Override
    public Screening save(Screening screening) {
        try (Connection connection = dataSource.getConnection()) {
            if (screening.getId() == null) {
                insert(connection, screening);
            } else {
                update(connection, screening);
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e, "Failed to save screening");
        }
        return screening;
    }

    private void insert(Connection connection, Screening screening) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO screenings (starts_at, ticket_price, hall_id, film_id) VALUES (?, ?, ?, ?) RETURNING id")) {
            statement.setString(1, screening.getStartsAt().toString());
            statement.setBigDecimal(2, screening.getTicketPrice());
            statement.setLong(3, screening.getHall().getId());
            statement.setLong(4, screening.getFilm().getId());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                screening.setId(resultSet.getLong("id"));
            }
        }
    }

    private void update(Connection connection, Screening screening) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE screenings SET starts_at = ?, ticket_price = ?, hall_id = ?, film_id = ? WHERE id = ?")) {
            statement.setString(1, screening.getStartsAt().toString());
            statement.setBigDecimal(2, screening.getTicketPrice());
            statement.setLong(3, screening.getHall().getId());
            statement.setLong(4, screening.getFilm().getId());
            statement.setLong(5, screening.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public Optional<Screening> findById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, starts_at, ticket_price, hall_id, film_id FROM screenings WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(hydrate(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find screening", e);
        }
    }

    @Override
    public List<Screening> findAll() {
        return runQuery(
                "SELECT id, starts_at, ticket_price, hall_id, film_id FROM screenings ORDER BY id",
                null, null);
    }

    @Override
    public List<Screening> findByHallId(long hallId) {
        return runQuery(
                "SELECT id, starts_at, ticket_price, hall_id, film_id FROM screenings WHERE hall_id = ? ORDER BY id",
                hallId, null);
    }

    @Override
    public List<Screening> findByFilmType(FilmType type) {
        String sql = """
                SELECT s.id, s.starts_at, s.ticket_price, s.hall_id, s.film_id
                FROM screenings s JOIN films f ON f.id = s.film_id
                WHERE f.type = ? ORDER BY s.id
                """;
        return runQuery(sql, null, type.name());
    }

    private List<Screening> runQuery(String sql, Long longParam, String stringParam) {
        List<Screening> result = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (longParam != null) {
                statement.setLong(1, longParam);
            } else if (stringParam != null) {
                statement.setString(1, stringParam);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(hydrate(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query screenings", e);
        }
        return result;
    }

    private Screening hydrate(ResultSet resultSet) throws SQLException {
        Hall hall = hallRepository.findById(resultSet.getLong("hall_id"))
                .orElseThrow(() -> new IllegalStateException("Dangling hall_id in screenings table"));
        Film film = filmRepository.findById(resultSet.getLong("film_id"))
                .orElseThrow(() -> new IllegalStateException("Dangling film_id in screenings table"));
        Screening screening = new Screening(java.time.LocalDateTime.parse(resultSet.getString("starts_at")),
                resultSet.getBigDecimal("ticket_price"), hall, film);
        screening.setId(resultSet.getLong("id"));
        return screening;
    }

    @Override
    public void deleteById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM screenings WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.translate(e, "Failed to delete screening");
        }
    }
}
