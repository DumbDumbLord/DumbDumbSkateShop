package com.comp5348.bank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;          // ← 加这个
import org.springframework.boot.CommandLineRunner;       // ← 加这个

import javax.sql.DataSource;                             // ← 加这个
import java.sql.Connection;                              // ← 加这个
import java.sql.Statement;                               // ← 加这个

@SpringBootApplication
public class BankApplication {
    public static void main(String[] args) {
        SpringApplication.run(BankApplication.class, args);
    }

    /** 启动时确保 schema 存在（幂等） */
    @Bean
    public CommandLineRunner ensureSchema(DataSource ds) {
        return args -> {
            try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
                s.execute("CREATE SCHEMA IF NOT EXISTS bank");
            } catch (Exception ignored) {}
        };
    }
}

