package com.cinema;

import com.cinema.web.AppInitializer;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class CinemaApplication {
    private static final int DEFAULT_PORT = 8080;

    private CinemaApplication() {
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", String.valueOf(DEFAULT_PORT)));
        Tomcat tomcat = start(port);
        System.out.println("Cinema IT запущен: http://localhost:"
                + tomcat.getConnector().getLocalPort() + "/halls");
        tomcat.getServer().await();
    }

    static Tomcat start(int port) throws Exception {
        Path baseDir = Files.createTempDirectory("cinema-it-tomcat-");
        Path docBase = Files.createTempDirectory("cinema-it-docbase-");

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.toString());
        tomcat.setPort(port);
        tomcat.getConnector();

        Context context = tomcat.addContext("", docBase.toString());
        context.addServletContainerInitializer(new AppInitializer(), Set.of());

        tomcat.start();
        return tomcat;
    }
}
