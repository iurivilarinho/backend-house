package com.br.casa.config;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.br.casa.authentication.models.Role;
import com.br.casa.models.User;
import com.br.casa.repository.RoleRepository;
import com.br.casa.repository.UserRepository;

@Configuration
public class DataInitializer {

	private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

	private static final String ADMIN_LOGIN = "admin";
	private static final String PASSWORD_ALPHABET =
			"ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*-_";
	private static final int GENERATED_PASSWORD_LENGTH = 24;
	private static final SecureRandom RANDOM = new SecureRandom();

	@Bean
	CommandLineRunner initializeSeedData(RoleRepository roleRepository, UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${casa.admin.initial-password:}") String adminInitialPassword) {
		return args -> {
			Role adminRole = roleRepository.findByDescription("ROLE_ADMIN");
			if (adminRole == null) {
				adminRole = new Role();
				adminRole.setDescription("Default administrator role");
				adminRole.setAuthority("ROLE_ADMIN");
				adminRole = roleRepository.save(adminRole);
			}

			Optional<User> adminUserOptional = userRepository.findByLogin(ADMIN_LOGIN);
			if (adminUserOptional.isEmpty()) {
				User adminUser = new User();
				adminUser.setName("Administrator");
				adminUser.setLogin(ADMIN_LOGIN);
				adminUser.setEmail("admin@casa.local");
				adminUser.getRoles().add(adminRole);
				adminUser.setPasswordLastChanged(LocalDateTime.now());
				adminUser.setForcePasswordChange(false);
				adminUser.setActive(true);
				adminUser.setRegistrationCompleted(true);
				adminUser.setPassword(passwordEncoder.encode(resolveInitialAdminPassword(adminInitialPassword)));
				userRepository.save(adminUser);
			}
		};
	}

	/**
	 * Password of the admin created on the first start. Never a value fixed in
	 * the code: it comes from ADMIN_INITIAL_PASSWORD or is generated and logged
	 * once. An existing admin keeps its password.
	 */
	static String resolveInitialAdminPassword(String configured) {
		if (configured != null && !configured.isBlank()) {
			return configured;
		}
		StringBuilder generated = new StringBuilder(GENERATED_PASSWORD_LENGTH);
		for (int i = 0; i < GENERATED_PASSWORD_LENGTH; i++) {
			generated.append(PASSWORD_ALPHABET.charAt(RANDOM.nextInt(PASSWORD_ALPHABET.length())));
		}
		log.warn("[seed] Generated initial password for user {}: {} (change it on first login; it will not be shown again)",
				ADMIN_LOGIN, generated);
		return generated.toString();
	}
}
