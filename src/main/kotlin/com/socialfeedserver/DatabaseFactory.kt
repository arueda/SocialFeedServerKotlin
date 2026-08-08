package com.socialfeedserver

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import javax.sql.DataSource
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.sql.Database

object DatabaseFactory {
    fun init(): DataSource {
        val host = System.getenv("DATABASE_HOST") ?: "localhost"
        val port = System.getenv("DATABASE_PORT") ?: "5434"
        val name = System.getenv("DATABASE_NAME") ?: "vapor_database"
        val username = System.getenv("DATABASE_USERNAME") ?: "vapor_username"
        val password = System.getenv("DATABASE_PASSWORD") ?: "vapor_password"

        val config = HikariConfig().apply {
            jdbcUrl = "jdbc:postgresql://$host:$port/$name"
            driverClassName = "org.postgresql.Driver"
            this.username = username
            this.password = password
            maximumPoolSize = 10
        }

        val dataSource = HikariDataSource(config)

        Flyway.configure()
            .dataSource(dataSource)
            .load()
            .migrate()

        Database.connect(dataSource)

        return dataSource
    }
}
