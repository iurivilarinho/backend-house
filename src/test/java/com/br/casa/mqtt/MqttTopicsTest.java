package com.br.casa.mqtt;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.br.casa.mqtt.MqttTopics.ParsedTopic;

class MqttTopicsTest {

	@Test
	void cmdBuildsExpectedTopic() {
		assertThat(MqttTopics.cmd(1L, 2L, 3L)).isEqualTo("casa/1/node/2/cmd/3");
	}

	@Test
	void stateBuildsExpectedTopic() {
		assertThat(MqttTopics.state(7L, 8L, 9L)).isEqualTo("casa/7/node/8/state/9");
	}

	@Test
	void statusBuildsExpectedTopic() {
		assertThat(MqttTopics.status(7L, 8L)).isEqualTo("casa/7/node/8/status");
	}

	@Test
	void provisionBuildsExpectedTopic() {
		assertThat(MqttTopics.provision(7L, 8L)).isEqualTo("casa/7/node/8/provision");
	}

	@Test
	void parseStateTopicReturnsCorrectFields() {
		ParsedTopic parsed = MqttTopics.parse("casa/10/node/20/state/30");
		assertThat(parsed).isNotNull();
		assertThat(parsed.houseId()).isEqualTo(10L);
		assertThat(parsed.nodeId()).isEqualTo(20L);
		assertThat(parsed.kind()).isEqualTo("state");
		assertThat(parsed.deviceId()).isEqualTo(30L);
	}

	@Test
	void parseStatusTopicHasNullDeviceId() {
		ParsedTopic parsed = MqttTopics.parse("casa/1/node/2/status");
		assertThat(parsed).isNotNull();
		assertThat(parsed.kind()).isEqualTo("status");
		assertThat(parsed.deviceId()).isNull();
	}

	@Test
	void parseInvalidTopicReturnsNull() {
		assertThat(MqttTopics.parse("foo/bar")).isNull();
		assertThat(MqttTopics.parse("casa/abc/node/1/state/1")).isNull();
	}
}
