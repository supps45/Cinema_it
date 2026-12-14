package com.cinema.web;

import jakarta.servlet.ServletContainerInitializer;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;
import com.cinema.repository.FilmRepository;
import com.cinema.repository.HallRepository;
import com.cinema.repository.ScreeningRepository;
import com.cinema.repository.jdbc.DataSourceFactory;
import com.cinema.repository.jdbc.JdbcFilmRepository;
import com.cinema.repository.jdbc.JdbcHallRepository;
import com.cinema.repository.jdbc.JdbcScreeningRepository;
import com.cinema.repository.jdbc.SchemaInitializer;
import com.cinema.service.FilmService;
import com.cinema.service.HallService;
import com.cinema.service.ScreeningService;

import javax.sql.DataSource;
import java.util.Set;

public final class AppInitializer implements ServletContainerInitializer {
    @Override
    public void onStartup(Set<Class<?>> classes, ServletContext context) throws ServletException {
        DataSource dataSource = DataSourceFactory.create();
        SchemaInitializer.apply(dataSource);
        HallRepository hallRepository = new JdbcHallRepository(dataSource);
        FilmRepository filmRepository = new JdbcFilmRepository(dataSource);
        ScreeningRepository screeningRepository = new JdbcScreeningRepository(dataSource, hallRepository, filmRepository);

        ServletRegistration.Dynamic halls = context.addServlet("halls",
                new HallServlet(new HallService(hallRepository)));
        halls.addMapping("/halls/*");

        ServletRegistration.Dynamic films = context.addServlet("films",
                new FilmServlet(new FilmService(filmRepository)));
        films.addMapping("/films/*");

        ServletRegistration.Dynamic screenings = context.addServlet("screenings",
                new ScreeningServlet(new ScreeningService(screeningRepository, hallRepository, filmRepository)));
        screenings.addMapping("/screenings/*");
    }
}
