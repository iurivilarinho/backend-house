package com.br.casa.mqtt;

public final class MqttTopics {

	private MqttTopics() {
	}

	public static String cmd(Long houseId, Long nodeId, Long deviceId) {
		return String.format("casa/%d/node/%d/cmd/%d", houseId, nodeId, deviceId);
	}

	public static String state(Long houseId, Long nodeId, Long deviceId) {
		return String.format("casa/%d/node/%d/state/%d", houseId, nodeId, deviceId);
	}

	public static String stateWildcard() {
		return "casa/+/node/+/state/+";
	}

	public static String status(Long houseId, Long nodeId) {
		return String.format("casa/%d/node/%d/status", houseId, nodeId);
	}

	public static String statusWildcard() {
		return "casa/+/node/+/status";
	}

	public static String provision(Long houseId, Long nodeId) {
		return String.format("casa/%d/node/%d/provision", houseId, nodeId);
	}

	public static ParsedTopic parse(String topic) {
		String[] parts = topic.split("/");
		if (parts.length < 5 || !"casa".equals(parts[0]) || !"node".equals(parts[2])) {
			return null;
		}
		try {
			Long houseId = Long.parseLong(parts[1]);
			Long nodeId = Long.parseLong(parts[3]);
			String kind = parts[4];
			Long deviceId = (parts.length >= 6) ? Long.parseLong(parts[5]) : null;
			return new ParsedTopic(houseId, nodeId, kind, deviceId);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	public record ParsedTopic(Long houseId, Long nodeId, String kind, Long deviceId) {
	}
}
