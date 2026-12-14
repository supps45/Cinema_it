package com.cinema.repository.jdbc;

import com.cinema.model.Hall;
import com.cinema.repository.HallRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcHallRepository implements HallRepository {
    private final DataSource dataSource;

    public JdbcHallRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Hall save(Hall hall) {
        try (Connection connection = dataSource.getConnection()) {
            if (hall.getId() == null) {
                insert(connection, hall);
            } else {
                update(connection, hall);
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e, "Failed to save hall");
        }
        return hall;
    }

    private void insert(Connection connection, Hall hall) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO halls (name) VALUES (?) RETURNING id")) {
            statement.setString(1, hall.getName());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                hall.setId(resultSet.getLong("id"));
            }
        }
    }

    private void update(Connection connection, Hall hall) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE halls SET name = ? WHERE id = ?")) {
            statement.setString(1, hall.getName());
            statement.setLong(2, hall.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public Optional<Hall> findById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, name FROM halls WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(toHall(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find hall", e);
        }
    }

    @Override
    public List<Hall> findAll() {
        List<Hall> result = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT id, name FROM halls ORDER BY id");
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                result.add(toHall(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list halls", e);
        }
        return result;
    }

    @Override
    public void deleteById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM halls WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.translate(e, "Failed to delete hall");
        }
    }

    private Hall toHall(ResultSet resultSet) throws SQLException {
        Hall hall = new Hall(resultSet.getString("name"));
        hall.setId(resultSet.getLong("id"));
        return hall;
    }
}
