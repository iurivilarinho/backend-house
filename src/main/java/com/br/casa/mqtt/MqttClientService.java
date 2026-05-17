package com.br.casa.mqtt;

import java.nio.charset.StandardCharsets;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

@Service
public class MqttClientService {

	private static final Logger log = LoggerFactory.getLogger(MqttClientService.class);

	private final MqttProperties properties;
	private final ObjectProvider<MqttMessageHandler> messageHandler;

	private MqttClient client;
	private volatile boolean connected = false;

	public MqttClientService(MqttProperties properties, ObjectProvider<MqttMessageHandler> messageHandler) {
		this.properties = properties;
		this.messageHandler = messageHandler;
	}

	@EventListener(ApplicationReadyEvent.class)
	public void start() {
		if (!properties.isEnabled()) {
			log.info("MQTT desabilitado por configuracao (mqtt.enabled=false). Pulando conexao.");
			return;
		}
		try {
			connect();
		} catch (MqttException ex) {
			log.error("Falha ao conectar ao broker MQTT em {}.", properties.getBrokerUrl(), ex);
		}
	}

	private synchronized void connect() throws MqttException {
		client = new MqttClient(properties.getBrokerUrl(), properties.getClientId(), new MemoryPersistence());

		MqttConnectOptions options = new MqttConnectOptions();
		options.setAutomaticReconnect(true);
		options.setCleanSession(false);
		options.setKeepAliveInterval(30);
		options.setConnectionTimeout(10);
		if (properties.getUsername() != null && !properties.getUsername().isBlank()) {
			options.setUserName(properties.getUsername());
			if (properties.getPassword() != null) {
				options.setPassword(properties.getPassword().toCharArray());
			}
		}

		client.setCallback(new MqttCallbackExtended() {

			@Override
			public void connectComplete(boolean reconnect, String serverURI) {
				connected = true;
				log.info("MQTT conectado em {} (reconnect={}).", serverURI, reconnect);
				subscribeAll();
			}

			@Override
			public void connectionLost(Throwable cause) {
				connected = false;
				log.warn("MQTT conexao perdida: {}", cause != null ? cause.getMessage() : "desconhecido");
			}

			@Override
			public void messageArrived(String topic, MqttMessage message) {
				MqttMessageHandler handler = messageHandler.getIfAvailable();
				if (handler != null) {
					try {
						handler.onMessage(topic, new String(message.getPayload(), StandardCharsets.UTF_8));
					} catch (Exception ex) {
						log.error("Erro ao processar mensagem MQTT do topico {}", topic, ex);
					}
				}
			}

			@Override
			public void deliveryComplete(IMqttDeliveryToken token) {
				// no-op
			}
		});

		client.connect(options);
	}

	private void subscribeAll() {
		if (client == null || !client.isConnected()) {
			return;
		}
		try {
			client.subscribe(MqttTopics.stateWildcard(), 1);
			client.subscribe(MqttTopics.statusWildcard(), 1);
			log.info("Inscrito em {} e {}", MqttTopics.stateWildcard(), MqttTopics.statusWildcard());
		} catch (MqttException ex) {
			log.error("Falha ao se inscrever em state/status", ex);
		}
	}

	public void publish(String topic, String payload, int qos, boolean retain) {
		if (client == null || !client.isConnected()) {
			log.warn("MQTT nao conectado. Comando para topico {} nao foi enviado.", topic);
			return;
		}
		try {
			MqttMessage msg = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
			msg.setQos(qos);
			msg.setRetained(retain);
			client.publish(topic, msg);
			log.debug("MQTT publicado em {} payload={}", topic, payload);
		} catch (MqttException ex) {
			log.error("Falha ao publicar em {}", topic, ex);
		}
	}

	public boolean isConnected() {
		return connected;
	}

	@PreDestroy
	public void stop() {
		if (client != null && client.isConnected()) {
			try {
				client.disconnect();
				client.close();
			} catch (MqttException ex) {
				log.warn("Erro ao desconectar do broker MQTT", ex);
			}
		}
	}
}
