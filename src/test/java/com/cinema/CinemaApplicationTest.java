package com.cinema;

import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CinemaApplicationTest {

    private Tomcat tomcat;

    @AfterEach
    void tearDown() throws Exception {
        System.clearProperty("DB_URL");
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    @Test
    void startsEmbeddedServerAndServesHttpApi() throws Exception {
        Path databaseFile = Files.createTempFile("cinema-it-", ".db");
        databaseFile.toFile().deleteOnExit();
        System.setProperty("DB_URL", "jdbc:sqlite:" + databaseFile.toAbsolutePath());

        tomcat = CinemaApplication.start(0);
        int port = tomcat.getConnector().getLocalPort();

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/halls"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"Main Hall\"}"))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("Main Hall"));
    }
}
