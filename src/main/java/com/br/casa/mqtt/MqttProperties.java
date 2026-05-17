package com.br.casa.mqtt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MqttProperties {

	@Value("${mqtt.broker.url:tcp://localhost:1883}")
	private String brokerUrl;

	@Value("${mqtt.broker.username:}")
	private String username;

	@Value("${mqtt.broker.password:}")
	private String password;

	@Value("${mqtt.client.id:casa-backend}")
	private String clientId;

	@Value("${mqtt.enabled:true}")
	private boolean enabled;

	public String getBrokerUrl() {
		return brokerUrl;
	}

	public String getUsername() {
		return username;
	}

	public String getPassword() {
		return password;
	}

	public String getClientId() {
		return clientId;
	}

	public boolean isEnabled() {
		return enabled;
	}
}
