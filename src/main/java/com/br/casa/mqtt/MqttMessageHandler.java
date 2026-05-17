package com.br.casa.mqtt;

public interface MqttMessageHandler {

	void onMessage(String topic, String payload);
}
