package ar.edu.iua.iw3.config.profile;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "ar.edu.iua.iw3")
//Entidades
@EntityScan(basePackages = {
		"ar.edu.iua.iw3.auth",
		"ar.edu.iua.iw3.ordenes.model"
	})
@Profile("mysqlprod")
public class MysqlprodScanConfig {

}
