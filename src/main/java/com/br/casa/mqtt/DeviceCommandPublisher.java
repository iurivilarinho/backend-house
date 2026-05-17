package com.br.casa.mqtt;

import org.springframework.stereotype.Component;

import com.br.casa.models.Device;

@Component
public class DeviceCommandPublisher {

	private final MqttClientService mqttClient;

	public DeviceCommandPublisher(MqttClientService mqttClient) {
		this.mqttClient = mqttClient;
	}

	public void sendCommand(Device device, String payloadJson) {
		String topic = MqttTopics.cmd(device.getHouse().getId(), device.getNode().getId(), device.getId());
		mqttClient.publish(topic, payloadJson, 1, false);
	}

	public void sendProvision(Long houseId, Long nodeId, String payloadJson) {
		String topic = MqttTopics.provision(houseId, nodeId);
		mqttClient.publish(topic, payloadJson, 1, false);
	}
}
